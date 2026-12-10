import { createHash, randomBytes, timingSafeEqual } from "node:crypto";
import { createRemoteJWKSet, jwtVerify } from "jose";
import { storeDb } from "./store-db.mjs";
import { discordCallback } from "./store-discord.mjs";
import { bodyJson, deviceHash, json } from "./store-core.mjs";

const sessionCookie = "tgg_store_session";
const linkCookie = "tgg_store_link";
const cookieOptions = (maxAge) => `Path=/; Secure; HttpOnly; SameSite=Lax; Max-Age=${maxAge}`;
const base64url = (bytes) => Buffer.from(bytes).toString("base64url");
const sha256 = (value) => createHash("sha256").update(value).digest("base64url");
const jwksCache = new Map();

export default async function storeAuth(request) {
  try {
    const path = routePath(new URL(request.url).pathname);
    const db = await storeDb();
    if (path === "/api/auth/microsoft/start" && request.method === "GET") return microsoftStart(db);
    if (path === "/api/auth/microsoft/callback" && request.method === "GET") return microsoftCallback(db, request);
    if (path === "/connect/discord/callback/" && request.method === "GET") return discordCallback(db, request);
    if (path === "/api/auth/me" && request.method === "GET") return authMe(db, request);
    if (path === "/api/auth/logout" && request.method === "POST") return logout(db, request);
    if (path === "/api/store/link/start" && request.method === "POST") return linkStart(db, request);
    if (path === "/api/store/link/poll" && request.method === "POST") return linkPoll(db, request);
    return json({ error: "Not found" }, 404, { "Cache-Control": "no-store" });
  } catch (error) {
    if (error.message === "STORE_NOT_CONFIGURED") return json({ error: "Store is not configured" }, 503);
    if (error.message === "BAD_JSON") return json({ error: "Invalid request" }, 400);
    console.error("Store identity request failed", error.message);
    return json({ error: "Sign-in is temporarily unavailable" }, 503);
  }
}

export function routePath(path) {
  const prefix = "/.netlify/functions/store-auth/";
  if (path.startsWith(prefix)) {
    const rest = path.slice(prefix.length);
    if (rest === "connect/discord/callback/") return `/${rest}`;
    return rest.startsWith("store/link/") ? `/api/${rest}` : `/api/auth/${rest}`;
  }
  return path;
}
function microsoftConfig() {
  const clientId = process.env.MICROSOFT_CLIENT_ID;
  const clientSecret = process.env.MICROSOFT_CLIENT_SECRET;
  const tenant = process.env.MICROSOFT_TENANT || "common";
  const redirectUri = process.env.MICROSOFT_REDIRECT_URI || "https://tgglauncher.netlify.app/api/auth/microsoft/callback";
  if (!clientId || !clientSecret || !/^(common|organizations|consumers|[0-9a-f-]{36})$/i.test(tenant)) throw new Error("MICROSOFT_NOT_CONFIGURED");
  const callback = new URL(redirectUri);
  if (callback.protocol !== "https:" || callback.pathname !== "/api/auth/microsoft/callback" || callback.search || callback.hash || callback.username || callback.password) throw new Error("MICROSOFT_NOT_CONFIGURED");
  return { clientId, clientSecret, tenant, redirectUri: callback.href };
}
function setCookie(response, name, value, maxAge) {
  const headers = new Headers(response.headers);
  headers.append("Set-Cookie", `${name}=${value}; ${cookieOptions(maxAge)}`);
  return new Response(response.body, { status: response.status, statusText: response.statusText, headers });
}
function clearCookie(response, name) {
  const headers = new Headers(response.headers);
  headers.append("Set-Cookie", `${name}=; ${cookieOptions(0)}`);
  return new Response(response.body, { status: response.status, statusText: response.statusText, headers });
}
function cookie(request, name) {
  const raw = request.headers.get("cookie") || "";
  const value = raw.split(";").map((part) => part.trim()).find((part) => part.startsWith(`${name}=`))?.slice(name.length + 1) || "";
  try { return decodeURIComponent(value); } catch { return ""; }
}
function sameSecret(a, b) {
  const aa = Buffer.from(a); const bb = Buffer.from(b);
  return aa.length === bb.length && aa.length > 0 && timingSafeEqual(aa, bb);
}
async function microsoftStart(db) {
  const { clientId, tenant, redirectUri } = microsoftConfig();
  const state = base64url(randomBytes(32));
  const nonce = base64url(randomBytes(32));
  const verifier = base64url(randomBytes(48));
  const challenge = createHash("sha256").update(verifier).digest("base64url");
  const now = new Date();
  await db.collection("store_oauth_states").insertOne({ stateHash: sha256(state), nonce, verifier, createdAt: now, expiresAt: new Date(now.getTime() + 10 * 60_000) });
  const url = new URL(`https://login.microsoftonline.com/${tenant}/oauth2/v2.0/authorize`);
  url.search = new URLSearchParams({ client_id: clientId, response_type: "code", redirect_uri: redirectUri, response_mode: "query", scope: "openid profile email", state, nonce, code_challenge: challenge, code_challenge_method: "S256" }).toString();
  return setCookie(new Response(null, { status: 302, headers: { Location: url.href, "Cache-Control": "no-store", "Referrer-Policy": "no-referrer" } }), "tgg_store_oauth_state", state, 600);
}
async function microsoftCallback(db, request) {
  const url = new URL(request.url);
  const state = url.searchParams.get("state") || "";
  const code = url.searchParams.get("code") || "";
  const stateCookie = cookie(request, "tgg_store_oauth_state");
  const fail = (message) => clearCookie(new Response(null, { status: 302, headers: { Location: `/store?signin=${encodeURIComponent(message)}`, "Cache-Control": "no-store", "Referrer-Policy": "no-referrer" } }), "tgg_store_oauth_state");
  if (!code || code.length > 4096 || !sameSecret(state, stateCookie)) return fail("cancelled");
  const oauthState = await db.collection("store_oauth_states").findOneAndDelete({ stateHash: sha256(state), expiresAt: { $gt: new Date() } });
  const record = oauthState?.value ?? oauthState;
  if (!record) return fail("expired");
  const { clientId, clientSecret, tenant, redirectUri } = microsoftConfig();
  const tokenUrl = `https://login.microsoftonline.com/${tenant}/oauth2/v2.0/token`;
  const body = new URLSearchParams({ client_id: clientId, client_secret: clientSecret, grant_type: "authorization_code", code, redirect_uri: redirectUri, code_verifier: record.verifier, scope: "openid profile email" });
  const controller = new AbortController();
  const timer = setTimeout(() => controller.abort(), 10_000);
  let tokenReply;
  try {
    const response = await fetch(tokenUrl, { method: "POST", headers: { "Content-Type": "application/x-www-form-urlencoded", Accept: "application/json" }, body, signal: controller.signal });
    tokenReply = await response.json();
    if (!response.ok || typeof tokenReply.id_token !== "string") return fail("failed");
  } finally { clearTimeout(timer); }
  const claims = await verifyIdToken(tokenReply.id_token, clientId, tenant);
  if (claims.nonce !== record.nonce || !validGuid(claims.tid) || !validGuid(claims.oid)) return fail("invalid_identity");
  const identity = { tenantId: claims.tid.toLowerCase(), objectId: claims.oid.toLowerCase(), subject: `${claims.tid.toLowerCase()}:${claims.oid.toLowerCase()}` };
  const now = new Date();
  const rawSession = base64url(randomBytes(32));
  const expiresAt = new Date(now.getTime() + 30 * 24 * 60 * 60_000);
  await db.collection("store_web_sessions").insertOne({ sessionHash: sha256(rawSession), identity, displayName: safeText(claims.name || claims.preferred_username || "Microsoft account", 80), emailHint: safeText(claims.preferred_username || claims.email || "", 160), createdAt: now, expiresAt });
  const response = Response.redirect(new URL("/store?signin=complete", url.origin).href, 303);
  const withStateCleared = clearCookie(response, "tgg_store_oauth_state");
  return setCookie(withStateCleared, sessionCookie, rawSession, 30 * 24 * 60 * 60);
}
async function verifyIdToken(token, clientId, tenant) {
  const issuerTenant = /^[0-9a-f-]{36}$/i.test(tenant) ? tenant : null;
  const keysUrl = new URL(`https://login.microsoftonline.com/${tenant}/discovery/v2.0/keys`);
  let jwks = jwksCache.get(keysUrl.href);
  if (!jwks) { jwks = createRemoteJWKSet(keysUrl); jwksCache.set(keysUrl.href, jwks); }
  const { payload } = await jwtVerify(token, jwks, { audience: clientId, clockTolerance: 60 });
  const tid = typeof payload.tid === "string" ? payload.tid.toLowerCase() : "";
  const issuer = `https://login.microsoftonline.com/${tid}/v2.0`;
  if (issuerTenant && tid !== issuerTenant.toLowerCase()) throw new Error("Invalid Microsoft tenant");
  if (payload.iss !== issuer || typeof payload.oid !== "string" || !validGuid(tid) || !validGuid(payload.oid)) throw new Error("Invalid Microsoft token claims");
  return payload;
}
function validGuid(value) { return typeof value === "string" && /^[0-9a-f]{8}-[0-9a-f]{4}-[0-9a-f]{4}-[0-9a-f]{4}-[0-9a-f]{12}$/i.test(value); }
function safeText(value, max) { return typeof value === "string" ? value.replace(/[\u0000-\u001f\u007f]/g, "").slice(0, max) : ""; }
export async function webSession(db, request) {
  const token = cookie(request, sessionCookie);
  if (!token || token.length < 32) return null;
  return db.collection("store_web_sessions").findOne({ sessionHash: sha256(token), expiresAt: { $gt: new Date() } });
}
async function authMe(db, request) {
  const session = await webSession(db, request);
  if (!session) return json({ signedIn: false }, 200, { "Cache-Control": "no-store" });
  const linked = await db.collection("store_microsoft_links").findOne({ subject: session.identity.subject });
  return json({ signedIn: true, provider: "microsoft", name: session.displayName, emailHint: session.emailHint || null, minecraft: linked ? { uuid: linked.uuid, name: linked.name } : null }, 200, { "Cache-Control": "no-store" });
}
async function logout(db, request) {
  const token = cookie(request, sessionCookie);
  if (token) await db.collection("store_web_sessions").deleteOne({ sessionHash: sha256(token) });
  return clearCookie(json({ ok: true }, 200, { "Cache-Control": "no-store" }), sessionCookie);
}
async function linkStart(db, request) {
  const session = await webSession(db, request);
  if (!session) return json({ error: "Sign in with Microsoft before linking the launcher" }, 401, { "Cache-Control": "no-store" });
  const alphabet = "ABCDEFGHJKLMNPQRSTUVWXYZ23456789";
  let code = "";
  for (let i = 0; i < 8; i++) code += alphabet[randomBytes(1)[0] % alphabet.length];
  const now = new Date();
  const linkToken = base64url(randomBytes(32));
  const expiresAt = new Date(now.getTime() + 10 * 60_000);
  await db.collection("store_link_codes").insertOne({ userCode: `${code.slice(0, 4)}-${code.slice(4)}`, identity: session.identity, status: "pending", createdAt: now, expiresAt });
  const linkSession = await db.collection("store_link_sessions").insertOne({ tokenHash: sha256(linkToken), userCode: `${code.slice(0, 4)}-${code.slice(4)}`, identity: session.identity, createdAt: now, expiresAt });
  return setCookie(json({ status: "pending", userCode: `${code.slice(0, 4)}-${code.slice(4)}`, expiresAt: expiresAt.toISOString(), verificationUrl: "/store" }, 200, { "Cache-Control": "no-store" }), linkCookie, linkToken, 600);
}
async function linkPoll(db, request) {
  const token = cookie(request, linkCookie);
  if (!token) return clearCookie(json({ status: "expired" }, 200, { "Cache-Control": "no-store" }), linkCookie);
  const link = await db.collection("store_link_sessions").findOne({ tokenHash: sha256(token), expiresAt: { $gt: new Date() } });
  if (!link) return clearCookie(json({ status: "expired" }, 200, { "Cache-Control": "no-store" }), linkCookie);
  const code = await db.collection("store_link_codes").findOne({ userCode: link.userCode, "identity.subject": link.identity.subject });
  if (!code) return clearCookie(json({ status: "expired" }, 200, { "Cache-Control": "no-store" }), linkCookie);
  return json({ status: code.status, ...(code.status === "approved" ? { player: { uuid: code.minecraftUuid, name: code.minecraftName } } : {}), expiresAt: code.expiresAt.toISOString() }, 200, { "Cache-Control": "no-store" });
}
export async function linkedMinecraftAccount(db, request) {
  const session = await webSession(db, request);
  if (!session) return null;
  const link = await db.collection("store_microsoft_links").findOne({ subject: session.identity.subject }, { projection: { uuid: 1, name: 1 } });
  return link ? { uuid: link.uuid, name: link.name } : null;
}

export async function approveLauncherLink(db, request, minecraft) {
  const input = await bodyJson(request, 4096);
  const normalized = typeof input.code === "string" ? input.code.toUpperCase().replace(/[^A-Z0-9]/g, "") : "";
  if (!/^[A-HJ-NP-Z2-9]{8}$/.test(normalized)) return json({ error: "code_invalid" }, 400);
  const codeValue = `${normalized.slice(0, 4)}-${normalized.slice(4)}`;
  const now = new Date();
  const mongoSession = db.client.startSession();
  try {
    await mongoSession.withTransaction(async () => {
      const code = await db.collection("store_link_codes").findOne(
        { userCode: codeValue, status: "pending", expiresAt: { $gt: now } },
        { session: mongoSession },
      );
      if (!code) throw new Error("LINK_CODE_INVALID");
      const links = db.collection("store_microsoft_links");
      const existing = await links.findOne({ subject: code.identity.subject }, { session: mongoSession });
      if (existing && existing.uuid !== minecraft.uuid) throw new Error("MICROSOFT_ALREADY_LINKED");
      const owner = await links.findOne({ uuid: minecraft.uuid }, { session: mongoSession });
      if (owner && owner.subject !== code.identity.subject) throw new Error("MINECRAFT_ALREADY_LINKED");

      const claimed = await db.collection("store_link_codes").updateOne(
        { _id: code._id, status: "pending", expiresAt: { $gt: now } },
        { $set: { status: "approved", minecraftUuid: minecraft.uuid, minecraftName: minecraft.name, approvedAt: now } },
        { session: mongoSession },
      );
      if (claimed.modifiedCount !== 1) throw new Error("LINK_CODE_INVALID");
      await links.updateOne(
        { subject: code.identity.subject },
        { $set: { ...code.identity, uuid: minecraft.uuid, name: minecraft.name, linkedAt: now }, $setOnInsert: { createdAt: now } },
        { upsert: true, session: mongoSession },
      );
      await db.collection("store_accounts").updateOne(
        { _id: minecraft.uuid }, { $set: { microsoftSubject: code.identity.subject, updatedAt: now } }, { session: mongoSession },
      );
    });
  } catch (error) {
    if (error.message === "LINK_CODE_INVALID") return json({ error: "code_invalid" }, 409);
    if (error.message === "MICROSOFT_ALREADY_LINKED") return json({ error: "microsoft_account_already_linked" }, 409);
    if (error.message === "MINECRAFT_ALREADY_LINKED") return json({ error: "minecraft_account_already_linked" }, 409);
    if (error.code === 11000) return json({ error: "account_already_linked" }, 409);
    throw error;
  } finally { await mongoSession.endSession(); }
  return json({ ok: true }, 200);
}
