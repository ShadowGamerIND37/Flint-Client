import { createHash, randomBytes, randomUUID } from "node:crypto";
import { storeDb } from "./store-db.mjs";
import { approveLauncherLink } from "./store-auth.mjs";
import { connectionsView, discordAttempt as discordAttemptRoute, recheckDiscord, startDiscordLink, unlinkDiscord } from "./store-discord.mjs";
import { buyWithMerit, communityCatalog, creatorLink, creatorPage, creatorReferral, creators, featured, profile, rewardsView, updateBadge } from "./store-api-extra.mjs";
import { bodyJson, deviceHash, json } from "./store-core.mjs";

const dashed = (uuid) => {
  const hex = String(uuid || "").replaceAll("-", "").toLowerCase();
  return /^[a-f0-9]{32}$/.test(hex) ? `${hex.slice(0, 8)}-${hex.slice(8, 12)}-${hex.slice(12, 16)}-${hex.slice(16, 20)}-${hex.slice(20)}` : null;
};
const validName = (name) => typeof name === "string" && /^[A-Za-z0-9_]{1,16}$/.test(name);
const slotFor = (kind) => ({ cape: "cape", wings: "back", headwear: "head", aura: "aura", pet: "pet", shield: "shield", gloves: "hands" })[kind] || null;
const publicCosmetic = (p, creator = null) => ({
  cosmetic_id: p.cosmeticId, slug: p.slug, kind: p.kind, slot: null, name: p.name,
  price_coins: p.priceCoins ?? null, direct_price_minor: p.priceInr * 100, direct_currency: "INR",
  animated: Boolean(p.asset?.animation), source: "store", description: p.description || null, asset: p.asset || null,
  creator: creator ? { handle: creator.handle, display_name: creator.displayName } : null,
  collections: p.collection ? [p.collection] : [], released_at: p.releasedAt?.toISOString?.() || null,
  list_price_coins: p.listPriceCoins ?? p.priceCoins ?? null, list_direct_price_minor: p.listPriceMinor ?? p.priceInr * 100,
  markdown_percent: p.markdownPercent || 0, hd: Boolean(p.hd), limited_edition: Boolean(p.limited), seasonal: Boolean(p.seasonal),
  season_label: p.seasonLabel || null, tags: p.tags || [],
});

export default async function storeApiV1(request) {
  if (request.method === "OPTIONS") return new Response(null, { status: 204, headers: cors(request) });
  try {
    return await handleStoreApiV1(request, await storeDb());
  } catch (error) {
    return apiFailure(request, error);
  }
}

// Separate database access from dispatch so protocol handlers can be verified with deterministic database fakes.
export async function handleStoreApiV1(request, db) {
  if (request.method === "OPTIONS") return new Response(null, { status: 204, headers: cors(request) });
  try {
    const path = normalizePath(new URL(request.url).pathname);
    if (path === "/api/v1/auth/challenge/" && request.method === "POST") return challenge(db, request);
    if (path === "/api/v1/auth/verify/" && request.method === "POST") return verify(db, request);
    if (path === "/api/v1/auth/logout/" && request.method === "POST") return logout(db, request);
    if (path === "/api/v1/catalog/cosmetics/" && request.method === "GET") return catalog(db, request);
    if (path === "/api/v1/catalog/community/" && request.method === "GET") return communityCatalog(db, request);
    if (path === "/api/v1/catalog/featured/" && request.method === "GET") return featured(db, request);
    if (path === "/api/v1/creators/" && request.method === "GET") return creators(db, request);
    if (path.startsWith("/api/v1/creators/") && request.method === "GET") return creatorPage(db, request, path.slice("/api/v1/creators/".length).replace(/\/$/, ""));
    if (path === "/api/v1/referral/" && request.method === "GET") return creatorReferral(db, request);
    if (path === "/api/v1/me/" && request.method === "GET") return profile(db, request, await requiredSession(db, request));
    if (path === "/api/v1/me/badge/" && request.method === "PUT") return updateBadge(db, request, await requiredSession(db, request));
    if (path === "/api/v1/me/coins/buy/" && request.method === "POST") return buyWithMerit(db, request, await requiredSession(db, request));
    if (path === "/api/v1/me/creator-link/" && request.method === "POST") return creatorLink(db, request, await requiredSession(db, request));
    if (path === "/api/v1/me/connections/" && request.method === "GET") return connectionsRoute(db, request, await requiredSession(db, request));
    if (path === "/api/v1/me/connections/discord/start/" && request.method === "POST") return startDiscordRoute(db, request, await requiredSession(db, request));
    if (path === "/api/v1/me/connections/discord/" && request.method === "DELETE") return unlinkDiscordRoute(db, request, await requiredSession(db, request));
    if (path === "/api/v1/me/rewards/" && request.method === "GET") return rewardsView(db, request, await requiredSession(db, request));
    if (path === "/api/v1/me/rewards/recheck/" && request.method === "POST") return recheckRewardsRoute(db, request, await requiredSession(db, request));
    const attemptMatch = path.match(/^\/api\/v1\/me\/connections\/discord\/attempts\/([a-f0-9-]{36})\/$/i);
    if (attemptMatch && request.method === "GET") return discordAttemptRouteHandler(db, request, await requiredSession(db, request), attemptMatch[1]);
    if (path === "/api/v1/me/inventory/" && request.method === "GET") return inventory(db, request);
    if (path === "/api/v1/me/changes/" && request.method === "GET") return changes(db, request);
    if (path === "/api/v1/me/equipped/" && request.method === "PUT") return equip(db, request);
    if (path === "/api/v1/me/emotes/" && request.method === "PUT") return setEmotes(db, request);
    if (path === "/api/v1/store-link/approve/" && request.method === "POST") return launcherApproveLink(db, request);
    if (path === "/api/v1/me/wallet/" && request.method === "GET") return wallet(db, request);
    if (path === "/api/v1/me/orders/" && request.method === "GET") return orders(db, request);
    if (path === "/api/v1/players/cosmetics/" && request.method === "GET") return playerCosmetics(db, request);
    return json({ error: "not_found" }, 404, cors(request));
  } catch (error) {
    return apiFailure(request, error);
  }
}

function apiFailure(request, error) {
  if (error.message === "REQUEST_TOO_LARGE") return json({ error: "request_too_large" }, 413, cors(request));
  if (error.message === "BAD_JSON") return json({ error: "invalid_request" }, 400, cors(request));
  if (error.message === "STORE_NOT_CONFIGURED") return json({ error: "unavailable" }, 503, cors(request));
  console.error("Launcher Store API failed", error.message);
  return json({ error: "unavailable" }, 503, cors(request));
}

export function normalizePath(path) {
  if (path.startsWith("/.netlify/functions/store-api-v1/")) return `/api/v1/${path.slice("/.netlify/functions/store-api-v1/".length)}`;
  return path;
}
function cors(request) {
  const origin = request.headers.get("origin");
  const headers = { "Access-Control-Allow-Methods": "GET,POST,PUT,DELETE,OPTIONS", "Access-Control-Allow-Headers": "Authorization,Content-Type,If-None-Match,If-Match", "Access-Control-Expose-Headers": "ETag,Retry-After", "Access-Control-Max-Age": "600", Vary: "Origin" };
  if (origin && /^https:\/\/(tgglauncher\.netlify\.app|store\.flintclient\.com)$/.test(origin)) headers["Access-Control-Allow-Origin"] = origin;
  return headers;
}
async function challenge(db, request) {
  await bodyJson(request, 1024);
  const challengeId = randomUUID();
  const serverId = randomBytes(20).toString("hex");
  const expiresAt = new Date(Date.now() + 2 * 60_000);
  await db.collection("store_auth_challenges").insertOne({ _id: challengeId, serverId, expiresAt, createdAt: new Date() });
  return json({ challengeId, serverId, expiresAt: expiresAt.toISOString() }, 200, cors(request));
}
async function verify(db, request) {
  const input = await bodyJson(request, 4096);
  if (typeof input.challengeId !== "string" || !validName(input.username)) return json({ error: "challenge_invalid" }, 400, cors(request));
  const challenge = await db.collection("store_auth_challenges").findOneAndDelete({ _id: input.challengeId, expiresAt: { $gt: new Date() } });
  const proof = challenge?.value ?? challenge;
  if (!proof) return json({ error: "challenge_invalid" }, 400, cors(request));
  const url = new URL("https://sessionserver.mojang.com/session/minecraft/hasJoined");
  url.searchParams.set("username", input.username);
  url.searchParams.set("serverId", proof.serverId);
  const controller = new AbortController();
  const timeout = setTimeout(() => controller.abort(), 8000);
  let profile;
  try {
    const response = await fetch(url, { headers: { Accept: "application/json" }, signal: controller.signal });
    if (response.status === 204) return json({ error: "not_verified" }, 403, cors(request));
    if (!response.ok) return json({ error: "verification_unavailable" }, 503, cors(request));
    profile = await response.json();
  } finally { clearTimeout(timeout); }
  const uuid = dashed(profile.id);
  const name = typeof profile.name === "string" ? profile.name : "";
  if (!uuid || !validName(name) || name.toLowerCase() !== input.username.toLowerCase()) return json({ error: "not_verified" }, 403, cors(request));
  const now = new Date();
  await db.collection("store_accounts").updateOne({ _id: uuid }, { $set: { uuid, name, lastSeenAt: now, updatedAt: now }, $setOnInsert: { createdAt: now, version: 1, balance: 0, owned: [], equipped: {}, emotes: Array(8).fill(null), badges: ["default"], badge: "default" } }, { upsert: true });
  const token = randomBytes(32).toString("base64url");
  const expiresAt = new Date(now.getTime() + 30 * 24 * 60 * 60_000);
  await db.collection("store_sessions").insertOne({ tokenHash: deviceHash(token), uuid, createdAt: now, expiresAt, revokedAt: null });
  return json({ token, expiresAt: expiresAt.toISOString(), player: { uuid, name } }, 200, cors(request));
}
async function logout(db, request) {
  const session = await sessionFor(db, request);
  if (session) await db.collection("store_sessions").updateOne({ _id: session._id }, { $set: { revokedAt: new Date() } });
  return json({ ok: true }, 200, cors(request));
}
async function sessionFor(db, request) {
  const token = request.headers.get("authorization")?.match(/^Bearer\s+([A-Za-z0-9_-]{32,128})$/i)?.[1];
  if (!token) return null;
  return db.collection("store_sessions").findOne({ tokenHash: deviceHash(token), revokedAt: null, expiresAt: { $gt: new Date() } });
}
async function requiredSession(db, request) {
  const session = await sessionFor(db, request);
  return session;
}
async function catalog(db, request) {
  const rows = await db.collection("store_products").find({ active: true }).sort({ createdAt: -1 }).limit(300).toArray();
  const handles = [...new Set(rows.map((p) => p.creatorHandle).filter(Boolean))];
  const creators = await db.collection("store_creators").find({ handle: { $in: handles }, active: true }).toArray();
  const byHandle = new Map(creators.map((creator) => [creator.handle, creator]));
  const items = rows.filter((p) => p.cosmeticId).map((product) => publicCosmetic(product, byHandle.get(product.creatorHandle)));
  const grouped = new Map();
  for (const product of rows.filter((p) => p.collection && p.cosmeticId)) {
    const group = grouped.get(product.collection) || [];
    group.push(product.cosmeticId);
    grouped.set(product.collection, group);
  }
  const collections = [...grouped].map(([slug, ids]) => ({ slug, title: slug.replace(/[-_]/g, " "), description: null, cosmetic_ids: ids }));
  const body = { schema: 1, items, collections };
  const etag = `"k1-${createHash("sha256").update(JSON.stringify(body)).digest("hex").slice(0, 32)}"`;
  if (request.headers.get("if-none-match") === etag) return new Response(null, { status: 304, headers: { ETag: etag, ...cors(request) } });
  return json(body, 200, { ETag: etag, ...cors(request) });
}
async function activeConditionalRewards(db, uuid) {
  const link = await db.collection("store_discord_links").findOne({ uuid });
  if (!link) return [];
  const rewards = await db.collection("store_rewards").find({ active: true, requirement: { $in: ["discord_member", "discord_booster"] } }).toArray();
  return rewards.filter((reward) => reward.requirement === "discord_member" ? link.member && !link.pending : link.booster && !link.pending);
}
async function ownsCosmetic(db, uuid, cosmeticId) {
  if (await db.collection("store_entitlements").findOne({ uuid, cosmeticId, active: true })) return true;
  return (await activeConditionalRewards(db, uuid)).some((reward) => reward.cosmeticId === cosmeticId);
}
async function claimFirstLaunch(db, account) {
  const reward = await db.collection("store_rewards").findOne({ requirement: "first_launch", active: true, cosmeticId: { $exists: true } });
  if (!reward) return false;
  const product = await db.collection("store_products").findOne({ cosmeticId: reward.cosmeticId, active: true });
  if (!product) return false;
  const mongoSession = db.client.startSession();
  let granted = false;
  try {
    await mongoSession.withTransaction(async () => {
      const prior = await db.collection("store_entitlements").findOne({ uuid: account.uuid, cosmeticId: product.cosmeticId, active: true }, { session: mongoSession });
      if (prior) return;
      await db.collection("store_entitlements").insertOne({ uuid: account.uuid, cosmeticId: product.cosmeticId, source: "first_launch", grantedAt: new Date(), active: true }, { session: mongoSession });
      await db.collection("store_accounts").updateOne({ _id: account.uuid }, { $inc: { version: 1 } }, { session: mongoSession });
      granted = true;
    });
  } finally { await mongoSession.endSession(); }
  return granted;
}
async function inventory(db, request) {
  const session = await requiredSession(db, request);
  if (!session) return json({ error: "unauthorized" }, 401, cors(request));
  let account = await db.collection("store_accounts").findOne({ _id: session.uuid });
  if (!account) return json({ error: "unauthorized" }, 401, cors(request));
  if (await claimFirstLaunch(db, account)) account = await db.collection("store_accounts").findOne({ _id: session.uuid });
  const etag = `W/"inv-${account.uuid.replaceAll("-", "")}-${account.version || 1}"`;
  if (request.headers.get("if-none-match") === etag) return new Response(null, { status: 304, headers: { ETag: etag, ...cors(request) } });
  const ownedRows = await db.collection("store_entitlements").find({ uuid: account.uuid, active: true }).toArray();
  const conditional = await activeConditionalRewards(db, account.uuid);
  const ids = [...new Set([...ownedRows.map((entry) => entry.cosmeticId), ...conditional.map((entry) => entry.cosmeticId)])];
  const products = await db.collection("store_products").find({ cosmeticId: { $in: ids } }).toArray();
  const byId = new Map(products.map((product) => [product.cosmeticId, product]));
  const owned = ownedRows.map((entry) => {
    const product = byId.get(entry.cosmeticId);
    return product ? { cosmetic_id: product.cosmeticId, slug: product.slug, kind: product.kind, name: product.name, source: entry.source || "purchase", obtained_via: entry.source || "purchase", granted_at: entry.grantedAt?.toISOString?.() || null, gift: Boolean(entry.gift), gift_from: entry.giftFrom || null, gift_message: entry.giftMessage || null, permanence: "permanent", state: "owned", price_coins: product.priceCoins ?? null, direct_price_minor: product.priceInr * 100, direct_currency: "INR", asset: product.asset || null } : null;
  }).filter(Boolean);
  const ownedSet = new Set(ownedRows.map((entry) => entry.cosmeticId));
  for (const reward of conditional) {
    if (ownedSet.has(reward.cosmeticId)) continue;
    const product = byId.get(reward.cosmeticId);
    if (product) owned.push({ cosmetic_id: product.cosmeticId, slug: product.slug, kind: product.kind, name: product.name, source: "reward", obtained_via: reward.requirement, granted_at: null, gift: false, permanence: "conditional", state: "eligible", price_coins: null, direct_price_minor: null, direct_currency: null, asset: product.asset || null });
  }
  const response = { version: account.version || 1, minecraft_uuid: account.uuid, name: account.name, balance: account.balance || 0, owned, equipped: account.equipped || {}, emotes: account.emotes || Array(8).fill(null) };
  return json(response, 200, { ETag: etag, ...cors(request) });
}
async function changes(db, request) {
  const session = await requiredSession(db, request);
  if (!session) return json({ error: "unauthorized" }, 401, cors(request));
  const account = await db.collection("store_accounts").findOne({ _id: session.uuid }, { projection: { version: 1 } });
  if (!account) return json({ error: "unauthorized" }, 401, cors(request));
  const since = Number(new URL(request.url).searchParams.get("since"));
  return json({ changed: !Number.isFinite(since) || since !== (account.version || 1), version: account.version || 1, pollAfterSeconds: 25 }, 200, cors(request));
}
async function equip(db, request) {
  const session = await requiredSession(db, request);
  if (!session) return json({ error: "unauthorized" }, 401, cors(request));
  const input = await bodyJson(request, 4096);
  const slot = typeof input.slot === "string" ? input.slot : "";
  if (!new Set(["cape", "back", "head", "aura", "pet", "shield", "hands"]).has(slot)) return json({ error: "invalid_slot" }, 400, cors(request));
  let product = null;
  if (input.cosmeticId !== null) {
    product = await db.collection("store_products").findOne({ cosmeticId: input.cosmeticId, active: true });
    const owned = product && await ownsCosmetic(db, session.uuid, product.cosmeticId);
    if (!owned) return json({ error: "not_owned" }, 403, cors(request));
    if (slotFor(product.kind) !== slot) return json({ error: "wrong_slot" }, 400, cors(request));
  }
  const update = input.cosmeticId === null ? { $unset: { [`equipped.${slot}`]: "" }, $inc: { version: 1 } } : { $set: { [`equipped.${slot}`]: product.cosmeticId }, $inc: { version: 1 } };
  await db.collection("store_accounts").updateOne({ _id: session.uuid }, update);
  const account = await db.collection("store_accounts").findOne({ _id: session.uuid }, { projection: { version: 1 } });
  return json({ ok: true, version: account?.version || 1 }, 200, cors(request));
}
async function setEmotes(db, request) {
  const session = await requiredSession(db, request);
  if (!session) return json({ error: "unauthorized" }, 401, cors(request));
  const input = await bodyJson(request, 8192);
  if (!Array.isArray(input.slots) || input.slots.length !== 8) return json({ error: "invalid_slots" }, 400, cors(request));
  const slots = [];
  for (const id of input.slots) {
    if (id === null) { slots.push(null); continue; }
    const product = await db.collection("store_products").findOne({ cosmeticId: id, kind: "emote", active: true });
    const entitlement = product && await db.collection("store_entitlements").findOne({ uuid: session.uuid, cosmeticId: id, active: true });
    if (!entitlement) return json({ error: "not_an_emote" }, 400, cors(request));
    slots.push(id);
  }
  await db.collection("store_accounts").updateOne({ _id: session.uuid }, { $set: { emotes: slots }, $inc: { version: 1 } });
  const account = await db.collection("store_accounts").findOne({ _id: session.uuid }, { projection: { version: 1 } });
  return json({ emotes: slots, version: account?.version || 1 }, 200, cors(request));
}
async function launcherApproveLink(db, request) {
  const session = await requiredSession(db, request);
  if (!session) return json({ error: "unauthorized" }, 401, cors(request));
  const account = await db.collection("store_accounts").findOne({ _id: session.uuid });
  if (!account) return json({ error: "unauthorized" }, 401, cors(request));
  return approveLauncherLink(db, request, { uuid: account.uuid, name: account.name });
}
async function connectionsRoute(db, request, session) {
  if (!session) return json({ error: "unauthorized" }, 401, cors(request));
  return json(await connectionsView(db, session.uuid), 200, cors(request));
}
async function startDiscordRoute(db, request, session) {
  if (!session) return json({ error: "unauthorized" }, 401, cors(request));
  const response = await startDiscordLink(db, session.uuid);
  const headers = new Headers(response.headers);
  Object.entries(cors(request)).forEach(([key, value]) => headers.set(key, value));
  return new Response(response.body, { status: response.status, headers });
}
async function unlinkDiscordRoute(db, request, session) {
  if (!session) return json({ error: "unauthorized" }, 401, cors(request));
  return json(await unlinkDiscord(db, session.uuid), 200, cors(request));
}
async function discordAttemptRouteHandler(db, request, session, attemptId) {
  if (!session) return json({ error: "unauthorized" }, 401, cors(request));
  const response = await discordAttemptRoute(db, session.uuid, attemptId);
  const headers = new Headers(response.headers);
  Object.entries(cors(request)).forEach(([key, value]) => headers.set(key, value));
  return new Response(response.body, { status: response.status, headers });
}
async function recheckRewardsRoute(db, request, session) {
  if (!session) return json({ error: "unauthorized" }, 401, cors(request));
  const current = await db.collection("store_accounts").findOne({ _id: session.uuid }, { projection: { rewardsRecheckedAt: 1 } });
  if (current?.rewardsRecheckedAt && Date.now() - current.rewardsRecheckedAt.getTime() < 60_000) {
    const next = new Date(current.rewardsRecheckedAt.getTime() + 60_000);
    return json({ error: "rate_limited", next_allowed_at: next.toISOString() }, 429, { ...cors(request), "Retry-After": String(Math.max(1, Math.ceil((next.getTime() - Date.now()) / 1000))) });
  }
  await db.collection("store_accounts").updateOne({ _id: session.uuid }, { $set: { rewardsRecheckedAt: new Date() } });
  const connection = await recheckDiscord(db, session.uuid);
  if (connection.error) return json(connection, connection.status || 503, cors(request));
  const rewardResponse = await rewardsView(db, request, session);
  const rewards = await rewardResponse.json();
  return json({ connection, rewards }, 200, cors(request));
}
async function wallet(db, request) {
  const session = await requiredSession(db, request);
  if (!session) return json({ error: "unauthorized" }, 401, cors(request));
  const account = await db.collection("store_accounts").findOne({ _id: session.uuid }, { projection: { balance: 1 } });
  const ledger = await db.collection("store_wallet_ledger").find({ uuid: session.uuid }).sort({ createdAt: -1 }).limit(200).toArray();
  return json({ balance: account?.balance || 0, ledger: ledger.map((entry) => ({ delta: entry.delta, balance_after: entry.balanceAfter, reason: entry.reason, created_at: entry.createdAt?.toISOString?.() || null })) }, 200, cors(request));
}
async function orders(db, request) {
  const session = await requiredSession(db, request);
  if (!session) return json({ error: "unauthorized" }, 401, cors(request));
  const rows = await db.collection("store_orders").find({ minecraftUuid: session.uuid }).sort({ createdAt: -1 }).limit(100).toArray();
  return json({ orders: rows.map((o) => ({ id: String(o._id), kind: "cosmetic", status: o.status, payment_method: o.paymentMethod || "upi_manual", test_mode: false, item: o.productSnapshot?.name || "Cosmetic", coins: o.coins ?? null, amount_minor: o.paymentMethod === "merit" ? null : String((o.amountInr || 0) * 100), currency: o.currency || "INR", created_at: o.createdAt?.toISOString?.(), gift: Boolean(o.gift), recipient_name: o.recipientName || null, reference: o.reference })) }, 200, cors(request));
}
async function playerCosmetics(db, request) {
  const ids = [...new Set((new URL(request.url).searchParams.get("uuids") || "").split(",").map(dashed).filter(Boolean))].slice(0, 100);
  const accounts = await db.collection("store_accounts").find({ _id: { $in: ids } }, { projection: { equipped: 1 } }).toArray();
  const cosmeticIds = [...new Set(accounts.flatMap((account) => Object.values(account.equipped || {}).filter((id) => typeof id === "string")))];
  const accountIds = accounts.map((account) => account._id);
  const products = cosmeticIds.length
    ? await db.collection("store_products").find({ cosmeticId: { $in: cosmeticIds }, active: true }, { projection: { cosmeticId: 1, kind: 1, asset: 1 } }).toArray()
    : [];
  const entitlements = cosmeticIds.length
    ? await db.collection("store_entitlements").find({ uuid: { $in: accountIds }, cosmeticId: { $in: cosmeticIds }, active: true }).toArray()
    : [];
  const links = accountIds.length
    ? await db.collection("store_discord_links").find({ uuid: { $in: accountIds } }).toArray()
    : [];
  const rewards = cosmeticIds.length
    ? await db.collection("store_rewards").find({ active: true, requirement: { $in: ["discord_member", "discord_booster"] } }).toArray()
    : [];
  const productById = new Map(products.map((product) => [product.cosmeticId, product]));
  const owned = new Set(entitlements.map((entry) => `${entry.uuid}:${entry.cosmeticId}`));
  const linkByAccount = new Map(links.map((link) => [link.uuid, link]));
  const conditionalByCosmetic = new Map();
  for (const reward of rewards) {
    const requirements = conditionalByCosmetic.get(reward.cosmeticId) || [];
    requirements.push(reward.requirement);
    conditionalByCosmetic.set(reward.cosmeticId, requirements);
  }
  const players = {};
  for (const account of accounts) {
    const slots = {};
    for (const [slot, cosmeticId] of Object.entries(account.equipped || {})) {
      const product = productById.get(cosmeticId);
      if (!product) continue;
      let hasAccess = owned.has(`${account._id}:${cosmeticId}`);
      if (!hasAccess) {
        const link = linkByAccount.get(account._id);
        const requirements = conditionalByCosmetic.get(cosmeticId) || [];
        hasAccess = Boolean(link && !link.pending && requirements.some((requirement) => requirement === "discord_member" ? link.member : link.booster));
      }
      if (hasAccess) slots[slot] = { cosmetic_id: cosmeticId, kind: product.kind, asset: product.asset || null };
    }
    players[account._id] = slots;
  }
  return json({ players }, 200, cors(request));
}
