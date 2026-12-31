// HP penerima memanggil ini saat pesan push tiba (aplikasi bisa sedang tertutup) untuk mencatat "terkirim".
// Tidak memakai login: bukti berupa tanda tangan HMAC yang dibuat server saat mengirim push.
const corsHeaders = {
  "Access-Control-Allow-Origin": "*",
  "Access-Control-Allow-Headers": "authorization, apikey, content-type, x-client-info",
  "Access-Control-Allow-Methods": "POST, OPTIONS",
  "Content-Type": "application/json",
};

const supabaseUrl = Deno.env.get("SUPABASE_URL") ?? "";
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

async function ackFor(messageId: string, userId: string): Promise<string> {
  const key = await crypto.subtle.importKey("raw", new TextEncoder().encode(secretKey), { name: "HMAC", hash: "SHA-256" }, false, ["sign"]);
  const sig = new Uint8Array(await crypto.subtle.sign("HMAC", key, new TextEncoder().encode(`ack|${messageId}|${userId}`)));
  return Array.from(sig, (b) => b.toString(16).padStart(2, "0")).join("");
}

function sameString(a: string, b: string): boolean {
  if (a.length !== b.length) return false;
  let diff = 0;
  for (let i = 0; i < a.length; i++) diff |= a.charCodeAt(i) ^ b.charCodeAt(i);
  return diff === 0;
}

Deno.serve(async (request: Request) => {
  if (request.method === "OPTIONS") return new Response("ok", { headers: corsHeaders });
  if (request.method !== "POST") return json({ error: "Method not allowed." }, 405);
  if (!supabaseUrl || !secretKey) return json({ error: "Server configuration is incomplete." }, 503);
  try {
    const body = await request.json();
    const messageId = String(body?.message_id ?? "");
    const userId = String(body?.user_id ?? "");
    const ack = String(body?.ack ?? "");
    if (!/^[0-9a-f-]{36}$/i.test(messageId) || !/^[0-9a-f-]{36}$/i.test(userId) || !/^[0-9a-f]{64}$/.test(ack)) {
      return json({ error: "Invalid request." }, 400);
    }
    if (!sameString(ack, await ackFor(messageId, userId))) return json({ error: "Invalid proof." }, 403);

    const headers = new Headers({ apikey: secretKey, "Content-Type": "application/json", Prefer: "return=minimal" });
    if (!secretKey.startsWith("sb_secret_")) headers.set("Authorization", `Bearer ${secretKey}`);
    const response = await fetch(
      `${supabaseUrl}/rest/v1/message_receipts?message_id=eq.${encodeURIComponent(messageId)}&user_id=eq.${encodeURIComponent(userId)}&delivered_at=is.null`,
      { method: "PATCH", headers, body: JSON.stringify({ delivered_at: new Date().toISOString() }) },
    );
    if (!response.ok) return json({ error: "Could not record delivery." }, 502);
    return json({ ok: true });
  } catch {
    return json({ error: "Invalid request." }, 400);
  }
});
