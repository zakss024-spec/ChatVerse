const corsHeaders = {
  "Access-Control-Allow-Origin": "*",
  "Access-Control-Allow-Headers": "apikey, content-type, x-client-info",
  "Access-Control-Allow-Methods": "POST, OPTIONS",
  "Content-Type": "application/json",
};

const supabaseUrl = Deno.env.get("SUPABASE_URL") ?? "";
const secretKey = readKey("SUPABASE_SECRET_KEYS") ?? Deno.env.get("SUPABASE_SERVICE_ROLE_KEY") ?? "";
const publishableKey = readKey("SUPABASE_PUBLISHABLE_KEYS") ?? Deno.env.get("SUPABASE_ANON_KEY") ?? "";

function readKey(name: string): string | null {
  const value = Deno.env.get(name);
  if (!value) return null;
  try {
    const parsed = JSON.parse(value);
    const candidate = parsed.default ?? Object.values(parsed)[0];
    return typeof candidate === "string" ? candidate : null;
  } catch {
    return value;
  }
}

function json(data: unknown, status = 200, extraHeaders: Record<string, string> = {}) {
  return new Response(JSON.stringify(data), {
    status,
    headers: { ...corsHeaders, ...extraHeaders },
  });
}

function adminHeaders(contentType = false): Headers {
  const headers = new Headers({ apikey: secretKey });
  // New sb_secret keys must only be sent in apikey, never as a Bearer JWT.
  if (!secretKey.startsWith("sb_secret_")) {
    headers.set("Authorization", `Bearer ${secretKey}`);
  }
  if (contentType) headers.set("Content-Type", "application/json");
  return headers;
}

function authHeaders(): Headers {
  const headers = new Headers({
    apikey: publishableKey,
    "Content-Type": "application/json",
  });
  if (!publishableKey.startsWith("sb_publishable_")) {
    headers.set("Authorization", `Bearer ${publishableKey}`);
  }
  return headers;
}

async function sha256(value: string): Promise<string> {
  const digest = await crypto.subtle.digest("SHA-256", new TextEncoder().encode(value));
  return Array.from(new Uint8Array(digest), (byte) => byte.toString(16).padStart(2, "0")).join("");
}

function randomHex(bytes = 32): string {
  return Array.from(crypto.getRandomValues(new Uint8Array(bytes)), (b) => b.toString(16).padStart(2, "0")).join("");
}

async function db(path: string, init: RequestInit = {}): Promise<Response> {
  return await fetch(`${supabaseUrl}/rest/v1/${path}`, { ...init, headers: adminHeaders(init.body !== undefined) });
}

async function consumeRateLimit(keyHash: string): Promise<boolean> {
  const response = await fetch(`${supabaseUrl}/rest/v1/rpc/consume_username_auth_attempt`, {
    method: "POST",
    headers: adminHeaders(true),
    body: JSON.stringify({ p_key_hash: keyHash }),
  });
  if (!response.ok) throw new Error("Rate limit service unavailable");
  const result = await response.json();
  const row = Array.isArray(result) ? result[0] : result;
  return row?.allowed === true;
}

async function clearRateLimits(keys: string[]) {
  if (!keys.length) return;
  const filter = keys.join(",");
  await fetch(
    `${supabaseUrl}/rest/v1/username_auth_rate_limits?key_hash=in.(${filter})`,
    { method: "DELETE", headers: adminHeaders() },
  );
}

async function findProfile(username: string) {
  const response = await fetch(
    `${supabaseUrl}/rest/v1/profiles?select=id,username&username=eq.${encodeURIComponent(username)}&limit=1`,
    { headers: adminHeaders() },
  );
  if (!response.ok) throw new Error("Profile lookup failed");
  const rows = await response.json();
  return Array.isArray(rows) ? rows[0] ?? null : null;
}

async function deleteAuthUser(userId: string) {
  await fetch(`${supabaseUrl}/auth/v1/admin/users/${encodeURIComponent(userId)}`, {
    method: "DELETE",
    headers: adminHeaders(),
  });
}

async function createAccount(username: string, password: string) {
  const internalEmail = `${crypto.randomUUID()}@auth.chatverse.invalid`;
  const createResponse = await fetch(`${supabaseUrl}/auth/v1/admin/users`, {
    method: "POST",
    headers: adminHeaders(true),
    body: JSON.stringify({
      email: internalEmail,
      password,
      email_confirm: true,
      user_metadata: {
        username,
        display_name: username,
      },
    }),
  });

  const createdBody = await createResponse.json().catch(() => ({}));
  const createdUser = createdBody.user ?? createdBody;
  if (!createResponse.ok || !createdUser.id) {
    if (createResponse.status === 422 || createResponse.status === 409) {
      return { error: "Username sudah digunakan.", status: 409 };
    }
    return { error: "Akun belum dapat dibuat. Coba lagi nanti.", status: 503 };
  }

  // The database trigger is responsible for creating the profile and enforcing
  // case-insensitive username uniqueness. Verify its final value before success.
  const profileResponse = await fetch(
    `${supabaseUrl}/rest/v1/profiles?select=id,username&id=eq.${encodeURIComponent(createdUser.id)}&limit=1`,
    { headers: adminHeaders() },
  );
  const profileRows = profileResponse.ok ? await profileResponse.json().catch(() => []) : [];
  const profile = Array.isArray(profileRows) ? profileRows[0] : null;
  if (!profile || profile.username !== username) {
    await deleteAuthUser(createdUser.id);
    return { error: "Username sudah digunakan atau profil belum siap.", status: 409 };
  }

  return { email: internalEmail, status: 201 };
}

/** Verifies username + password. Returns the session and the user id, or null. */
async function signIn(username: string, password: string) {
  const profile = await findProfile(username);
  if (!profile?.id) return null;

  const userResponse = await fetch(
    `${supabaseUrl}/auth/v1/admin/users/${encodeURIComponent(profile.id)}`,
    { headers: adminHeaders() },
  );
  if (!userResponse.ok) return null;
  const userBody = await userResponse.json().catch(() => ({}));
  const user = userBody.user ?? userBody;
  if (!user.email) return null;

  const signInResponse = await fetch(
    `${supabaseUrl}/auth/v1/token?grant_type=password`,
    {
      method: "POST",
      headers: authHeaders(),
      body: JSON.stringify({ email: user.email, password }),
    },
  );
  if (!signInResponse.ok) return null;
  return { session: await signInResponse.json(), userId: String(profile.id) };
}

function tokens(sessionBody: any, status = 200) {
  return json({
    access_token: sessionBody.access_token,
    refresh_token: sessionBody.refresh_token,
    expires_in: sessionBody.expires_in,
    token_type: sessionBody.token_type,
  }, status);
}

// ---------- Account security: email link + login approval ----------

function maskEmail(email: string): string {
  const [name, domain] = email.split("@");
  return domain ? `${name.slice(0, 1)}***@${domain}` : email;
}

async function linkedEmail(userId: string): Promise<string | null> {
  const response = await db(`account_email_links?select=email&user_id=eq.${encodeURIComponent(userId)}&limit=1`);
  if (!response.ok) throw new Error("Link lookup failed");
  const rows = await response.json();
  return Array.isArray(rows) && rows[0]?.email ? String(rows[0].email) : null;
}

async function sendMail(to: string, subject: string, text: string): Promise<boolean> {
  const key = Deno.env.get("RESEND_API_KEY") ?? "";
  if (!key) return false;
  const from = Deno.env.get("MAIL_FROM") ?? "ChatVerse <onboarding@resend.dev>";
  const response = await fetch("https://api.resend.com/emails", {
    method: "POST",
    headers: { Authorization: `Bearer ${key}`, "Content-Type": "application/json" },
    body: JSON.stringify({ from, to: [to], subject, text }),
  });
  return response.ok;
}

function base64Url(bytes: Uint8Array): string {
  let binary = "";
  for (const byte of bytes) binary += String.fromCharCode(byte);
  return btoa(binary).replace(/=/g, "").replace(/\+/g, "-").replace(/\//g, "_");
}

async function createFirebaseAccessToken(serviceAccount: any): Promise<string> {
  const now = Math.floor(Date.now() / 1000);
  const enc = (v: unknown) => base64Url(new TextEncoder().encode(JSON.stringify(v)));
  const unsigned = `${enc({ alg: "RS256", typ: "JWT" })}.${enc({
    iss: serviceAccount.client_email,
    scope: "https://www.googleapis.com/auth/firebase.messaging",
    aud: "https://oauth2.googleapis.com/token",
    iat: now,
    exp: now + 3600,
  })}`;
  const pem = String(serviceAccount.private_key ?? "").replace(/-----BEGIN PRIVATE KEY-----|-----END PRIVATE KEY-----|\s/g, "");
  const keyBytes = Uint8Array.from(atob(pem), (c) => c.charCodeAt(0));
  const privateKey = await crypto.subtle.importKey("pkcs8", keyBytes, { name: "RSASSA-PKCS1-v1_5", hash: "SHA-256" }, false, ["sign"]);
  const signature = new Uint8Array(await crypto.subtle.sign("RSASSA-PKCS1-v1_5", privateKey, new TextEncoder().encode(unsigned)));
  const response = await fetch("https://oauth2.googleapis.com/token", {
    method: "POST",
    headers: { "Content-Type": "application/x-www-form-urlencoded" },
    body: new URLSearchParams({
      grant_type: "urn:ietf:params:oauth:grant-type:jwt-bearer",
      assertion: `${unsigned}.${base64Url(signature)}`,
    }),
  });
  const result = await response.json().catch(() => ({}));
  if (!response.ok || !result.access_token) throw new Error("Firebase authorization failed");
  return result.access_token;
}

/** Best effort: tells the account's phones that somebody wants to sign in. */
async function pushLoginRequest(userId: string, device: string) {
  try {
    const raw = Deno.env.get("FIREBASE_SERVICE_ACCOUNT_JSON") ?? "";
    if (!raw) return;
    const serviceAccount = JSON.parse(raw);
    const projectId = Deno.env.get("FIREBASE_PROJECT_ID") || serviceAccount.project_id;
    const tokenRows = await (await db(`device_push_tokens?select=token&platform=eq.android&user_id=eq.${encodeURIComponent(userId)}&limit=20`)).json();
    if (!Array.isArray(tokenRows) || !tokenRows.length || !projectId) return;
    const accessToken = await createFirebaseAccessToken(serviceAccount);
    await Promise.all(tokenRows.map((row: any) => fetch(
      `https://fcm.googleapis.com/v1/projects/${encodeURIComponent(projectId)}/messages:send`,
      {
        method: "POST",
        headers: { Authorization: `Bearer ${accessToken}`, "Content-Type": "application/json" },
        body: JSON.stringify({
          message: {
            token: String(row.token ?? ""),
            notification: {
              title: "Ada yang mencoba masuk ke akunmu",
              body: `${device || "Perangkat baru"} meminta masuk. Buka ChatVerse untuk menerima atau menolak.`,
            },
            data: { type: "login_request" },
            android: { priority: "HIGH", ttl: "300s", notification: { channel_id: "chatverse_messages" } },
          },
        }),
      },
    )));
  } catch (error) {
    console.error("Login push failed:", error instanceof Error ? error.message : "unknown");
  }
}

/** The request matching id + secret, or null. */
async function loadRequest(id: string, secret: string) {
  if (!/^[0-9a-f-]{36}$/i.test(id) || secret.length < 32) return null;
  const response = await db(
    `login_requests?select=id,user_id,status,expires_at,decided_at,device_id,device_label&id=eq.${encodeURIComponent(id)}&secret_hash=eq.${await sha256(secret)}&limit=1`,
  );
  if (!response.ok) return null;
  const rows = await response.json();
  return Array.isArray(rows) ? rows[0] ?? null : null;
}

// ---------- Tambah Perangkat ----------

/** Daftar device_id terpercaya milik akun. */
async function trustedDeviceIds(userId: string): Promise<string[]> {
  const response = await db(`trusted_devices?select=device_id&user_id=eq.${encodeURIComponent(userId)}&limit=50`);
  if (!response.ok) throw new Error("trusted_devices unavailable");
  const rows = await response.json();
  return Array.isArray(rows) ? rows.map((r: any) => String(r.device_id)) : [];
}

async function trustDevice(userId: string, deviceId: string, label: string): Promise<void> {
  if (!deviceId) return;
  await db("rpc/trust_device", {
    method: "POST",
    body: JSON.stringify({ p_user: userId, p_device: deviceId, p_label: label }),
  }).catch(() => {});
}

/** Approved request + correct password => tokens, exactly once. */
async function redeem(req: any, username: string, password: string) {
  const result = await signIn(username, password);
  if (!result || result.userId !== req.user_id) return json({ error: "Username atau password salah." }, 401);
  const claimed = await db(
    `login_requests?id=eq.${encodeURIComponent(req.id)}&status=eq.approved`,
    { method: "PATCH", body: JSON.stringify({ status: "consumed" }), headers: undefined as unknown as HeadersInit },
  );
  void claimed;
  return tokens(result.session);
}

async function claimApproved(id: string): Promise<boolean> {
  const response = await fetch(
    `${supabaseUrl}/rest/v1/login_requests?id=eq.${encodeURIComponent(id)}&status=eq.approved`,
    {
      method: "PATCH",
      headers: (() => { const h = adminHeaders(true); h.set("Prefer", "return=representation"); return h; })(),
      body: JSON.stringify({ status: "consumed" }),
    },
  );
  if (!response.ok) return false;
  const rows = await response.json().catch(() => []);
  return Array.isArray(rows) && rows.length === 1;
}

async function redeemApproved(req: any, username: string, password: string) {
  if (!/^[a-z0-9_.]{3,30}$/.test(username) || password.length < 8 || password.length > 128) {
    return json({ error: "Permintaan tidak valid." }, 400);
  }
  const result = await signIn(username, password);
  if (!result || result.userId !== req.user_id) return json({ error: "Username atau password salah." }, 401);
  if (!(await claimApproved(req.id))) return json({ status: "expired", error: "Permintaan sudah dipakai atau kedaluwarsa." }, 410);
  await trustDevice(req.user_id, String(req.device_id ?? ""), String(req.device_label ?? ""));
  return tokens(result.session);
}

async function handleSecurityAction(action: string, body: any): Promise<Response> {
  const req = await loadRequest(String(body?.request_id ?? ""), String(body?.poll_secret ?? ""));
  if (!req) return json({ status: "expired", error: "Permintaan masuk tidak ditemukan." }, 404);
  const now = Date.now();
  const pendingExpired = new Date(req.expires_at).getTime() < now;

  if (action === "poll") {
    if (req.status === "consumed") return json({ status: "expired", error: "Permintaan sudah dipakai." }, 410);
    if (req.status === "denied") return json({ status: "denied", error: "Permintaan masuk ditolak." }, 403);
    if (req.status === "pending") {
      if (pendingExpired) return json({ status: "expired", error: "Permintaan masuk kedaluwarsa." }, 410);
      return json({ status: "pending" }, 200);
    }
    // approved: the approval is valid for 5 minutes
    if (req.decided_at && now - new Date(req.decided_at).getTime() > 5 * 60_000) {
      return json({ status: "expired", error: "Persetujuan kedaluwarsa. Coba masuk lagi." }, 410);
    }
    return await redeemApproved(req, String(body?.username ?? "").trim().toLowerCase(), String(body?.password ?? ""));
  }

  if (req.status !== "pending" || pendingExpired) return json({ status: "expired", error: "Permintaan masuk kedaluwarsa." }, 410);

  if (action === "email_code") {
    const email = await linkedEmail(req.user_id);
    if (!email) return json({ error: "Akun ini tidak punya email tertaut." }, 400);
    const since = new Date(now - 3600_000).toISOString();
    const recent = await (await db(`email_verifications?select=id&user_id=eq.${req.user_id}&created_at=gt.${encodeURIComponent(since)}`)).json();
    if (Array.isArray(recent) && recent.length >= 5) return json({ error: "Terlalu banyak permintaan kode. Coba lagi dalam 1 jam." }, 429);
    const id = crypto.randomUUID();
    const code = String(crypto.getRandomValues(new Uint32Array(1))[0] % 1_000_000).padStart(6, "0");
    const insert = await db("email_verifications", {
      method: "POST",
      body: JSON.stringify({
        id, user_id: req.user_id, email, purpose: "login", request_id: req.id,
        code_hash: await sha256(`${id}:${code}`),
        expires_at: new Date(now + 10 * 60_000).toISOString(),
      }),
    });
    if (!insert.ok) return json({ error: "Kode belum dapat dibuat." }, 503);
    const sent = await sendMail(
      email,
      "Kode masuk ChatVerse",
      `Seseorang mencoba masuk ke akun ChatVerse kamu. Kode masuk: ${code}\n\nKode berlaku 10 menit. Jika itu bukan kamu, jangan berikan kode ini ke siapa pun dan ubah password-mu.`,
    );
    if (!sent) {
      await db(`email_verifications?id=eq.${id}`, { method: "DELETE" });
      return json({ error: "Pengiriman email belum aktif di server. Pakai persetujuan dari perangkat lain." }, 503);
    }
    return json({ ok: true, email_masked: maskEmail(email) });
  }

  if (action === "verify_email_code") {
    const code = String(body?.code ?? "").trim();
    if (!/^\d{6}$/.test(code)) return json({ error: "Kode harus 6 angka." }, 400);
    const rows = await (await db(
      `email_verifications?select=id,attempts,expires_at,code_hash&request_id=eq.${req.id}&purpose=eq.login&order=created_at.desc&limit=1`,
    )).json();
    const row = Array.isArray(rows) ? rows[0] : null;
    if (!row || new Date(row.expires_at).getTime() < now) return json({ error: "Kode kedaluwarsa. Minta kode baru." }, 410);
    if (row.attempts >= 5) return json({ error: "Terlalu banyak salah. Minta kode baru." }, 429);
    if ((await sha256(`${row.id}:${code}`)) !== row.code_hash) {
      await db(`email_verifications?id=eq.${row.id}`, { method: "PATCH", body: JSON.stringify({ attempts: row.attempts + 1 }) });
      return json({ error: "Kode salah." }, 400);
    }
    const approve = await db(`login_requests?id=eq.${req.id}&status=eq.pending`, {
      method: "PATCH",
      body: JSON.stringify({ status: "approved", decided_at: new Date().toISOString() }),
    });
    if (!approve.ok) return json({ error: "Permintaan belum dapat disetujui." }, 503);
    await db(`email_verifications?request_id=eq.${req.id}`, { method: "DELETE" });
    return await redeemApproved(req, String(body?.username ?? "").trim().toLowerCase(), String(body?.password ?? ""));
  }

  return json({ error: "Permintaan tidak valid." }, 400);
}

Deno.serve(async (request: Request) => {
  if (request.method === "OPTIONS") {
    return new Response("ok", { headers: corsHeaders });
  }
  if (request.method !== "POST") {
    return json({ error: "Method not allowed." }, 405);
  }
  if (!supabaseUrl || !secretKey || !publishableKey) {
    return json({ error: "Authentication service is not configured." }, 503);
  }
  // The Edge gateway's JWT verification is disabled for this public login
  // endpoint. Require the exact project publishable key before doing any work.
  if (request.headers.get("apikey") !== publishableKey) {
    return json({ error: "Unauthorized." }, 401);
  }

  try {
    const body = await request.json();

    if (body?.action === "poll" || body?.action === "email_code" || body?.action === "verify_email_code") {
      return await handleSecurityAction(String(body.action), body);
    }

    const action = body?.action === "register" ? "register" : body?.action === "login" ? "login" : "";
    const username = String(body?.username ?? "").trim().toLowerCase();
    const password = String(body?.password ?? "");
    const device = String(body?.device ?? "").replace(/[^\p{L}\p{N} ._-]/gu, "").slice(0, 60);
    const rawDeviceId = String(body?.device_id ?? "").toLowerCase();
    const deviceId = /^[0-9a-f]{16,64}$/.test(rawDeviceId) ? rawDeviceId : "";

    if (!action) return json({ error: "Permintaan tidak valid." }, 400);
    if (!/^[a-z0-9_.]{3,30}$/.test(username)) {
      return json({ error: "Username harus 3–30 karakter: huruf, angka, titik, atau garis bawah." }, 400);
    }
    if (password.length < 8 || password.length > 128) {
      return json({ error: "Password harus 8–128 karakter." }, 400);
    }

    const forwardedIp = request.headers.get("cf-connecting-ip")
      ?? request.headers.get("x-real-ip")
      ?? request.headers.get("x-forwarded-for")?.split(",")[0]?.trim()
      ?? "";
    const rateKeys = [
      await sha256(`username:${username}`),
      ...(forwardedIp ? [await sha256(`ip:${forwardedIp}`), await sha256(`pair:${forwardedIp}:${username}`)] : []),
    ];

    const limits = await Promise.all(rateKeys.map(consumeRateLimit));
    if (limits.some((allowed) => !allowed)) {
      return json(
        { error: "Terlalu banyak percobaan. Coba lagi dalam 15 menit." },
        429,
        { "Retry-After": "900" },
      );
    }

    if (action === "register") {
      const existing = await findProfile(username);
      if (existing) return json({ error: "Username sudah digunakan." }, 409);

      const created = await createAccount(username, password);
      if (!created.email) return json({ error: created.error }, created.status);

      const session = await fetch(
        `${supabaseUrl}/auth/v1/token?grant_type=password`,
        {
          method: "POST",
          headers: authHeaders(),
          body: JSON.stringify({ email: created.email, password }),
        },
      );
      if (!session.ok) {
        return json({ error: "Akun berhasil dibuat, tetapi sesi belum dapat dibuka. Silakan login." }, 503);
      }
      const sessionBody = await session.json();
      await clearRateLimits(rateKeys);
      if (deviceId && sessionBody?.user?.id) await trustDevice(String(sessionBody.user.id), deviceId, device);
      return tokens(sessionBody, 201);
    }

    const result = await signIn(username, password);
    if (!result?.session?.access_token || !result?.session?.refresh_token) {
      return json({ error: "Username atau password salah." }, 401);
    }
    await clearRateLimits(rateKeys);

    // Accounts with a verified email need approval from a signed-in device (or an email code).
    const email = await linkedEmail(result.userId);
    // Perangkat terdaftar masuk langsung; perangkat pertama otomatis terdaftar (akun tanpa email);
    // selain itu perlu persetujuan dari perangkat lama.
    const known = await trustedDeviceIds(result.userId);
    if (deviceId && known.includes(deviceId)) {
      await trustDevice(result.userId, deviceId, device);
      return tokens(result.session);
    }
    if (known.length === 0 && !email) {
      await trustDevice(result.userId, deviceId, device);
      return tokens(result.session);
    }
    if (email || known.length > 0) {
      await fetch(`${supabaseUrl}/auth/v1/logout?scope=local`, {
        method: "POST",
        headers: { apikey: publishableKey, Authorization: `Bearer ${result.session.access_token}` },
      }).catch(() => {});
      const secret = randomHex(32);
      const id = crypto.randomUUID();
      const insert = await db("login_requests", {
        method: "POST",
        body: JSON.stringify({ id, user_id: result.userId, secret_hash: await sha256(secret), device_label: device, device_id: deviceId || null }),
      });
      if (!insert.ok) return json({ error: "Permintaan masuk belum dapat dibuat. Coba lagi." }, 503);
      await pushLoginRequest(result.userId, device);
      return json({ status: "pending_approval", request_id: id, poll_secret: secret, expires_in: 300, email_masked: email ? maskEmail(email) : "" }, 202);
    }

    return tokens(result.session);
  } catch {
    return json({ error: "Layanan autentikasi sedang bermasalah. Coba lagi nanti." }, 503);
  }
});
