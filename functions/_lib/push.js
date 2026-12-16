// Push de verdade (FCM / Google) para o app Android. So manda quando o segredo FCM_SERVICE_ACCOUNT existe no Cloudflare.
// O app recebe apenas dados e monta o aviso sozinho (mesmo visual de sempre).
import { nowIso } from "./core.js";

const PROJECT_ID = "qinbly-4fec6";
const PUBLIC_ORIGIN = "https://qinbly.pages.dev";
const SCOPE = "https://www.googleapis.com/auth/firebase.messaging";

let tableReady = false;
export const ensurePushTable = async (env) => {
  if (tableReady) return;
  await env.DB.exec("CREATE TABLE IF NOT EXISTS push_tokens (token TEXT PRIMARY KEY, user_id TEXT NOT NULL, platform TEXT, updated_at TEXT)");
  await env.DB.exec("CREATE INDEX IF NOT EXISTS idx_push_tokens_user ON push_tokens(user_id)");
  tableReady = true;
};

export const registerPushToken = async (env, userId, fcmToken, platform = "android") => {
  const t = String(fcmToken || "").trim();
  if (!userId || t.length < 20 || t.length > 4096) return false;
  await ensurePushTable(env);
  // O mesmo aparelho so pertence a uma conta por vez (quem entrou por ultimo).
  await env.DB.prepare("INSERT INTO push_tokens (token, user_id, platform, updated_at) VALUES (?, ?, ?, ?) ON CONFLICT(token) DO UPDATE SET user_id = excluded.user_id, platform = excluded.platform, updated_at = excluded.updated_at")
    .bind(t, userId, String(platform || "android").slice(0, 20), nowIso()).run();
  return true;
};

export const unregisterPushToken = async (env, userId, fcmToken) => {
  const t = String(fcmToken || "").trim();
  if (!userId || !t) return;
  await ensurePushTable(env);
  await env.DB.prepare("DELETE FROM push_tokens WHERE token = ? AND user_id = ?").bind(t, userId).run();
};

// ---------- login do servidor no Google (conta de servico) ----------
const b64url = (input) => {
  const bytes = typeof input === "string" ? new TextEncoder().encode(input) : new Uint8Array(input);
  let s = "";
  for (const b of bytes) s += String.fromCharCode(b);
  return btoa(s).replace(/\+/g, "-").replace(/\//g, "_").replace(/=+$/, "");
};
let cachedAccess = { token: "", exp: 0 };
const accessToken = async (sa) => {
  const now = Math.floor(Date.now() / 1000);
  if (cachedAccess.token && cachedAccess.exp - 120 > now) return cachedAccess.token;
  const header = b64url(JSON.stringify({ alg: "RS256", typ: "JWT" }));
  const claims = b64url(JSON.stringify({ iss: sa.client_email, scope: SCOPE, aud: "https://oauth2.googleapis.com/token", iat: now, exp: now + 3600 }));
  const pem = String(sa.private_key || "").replace(/-----[A-Z ]+-----/g, "").replace(/\s+/g, "");
  const der = Uint8Array.from(atob(pem), (c) => c.charCodeAt(0));
  const key = await crypto.subtle.importKey("pkcs8", der.buffer, { name: "RSASSA-PKCS1-v1_5", hash: "SHA-256" }, false, ["sign"]);
  const sig = await crypto.subtle.sign("RSASSA-PKCS1-v1_5", key, new TextEncoder().encode(header + "." + claims));
  const jwt = header + "." + claims + "." + b64url(sig);
  const res = await fetch("https://oauth2.googleapis.com/token", {
    method: "POST",
    headers: { "Content-Type": "application/x-www-form-urlencoded" },
    body: "grant_type=" + encodeURIComponent("urn:ietf:params:oauth:grant-type:jwt-bearer") + "&assertion=" + encodeURIComponent(jwt),
  });
  const j = await res.json().catch(() => ({}));
  if (!j.access_token) throw new Error("fcm auth failed");
  cachedAccess = { token: j.access_token, exp: now + Number(j.expires_in || 3600) };
  return cachedAccess.token;
};

const preview = (raw) => {
  const b = String(raw || "").replace(/^Respondeu ao seu story: /, "");
  return b.startsWith("qinbly:img:") ? "📷 Foto" : b.startsWith("qinbly:audio:") ? "🎤 Mensagem de voz" : b.startsWith("qinbly:file:") ? "📎 Documento"
    : b.startsWith("qinbly:sticker:") ? "Figurinha" : b.startsWith("qinbly:poll:") ? "📊 Enquete" : b.startsWith("qinbly:bg:") ? "Plano de fundo alterado"
    : b.startsWith("qinbly:") ? "Nova mensagem" : b;
};
const avatarUrl = (p) => !p ? "" : p.startsWith("http") ? p : PUBLIC_ORIGIN + "/storage/v1/object/public/post-media/" + p;

/**
 * items: [{ id, recipient, actor, kind, entity }] (um por notificacao criada). Nunca lanca erro: push e um extra,
 * se falhar o app ainda recebe pela consulta de reserva.
 */
export const sendPushes = async (env, items) => {
  try {
    if (!env.FCM_SERVICE_ACCOUNT || !items?.length) return;
    const sa = JSON.parse(env.FCM_SERVICE_ACCOUNT);
    await ensurePushTable(env);
    let bearer = "";
    for (const it of items) {
      const tokens = ((await env.DB.prepare("SELECT token FROM push_tokens WHERE user_id = ?").bind(it.recipient).all()).results || []).map((r) => r.token);
      if (!tokens.length) continue;
      const actor = await env.DB.prepare("SELECT username, display_name, avatar_path FROM profiles WHERE id = ?").bind(it.actor).first();
      let body = "", createdAt = "";
      if (it.kind === "message") {
        const m = await env.DB.prepare("SELECT body, created_at FROM messages WHERE id = ?").bind(it.entity).first();
        body = preview(m?.body).slice(0, 120); createdAt = m?.created_at || "";
      }
      const data = {
        id: String(it.id || ""), kind: String(it.kind || ""), entity: String(it.entity || ""),
        actor: String(actor?.username || ""), title: String(actor?.display_name || actor?.username || "Qinbly"),
        avatar: avatarUrl(actor?.avatar_path), body, created_at: String(createdAt),
      };
      if (!bearer) bearer = await accessToken(sa);
      await Promise.all(tokens.map(async (token) => {
        const res = await fetch(`https://fcm.googleapis.com/v1/projects/${PROJECT_ID}/messages:send`, {
          method: "POST",
          headers: { Authorization: "Bearer " + bearer, "Content-Type": "application/json" },
          body: JSON.stringify({ message: { token, data, android: { priority: "HIGH", ttl: "86400s" } } }),
        });
        if (res.status === 404 || res.status === 410) await env.DB.prepare("DELETE FROM push_tokens WHERE token = ?").bind(token).run();
      }));
    }
  } catch { /* reserva: consulta periodica do app */ }
};

/** Roda em segundo plano (sem atrasar a resposta) quando o Cloudflare permite; senao espera terminar. */
export const pushLater = (env, items) => {
  const p = sendPushes(env, items);
  if (typeof env.waitUntil === "function") { try { env.waitUntil(p); return; } catch { /* segue */ } }
  return p;
};
