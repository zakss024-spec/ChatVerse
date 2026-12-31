// Sends an FCM notification to the other members of a conversation after the sender posts a message.
// Only the sender of the message may trigger it.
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

async function ackFor(messageId: string, userId: string): Promise<string> {
  const key = await crypto.subtle.importKey("raw", new TextEncoder().encode(secretKey), { name: "HMAC", hash: "SHA-256" }, false, ["sign"]);
  const sig = new Uint8Array(await crypto.subtle.sign("HMAC", key, new TextEncoder().encode(`ack|${messageId}|${userId}`)));
  return Array.from(sig, (b) => b.toString(16).padStart(2, "0")).join("");
}

function previewOf(message: any): string {
  const type = String(message?.message_type ?? "text");
  const raw = String(message?.content ?? "");
  if (/\[\[poll:[0-9a-f-]{36}\]\]/i.test(raw)) return ("📊 " + raw.replace(/\[\[poll:[^\]]*\]\]/gi, "").replace(/^📊\s*/, "").replace(/\s+/g, " ").trim()).slice(0, 200);
  if (/\[\[geo:[^\]]*\]\]/i.test(raw)) return "📍 Lokasi";
  const content = raw.replace(/\s+/g, " ").trim();
  const mime = String(message?.media_mime_type ?? "");
  if (type === "text") return (content || "Pesan baru").slice(0, 200);
  if (type === "image") return content === "Stiker" ? "Stiker" : "Foto";
  if (type === "video") return "Video";
  if (mime.startsWith("audio/")) return "Pesan suara";
  return content ? `Dokumen: ${content}`.slice(0, 200) : "Dokumen";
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
    const senderId = String(user.id ?? "");
    if (!senderId) return json({ error: "Invalid session." }, 401);

    const body = await request.json();
    const conversationId = String(body?.conversation_id ?? "");
    const messageId = String(body?.message_id ?? "");
    if (!/^[0-9a-f-]{36}$/i.test(conversationId) || !/^[0-9a-f-]{36}$/i.test(messageId)) {
      return json({ error: "Invalid message reference." }, 400);
    }

    const messages = await adminGet(
      `messages?select=id,conversation_id,sender_id,deleted_at,message_type,content,media_mime_type&id=eq.${encodeURIComponent(messageId)}&conversation_id=eq.${encodeURIComponent(conversationId)}&limit=1`,
    );
    const message = messages[0];
    if (!message || message.sender_id !== senderId || message.deleted_at) {
      return json({ error: "Message not found or not owned by caller." }, 404);
    }

    const conversations = await adminGet(
      `conversations?select=id,type&id=eq.${encodeURIComponent(conversationId)}&limit=1`,
    );
    const conversation = conversations[0];
    if (!conversation) return json({ error: "Conversation not found." }, 404);
    if (conversation.type === "global") return json({ ok: true, skipped: "global_conversation" });

    const membership = await adminGet(
      `conversation_members?select=user_id&conversation_id=eq.${encodeURIComponent(conversationId)}&user_id=eq.${encodeURIComponent(senderId)}&limit=1`,
    );
    if (!membership.length) return json({ error: "Not a conversation member." }, 403);

    const recipients = await adminGet(
      `conversation_members?select=user_id&conversation_id=eq.${encodeURIComponent(conversationId)}&user_id=neq.${encodeURIComponent(senderId)}&limit=100`,
    );
    const recipientIds = [...new Set(recipients.map((row) => String(row.user_id)).filter(Boolean))];
    if (!recipientIds.length) return json({ ok: true, sent: 0, reason: "no_recipients" });

    const inFilter = recipientIds.map((id) => `"${id}"`).join(",");
    const tokenRows = await adminGet(
      `device_push_tokens?select=user_id,token,data_push&platform=eq.android&user_id=in.(${encodeURIComponent(inFilter)})&limit=200`,
    );
    if (!tokenRows.length) return json({ ok: true, sent: 0, reason: "no_registered_devices" });

    const serviceAccountRaw = Deno.env.get("FIREBASE_SERVICE_ACCOUNT_JSON") ?? "";
    if (!serviceAccountRaw) return json({ error: "Firebase server credentials are not configured." }, 503);
    let serviceAccount: any;
    try { serviceAccount = JSON.parse(serviceAccountRaw); } catch { return json({ error: "Firebase service account secret is invalid JSON." }, 503); }
    const projectId = Deno.env.get("FIREBASE_PROJECT_ID") || serviceAccount.project_id;
    if (!projectId || !serviceAccount.private_key || !serviceAccount.client_email) {
      return json({ error: "Firebase service account configuration is incomplete." }, 503);
    }

    const senderProfiles = await adminGet(
      `profiles?select=display_name,username&id=eq.${encodeURIComponent(senderId)}&limit=1`,
    );
    const senderName = String(senderProfiles[0]?.display_name || senderProfiles[0]?.username || "Pesan baru").slice(0, 80);
    const accessToken = await createFirebaseAccessToken(serviceAccount);
    const preview = previewOf(message);
    let sent = 0;
    let failed = 0;
    let removed = 0;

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
                // Aplikasi versi baru menyusun notifikasinya sendiri (isi pesan, tombol balas, nada pilihan).
                token,
                data: {
                  type: "chat_message",
                  conversation_id: conversationId,
                  message_id: messageId,
                  sender_id: senderId,
                  recipient_id: String(row.user_id),
                  ack: await ackFor(messageId, String(row.user_id)),
                  title: senderName,
                  body: preview,
                },
                android: { priority: "HIGH" },
              }
              : {
                token,
                notification: { title: senderName, body: preview },
                data: { type: "chat_message", conversation_id: conversationId, message_id: messageId },
                android: { priority: "HIGH", notification: { channel_id: "chatverse_messages" } },
              },
          }),
        },
      );
      if (response.ok) {
        sent++;
        return;
      }
      failed++;
      const errorBody = await response.json().catch(() => ({}));
      const details = JSON.stringify(errorBody);
      if (response.status === 404 || details.includes("UNREGISTERED")) {
        await fetch(
          `${supabaseUrl}/rest/v1/device_push_tokens?token=eq.${encodeURIComponent(token)}`,
          { method: "DELETE", headers: adminHeaders() },
        );
        removed++;
      }
    }));

    return json({ ok: true, sent, failed, stale_tokens_removed: removed });
  } catch (error) {
    console.error("Push notification delivery failed:", error instanceof Error ? error.message : "unknown error");
    return json({ error: "Push notification could not be sent." }, 500);
  }
});
