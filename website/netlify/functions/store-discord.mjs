import { createHash, randomBytes, randomUUID } from "node:crypto";
import { storeDb } from "./store-db.mjs";
import { json } from "./store-core.mjs";

const CALLBACK_PATH = "/connect/discord/callback/";
const ATTEMPT_MS = 10 * 60_000;
const hash = (value) => createHash("sha256").update(value).digest("hex");
const b64 = (value) => Buffer.from(value).toString("base64url");

export function discordConfig() {
  const { DISCORD_CLIENT_ID: clientId, DISCORD_CLIENT_SECRET: clientSecret, DISCORD_BOT_TOKEN: botToken, DISCORD_GUILD_ID: guildId, DISCORD_BOOSTER_ROLE_ID: boosterRoleId = "" } = process.env;
  const siteBase = (process.env.STORE_SITE_BASE_URL || "https://tgglauncher.netlify.app").replace(/\/$/, "");
  if (!clientId || !clientSecret || !botToken || !/^\d{17,20}$/.test(guildId || "")) return null;
  let base;
  try { base = new URL(siteBase); } catch { return null; }
  if (base.protocol !== "https:" || base.pathname !== "/" || base.search || base.hash || base.username || base.password) return null;
  const invite = process.env.DISCORD_INVITE_URL || "";
  if (invite) {
    let url; try { url = new URL(invite); } catch { return null; }
    if (url.protocol !== "https:" || !["discord.gg", "discord.com", "www.discord.com"].includes(url.hostname)) return null;
  }
  return { clientId, clientSecret, botToken, guildId, boosterRoleId, siteBase, redirectUri: `${base.origin}${CALLBACK_PATH}`, inviteUrl: invite || null };
}
export function discordReady() { return Boolean(discordConfig()); }

export async function startDiscordLink(db, uuid) {
  const config = discordConfig();
  if (!config) return json({ error: "discord_unconfigured" }, 503);
  const now = new Date();
  const account = await db.collection("store_accounts").findOne({ _id: uuid }, { projection: { discordStarts: 1 } });
  const starts = (account?.discordStarts || []).filter((at) => at instanceof Date && now - at < 10 * 60_000);
  if (starts.length >= 5) return json({ error: "rate_limited", next_allowed_at: new Date(starts[0].getTime() + 10 * 60_000).toISOString() }, 429);
  starts.push(now);
  await db.collection("store_accounts").updateOne({ _id: uuid }, { $set: { discordStarts: starts } });
  await db.collection("store_discord_attempts").updateMany({ uuid, status: "waiting" }, { $set: { status: "cancelled", finishedAt: now } });
  const attemptId = randomUUID();
  const state = b64(randomBytes(32));
  const verifier = b64(randomBytes(48));
  const challenge = createHash("sha256").update(verifier).digest("base64url");
  const expiresAt = new Date(now.getTime() + ATTEMPT_MS);
  await db.collection("store_discord_attempts").insertOne({ attemptId, uuid, stateHash: hash(state), verifier, status: "waiting", createdAt: now, expiresAt });
  const url = new URL("https://discord.com/oauth2/authorize");
  url.search = new URLSearchParams({ client_id: config.clientId, redirect_uri: config.redirectUri, response_type: "code", scope: "identify", state, code_challenge: challenge, code_challenge_method: "S256", prompt: "consent" }).toString();
  return json({ authorize_url: url.href, attempt_id: attemptId, expires_at: expiresAt.toISOString() });
}

export async function discordAttempt(db, uuid, attemptId) {
  const attempt = await db.collection("store_discord_attempts").findOne({ uuid, attemptId });
  if (!attempt) return json({ error: "not_found" }, 404);
  const status = attempt.expiresAt < new Date() && attempt.status === "waiting" ? "expired" : attempt.status;
  return json({ state: status, expires_at: attempt.expiresAt.toISOString() });
}

export async function discordCallback(db, request) {
  const config = discordConfig();
  const url = new URL(request.url);
  const redirect = (state) => Response.redirect(new URL(`/store?discord=${encodeURIComponent(state)}`, url.origin).href, 303);
  const state = url.searchParams.get("state") || "";
  if (!config || !state || state.length > 256) return redirect("unavailable");
  const attempt = await db.collection("store_discord_attempts").findOne({ stateHash: hash(state), status: "waiting", expiresAt: { $gt: new Date() } });
  if (!attempt) return redirect("expired");
  const errorCode = url.searchParams.get("error");
  if (errorCode) {
    await db.collection("store_discord_attempts").updateOne({ _id: attempt._id, status: "waiting" }, { $set: { status: errorCode === "access_denied" ? "denied" : "error", finishedAt: new Date() } });
    return redirect(errorCode === "access_denied" ? "denied" : "error");
  }
  const code = url.searchParams.get("code") || "";
  if (!code || code.length > 2048) return redirect("error");
  const form = new URLSearchParams({ client_id: config.clientId, client_secret: config.clientSecret, grant_type: "authorization_code", code, redirect_uri: config.redirectUri, code_verifier: attempt.verifier });
  const controller = new AbortController(); const timer = setTimeout(() => controller.abort(), 10_000);
  try {
    const tokenResponse = await fetch("https://discord.com/api/v10/oauth2/token", { method: "POST", headers: { "Content-Type": "application/x-www-form-urlencoded", Accept: "application/json" }, body: form, signal: controller.signal });
    const tokenData = await tokenResponse.json();
    if (!tokenResponse.ok || typeof tokenData.access_token !== "string") throw new Error("DISCORD_TOKEN_EXCHANGE_FAILED");
    const userResponse = await fetch("https://discord.com/api/v10/users/@me", { headers: { Authorization: `Bearer ${tokenData.access_token}`, Accept: "application/json" }, signal: controller.signal });
    const user = await userResponse.json();
    if (!userResponse.ok || !/^\d{17,20}$/.test(user.id || "") || typeof user.username !== "string") throw new Error("DISCORD_PROFILE_FAILED");
    const existing = await db.collection("store_discord_links").findOne({ discordId: user.id, uuid: { $ne: attempt.uuid } });
    if (existing) {
      await db.collection("store_discord_attempts").updateOne({ _id: attempt._id }, { $set: { status: "already_linked_elsewhere", finishedAt: new Date() } });
      return redirect("already_linked_elsewhere");
    }
    const guild = await checkGuild(config, user.id);
    const now = new Date();
    const link = {
      uuid: attempt.uuid, discordId: user.id, username: user.username,
      globalName: typeof user.global_name === "string" ? user.global_name.slice(0, 80) : null,
      avatarHash: typeof user.avatar === "string" ? user.avatar : null,
      linkedAt: now, ...guild,
    };
    await db.collection("store_discord_links").updateOne({ uuid: attempt.uuid }, { $set: link }, { upsert: true });
    await db.collection("store_accounts").updateOne({ _id: attempt.uuid }, { $inc: { version: 1 } });
    await db.collection("store_discord_attempts").updateOne({ _id: attempt._id, status: "waiting" }, { $set: { status: "linked", finishedAt: now } });
    return redirect("linked");
  } catch (error) {
    console.error("Discord link callback failed", error.message);
    await db.collection("store_discord_attempts").updateOne({ _id: attempt._id, status: "waiting" }, { $set: { status: "error", finishedAt: new Date() } });
    return redirect("error");
  } finally { clearTimeout(timer); }
}

async function settleEquipped(db, uuid, cosmeticIds) {
  if (!cosmeticIds.length) return;
  const account = await db.collection("store_accounts").findOne({ _id: uuid }, { projection: { equipped: 1 } });
  const products = await db.collection("store_products").find({ cosmeticId: { $in: cosmeticIds } }).project({ cosmeticId: 1, kind: 1 }).toArray();
  const byId = new Map(products.map((p) => [p.cosmeticId, p.kind]));
  const slots = { cape: "cape", wings: "back", headwear: "head", aura: "aura", pet: "pet", shield: "shield", gloves: "hands" };
  const unset = {};
  for (const [slot, id] of Object.entries(account?.equipped || {})) if (byId.has(id) && slots[byId.get(id)] === slot) unset[`equipped.${slot}`] = "";
  if (Object.keys(unset).length) await db.collection("store_accounts").updateOne({ _id: uuid }, { $unset: unset });
}
async function checkGuild(config, discordId) {
  const controller = new AbortController(); const timer = setTimeout(() => controller.abort(), 6000);
  try {
    const response = await fetch(`https://discord.com/api/v10/guilds/${config.guildId}/members/${discordId}`, { headers: { Authorization: `Bot ${config.botToken}`, Accept: "application/json" }, signal: controller.signal });
    if (response.status === 404) return { member: false, booster: false, pending: false, state: "disconnected", checkedAt: new Date(), verifiedAt: null };
    if (!response.ok) return { member: false, booster: false, pending: false, state: "unavailable", checkedAt: new Date(), verifiedAt: null };
    const record = await response.json();
    const roles = Array.isArray(record.roles) ? record.roles : [];
    const member = !record.pending;
    return { member, booster: member && Boolean(config.boosterRoleId && roles.includes(config.boosterRoleId)), pending: Boolean(record.pending), state: member ? "verified" : "checking", checkedAt: new Date(), verifiedAt: member ? new Date() : null };
  } catch {
    return { member: false, booster: false, pending: false, state: "unavailable", checkedAt: new Date(), verifiedAt: null };
  } finally { clearTimeout(timer); }
}

export async function connectionsView(db, uuid) {
  const config = discordConfig();
  const link = await db.collection("store_discord_links").findOne({ uuid });
  const discord = link ? {
    user: { id: link.discordId, username: link.username, global_name: link.globalName, avatar_url: link.avatarHash ? `https://cdn.discordapp.com/avatars/${link.discordId}/${link.avatarHash}.png` : null },
    linked_at: link.linkedAt?.toISOString?.() || null,
    guild: { state: link.state || "unavailable", member: Boolean(link.member), booster: Boolean(link.booster), checked_at: link.checkedAt?.toISOString?.() || null, verified_at: link.verifiedAt?.toISOString?.() || null },
  } : null;
  return { schema: 1, enabled: Boolean(config), ...(config ? {} : { reason: "discord_unconfigured" }), invite_url: config?.inviteUrl || null, discord };
}
export async function unlinkDiscord(db, uuid) {
  const result = await db.collection("store_discord_links").deleteOne({ uuid });
  if (!result.deletedCount) return { ok: true, unlinked: false };
  const rewards = await db.collection("store_rewards").find({ active: true, requirement: /^discord_/ }).project({ cosmeticId: 1 }).toArray();
  await settleEquipped(db, uuid, rewards.map((r) => r.cosmeticId));
  await db.collection("store_accounts").updateOne({ _id: uuid }, { $inc: { version: 1 } });
  return { ok: true, unlinked: true };
}
export async function recheckDiscord(db, uuid) {
  const config = discordConfig();
  if (!config) return { schema: 1, enabled: false, reason: "discord_unconfigured", invite_url: null, discord: null };
  const link = await db.collection("store_discord_links").findOne({ uuid });
  if (!link) return { schema: 1, enabled: true, invite_url: config.inviteUrl, discord: null };
  const newGuild = await checkGuild(config, link.discordId);
  const changed = link.member !== newGuild.member || link.booster !== newGuild.booster || link.pending !== newGuild.pending || link.state !== newGuild.state;
  await db.collection("store_discord_links").updateOne({ _id: link._id }, { $set: newGuild });
  if (changed) {
    const inactive = await db.collection("store_rewards").find({ requirement: { $in: ["discord_member", "discord_booster"] }, active: true }).project({ cosmeticId: 1, requirement: 1 }).toArray();
    const lost = inactive.filter((r) => r.requirement === "discord_member" ? !newGuild.member : !newGuild.booster).map((r) => r.cosmeticId);
    await settleEquipped(db, uuid, lost);
    await db.collection("store_accounts").updateOne({ _id: uuid }, { $inc: { version: 1 } });
  }
  return { schema: 1, enabled: true, invite_url: config.inviteUrl, discord: (await connectionsView(db, uuid)).discord };
}
