// Tautkan email ke akun ChatVerse dengan kode verifikasi 6 digit.
// Aksi: status, send_code, verify_code. Tujuan (purpose): link | unlink.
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

function adminHeaders(contentType = false): Headers {
  const headers = new Headers({ apikey: secretKey });
  if (!secretKey.startsWith("sb_secret_")) headers.set("Authorization", `Bearer ${secretKey}`);
  if (contentType) headers.set("Content-Type", "application/json");
  return headers;
}

async function db(path: string, init: RequestInit = {}): Promise<Response> {
  const headers = adminHeaders(init.body !== undefined);
  return await fetch(`${supabaseUrl}/rest/v1/${path}`, { ...init, headers });
}

async function sha256(value: string): Promise<string> {
  const digest = await crypto.subtle.digest("SHA-256", new TextEncoder().encode(value));
  return Array.from(new Uint8Array(digest), (b) => b.toString(16).padStart(2, "0")).join("");
}

function randomCode(): string {
  const n = crypto.getRandomValues(new Uint32Array(1))[0] % 1_000_000;
  return String(n).padStart(6, "0");
}

function maskEmail(email: string): string {
  const [name, domain] = email.split("@");
  if (!domain) return email;
  return `${name.slice(0, 1)}***@${domain}`;
}

/** Sends mail through Resend. Needs the RESEND_API_KEY secret (and optionally MAIL_FROM). */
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

Deno.serve(async (request: Request) => {
  if (request.method === "OPTIONS") return new Response("ok", { headers: corsHeaders });
  if (request.method !== "POST") return json({ error: "Method not allowed." }, 405);
  if (!supabaseUrl || !publishableKey || !secretKey) return json({ error: "Layanan belum dikonfigurasi." }, 503);

  const authorization = request.headers.get("Authorization") ?? "";
  if (!authorization.startsWith("Bearer ")) return json({ error: "Sesi login diperlukan." }, 401);

  try {
    const userResponse = await fetch(`${supabaseUrl}/auth/v1/user`, {
      headers: { apikey: publishableKey, Authorization: authorization },
    });
    if (!userResponse.ok) return json({ error: "Sesi login tidak valid." }, 401);
    const userId = String((await userResponse.json()).id ?? "");
    if (!userId) return json({ error: "Sesi login tidak valid." }, 401);

    const body = await request.json().catch(() => ({}));
    const action = String(body?.action ?? "");
    const purpose = body?.purpose === "unlink" ? "unlink" : "link";

    const linkRows = await (await db(`account_email_links?select=email,verified_at&user_id=eq.${userId}&limit=1`)).json();
    const linked: { email: string } | null = Array.isArray(linkRows) ? linkRows[0] ?? null : null;

    if (action === "status") {
      return json({ linked: !!linked, email_masked: linked ? maskEmail(linked.email) : null });
    }

    if (action === "send_code") {
      let target = "";
      if (purpose === "link") {
        if (linked) return json({ error: "Akun ini sudah punya email tertaut." }, 409);
        target = String(body?.email ?? "").trim().toLowerCase();
        if (!/^[^\s@]+@[^\s@]+\.[^\s@]{2,}$/.test(target) || target.length > 254) {
          return json({ error: "Format email tidak valid." }, 400);
        }
        const taken = await (await db(`account_email_links?select=user_id&email=eq.${encodeURIComponent(target)}&limit=1`)).json();
        if (Array.isArray(taken) && taken.length) return json({ error: "Email ini sudah dipakai akun lain." }, 409);
      } else {
        if (!linked) return json({ error: "Belum ada email tertaut." }, 400);
        target = linked.email;
      }

      // At most 5 codes per hour per account.
      const since = new Date(Date.now() - 3600_000).toISOString();
      const recent = await (await db(`email_verifications?select=id&user_id=eq.${userId}&created_at=gt.${encodeURIComponent(since)}`)).json();
      if (Array.isArray(recent) && recent.length >= 5) return json({ error: "Terlalu banyak permintaan kode. Coba lagi dalam 1 jam." }, 429);

      const id = crypto.randomUUID();
      const code = randomCode();
      const insert = await db("email_verifications", {
        method: "POST",
        body: JSON.stringify({
          id, user_id: userId, email: target, purpose,
          code_hash: await sha256(`${id}:${code}`),
          expires_at: new Date(Date.now() + 10 * 60_000).toISOString(),
        }),
      });
      if (!insert.ok) return json({ error: "Kode belum dapat dibuat." }, 503);

      const sent = await sendMail(
        target,
        "Kode verifikasi ChatVerse",
        `Kode verifikasi ChatVerse kamu: ${code}\n\nKode berlaku 10 menit. Jangan berikan kode ini ke siapa pun, termasuk yang mengaku dari ChatVerse.\nJika bukan kamu yang meminta, abaikan email ini.`,
      );
      if (!sent) {
        await db(`email_verifications?id=eq.${id}`, { method: "DELETE" });
        return json({ error: "Pengiriman email belum aktif di server. Hubungi pengembang." }, 503);
      }
      return json({ ok: true, email_masked: maskEmail(target) });
    }

    if (action === "verify_code") {
      const code = String(body?.code ?? "").trim();
      if (!/^\d{6}$/.test(code)) return json({ error: "Kode harus 6 angka." }, 400);
      const rows = await (await db(
        `email_verifications?select=id,email,attempts,expires_at,code_hash&user_id=eq.${userId}&purpose=eq.${purpose}&order=created_at.desc&limit=1`,
      )).json();
      const row = Array.isArray(rows) ? rows[0] : null;
      if (!row || new Date(row.expires_at).getTime() < Date.now()) return json({ error: "Kode kedaluwarsa. Minta kode baru." }, 410);
      if (row.attempts >= 5) return json({ error: "Terlalu banyak salah. Minta kode baru." }, 429);
      if ((await sha256(`${row.id}:${code}`)) !== row.code_hash) {
        await db(`email_verifications?id=eq.${row.id}`, { method: "PATCH", body: JSON.stringify({ attempts: row.attempts + 1 }) });
        return json({ error: "Kode salah." }, 400);
      }

      if (purpose === "link") {
        if (linked) return json({ error: "Akun ini sudah punya email tertaut." }, 409);
        const ins = await db("account_email_links", {
          method: "POST",
          body: JSON.stringify({ user_id: userId, email: row.email }),
        });
        if (!ins.ok) return json({ error: "Email ini sudah dipakai akun lain." }, 409);
      } else {
        await db(`account_email_links?user_id=eq.${userId}`, { method: "DELETE" });
      }
      await db(`email_verifications?user_id=eq.${userId}`, { method: "DELETE" });
      return json({ ok: true, linked: purpose === "link", email_masked: purpose === "link" ? maskEmail(row.email) : null });
    }

    return json({ error: "Permintaan tidak valid." }, 400);
  } catch (error) {
    console.error("account-link failed:", error instanceof Error ? error.message : "unknown");
    return json({ error: "Layanan sedang bermasalah. Coba lagi nanti." }, 503);
  }
});
