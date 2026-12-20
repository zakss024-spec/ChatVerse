// Sends a high-priority FCM notification to the callee of a ringing call.
// Only the caller of a ringing call_sessions row may trigger it.
const corsHeaders = {
  "Access-Control-Allow-Origin": "*",
  "Access-Control-Allow-Headers": "authorization, apikey, content-type, x-client-info",
  "Access-Control-Allow-Methods": "POST, OPTIONS",
  "Content-Type": "application/json",
};

const supabaseUrl = Deno.env.get("SUPABASE_URL") ?? "";
const publishableKey = readKey("SUPABASE_PUBLISHABLE_KEYS") ?? Deno.env.get("SUPABASE_ANON_KEY") ?? "";
const secretKey = readKey("SUPABASE_SECRET_KEYS") ?? Deno.env.get("SUPABASE_SERVICE_ROLE_KEY") ?? "";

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

function json(data: unknown, status = 200) {
  return new Response(JSON.stringify(data), { status, headers: corsHeaders });
}

function adminHeaders(): Headers {
  const headers = new Headers({ apikey: secretKey });
  if (!secretKey.startsWith("sb_secret_")) headers.set("Authorization", `Bearer ${secretKey}`);
  return headers;
}

async function adminGet(path: string): Promise<any[]> {
  const response = await fetch(`${supabaseUrl}/rest/v1/${path}`, { headers: adminHeaders() });
  if (!response.ok) throw new Error(`Database request failed: ${response.status}`);
  const rows = await response.json();
  return Array.isArray(rows) ? rows : [];
}

function base64Url(bytes: Uint8Array): string {
  let binary = "";
  for (const byte of bytes) binary += String.fromCharCode(byte);
  return btoa(binary).replace(/=/g, "").replace(/\+/g, "-").replace(/\//g, "_");
}

function encodeJson(value: unknown): string {
  return base64Url(new TextEncoder().encode(JSON.stringify(value)));
}

async function createFirebaseAccessToken(serviceAccount: any): Promise<string> {
  const now = Math.floor(Date.now() / 1000);
  const header = encodeJson({ alg: "RS256", typ: "JWT" });
  const claims = encodeJson({
    iss: serviceAccount.client_email,
    scope: "https://www.googleapis.com/auth/firebase.messaging",
    aud: "https://oauth2.googleapis.com/token",
    iat: now,
    exp: now + 3600,
  });
  const unsigned = `${header}.${claims}`;
  const pem = String(serviceAccount.private_key ?? "").replace(/-----BEGIN PRIVATE KEY-----|-----END PRIVATE KEY-----|\s/g, "");
  if (!pem || !serviceAccount.client_email) throw new Error("Firebase service account is incomplete");
  const keyBytes = Uint8Array.from(atob(pem), (c) => c.charCodeAt(0));
  const privateKey = await crypto.subtle.importKey(
    "pkcs8",
    keyBytes,
    { name: "RSASSA-PKCS1-v1_5", hash: "SHA-256" },
    false,
    ["sign"],
  );
  const signature = new Uint8Array(await crypto.subtle.sign(
    "RSASSA-PKCS1-v1_5",
    privateKey,
    new TextEncoder().encode(unsigned),
  ));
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

Deno.serve(async (request: Request) => {
  if (request.method === "OPTIONS") return new Response("ok", { headers: corsHeaders });
  if (request.method !== "POST") return json({ error: "Method not allowed." }, 405);
  if (!supabaseUrl || !publishableKey || !secretKey) {
    return json({ error: "Supabase server configuration is incomplete." }, 503);
  }

  const authorization = request.headers.get("Authorization") ?? "";
  if (!authorization.startsWith("Bearer ")) return json({ error: "Unauthorized." }, 401);

  try {
    const userResponse = await fetch(`${supabaseUrl}/auth/v1/user`, {
      headers: { apikey: publishableKey, Authorization: authorization },
    });
    if (!userResponse.ok) return json({ error: "Invalid session." }, 401);
    const user = await userResponse.json();
    const callerId = String(user.id ?? "");
    if (!callerId) return json({ error: "Invalid session." }, 401);

    const body = await request.json();
    const callId = String(body?.call_id ?? "");
    if (!/^[0-9a-f-]{36}$/i.test(callId)) return json({ error: "Invalid call reference." }, 400);

    const calls = await adminGet(
      `call_sessions?select=id,caller_id,callee_id,call_type,status&id=eq.${encodeURIComponent(callId)}&limit=1`,
    );
    const call = calls[0];
    if (!call || call.caller_id !== callerId || call.status !== "ringing") {
      return json({ error: "Call not found or not ringing." }, 404);
    }

    const tokenRows = await adminGet(
      `device_push_tokens?select=token,data_push&platform=eq.android&user_id=eq.${encodeURIComponent(String(call.callee_id))}&limit=20`,
    );
    if (!tokenRows.length) return json({ ok: true, sent: 0, reason: "no_registered_devices" });

    const serviceAccountRaw = Deno.env.get("FIREBASE_SERVICE_ACCOUNT_JSON") ?? "";
    if (!serviceAccountRaw) return json({ error: "Firebase server credentials are not configured." }, 503);
    let serviceAccount: any;
    try { serviceAccount = JSON.parse(serviceAccountRaw); } catch { return json({ error: "Firebase service account secret is invalid JSON." }, 503); }
    const projectId = Deno.env.get("FIREBASE_PROJECT_ID") || serviceAccount.project_id;
    if (!projectId) return json({ error: "Firebase service account configuration is incomplete." }, 503);

    const profiles = await adminGet(
      `profiles?select=display_name,username&id=eq.${encodeURIComponent(callerId)}&limit=1`,
    );
    const callerName = String(profiles[0]?.display_name || profiles[0]?.username || "Seseorang").slice(0, 80);
    const video = call.call_type === "video";
    const accessToken = await createFirebaseAccessToken(serviceAccount);
    let sent = 0;
    let failed = 0;

    await Promise.all(tokenRows.map(async (row) => {
      const token = String(row.token ?? "");
      if (!token) { failed++; return; }
      const response = await fetch(
        `https://fcm.googleapis.com/v1/projects/${encodeURIComponent(projectId)}/messages:send`,
        {
          method: "POST",
          headers: { Authorization: `Bearer ${accessToken}`, "Content-Type": "application/json" },
          body: JSON.stringify({
            message: row.data_push
              ? {
                token,
                data: { type: "call", call_id: callId, video: String(video), caller: callerName, caller_id: callerId },
                android: { priority: "HIGH", ttl: "30s" },
              }
              : {
                token,
                notification: {
                  title: video ? "Panggilan video masuk" : "Panggilan suara masuk",
                  body: `${callerName} sedang memanggil kamu`,
                },
                data: { type: "call", call_id: callId, video: String(video) },
                android: { priority: "HIGH", ttl: "30s", notification: { channel_id: "chatverse_calls" } },
              },
          }),
        },
      );
      if (response.ok) sent++; else failed++;
    }));

    return json({ ok: true, sent, failed });
  } catch (error) {
    console.error("Call notification failed:", error instanceof Error ? error.message : "unknown error");
    return json({ error: "Call notification could not be sent." }, 500);
  }
});
