// Route handlers kept separate from the core launcher API for catalog merchandising and profile endpoints.
import { createHash, randomUUID } from "node:crypto";
import { bodyJson, json } from "./store-core.mjs";
import { discordConfig } from "./store-discord.mjs";

const BADGES = ["default", "owner", "co_owner", "developer", "staff", "content_creator", "trial_creator", "vip", "special"];
const strongEtag = (body, prefix) => `"${prefix}-${createHash("sha256").update(JSON.stringify(body)).digest("hex").slice(0, 32)}"`;
const canonicalUuid = (v) => typeof v === "string" && /^[a-f0-9]{8}-[a-f0-9]{4}-4[a-f0-9]{3}-[89ab][a-f0-9]{3}-[a-f0-9]{12}$/i.test(v);
const noStore = { "Cache-Control": "no-store" };

export async function profile(db, request, session) {
  if (!session) return json({ error: "unauthorized" }, 401, noStore);
  const account = await db.collection("store_accounts").findOne({ _id: session.uuid });
  if (!account) return json({ error: "unauthorized" }, 401, noStore);
  return json({ uuid: account.uuid, badges: account.badges || ["default"], badge: account.badge || "default" }, 200, noStore);
}
export async function updateBadge(db, request, session) {
  if (!session) return json({ error: "unauthorized" }, 401, noStore);
  const input = await bodyJson(request, 1024);
  if (!BADGES.includes(input.tag)) return json({ error: "invalid_tag" }, 400, noStore);
  const account = await db.collection("store_accounts").findOne({ _id: session.uuid });
  if (!account) return json({ error: "unauthorized" }, 401, noStore);
  const changes = (account.badgeChanges || []).filter((date) => date instanceof Date && date.getTime() > Date.now() - 60_000);
  if (changes.length >= 10) return json({ error: "rate_limited" }, 429, noStore);
  const badges = Array.isArray(account.badges) ? account.badges : ["default"];
  if (!badges.includes(input.tag)) return json({ error: "not_owned" }, 403, noStore);
  changes.push(new Date());
  await db.collection("store_accounts").updateOne({ _id: session.uuid }, { $set: { badge: input.tag, badgeChanges: changes } });
  return json({ badge: input.tag, badges }, 200, noStore);
}
export async function communityCatalog(db, request) {
  const rewards = await db.collection("store_rewards").find({ active: true }).sort({ sort: 1 }).limit(300).toArray();
  const products = await db.collection("store_products").find({ cosmeticId: { $in: rewards.map((r) => r.cosmeticId) } }).toArray();
  const byId = new Map(products.map((p) => [p.cosmeticId, p]));
  const items = rewards.map((reward) => {
    const product = byId.get(reward.cosmeticId);
    if (!product) return null;
    return {
      cosmetic_id: product.cosmeticId, slug: product.slug, kind: product.kind, name: product.name,
      description: product.description || null, category: "community",
      requirement: { type: reward.requirement, label: reward.label || reward.requirement, description: reward.description || null },
      permanence: reward.requirement.startsWith("discord_") ? "conditional" : "permanent",
      starts_at: reward.startsAt?.toISOString?.() ?? null, ends_at: reward.endsAt?.toISOString?.() ?? null,
      sort: reward.sort || 0, asset: product.asset || null, animated: Boolean(product.asset?.animation), hd: false,
      categories: ["static", "flint"], origin: "flint", publisher: { name: "TGGClient" },
    };
  }).filter(Boolean);
  const body = { schema: 1, enabled: rewards.length > 0, discord_enabled: Boolean(discordConfig()), invite_url: process.env.DISCORD_INVITE_URL || null, rewards: items };
  const etag = strongEtag(body, "c1");
  if (request.headers.get("if-none-match") === etag) return new Response(null, { status: 304, headers: { ETag: etag } });
  return json(body, 200, { ETag: etag });
}
export async function featured(db, request) {
  const row = await db.collection("store_featured").findOne({ _id: "home", active: true });
  if (!row) return json({ error: "not_found" }, 404);
  const body = { schema: 1, banners: row.banners || [], featured: row.featured || [], collections: row.collections || [], rotate_ms: row.rotateMs || 6000 };
  return json(body, 200, { ETag: strongEtag(body, "home") });
}
export async function creators(db, request) {
  const rows = await db.collection("store_creators").find({ active: true }).sort({ displayName: 1 }).limit(200).toArray();
  const list = await Promise.all(rows.map(async (creator) => {
    const count = await db.collection("store_products").countDocuments({ active: true, creatorHandle: creator.handle });
    const preview = await db.collection("store_products").find({ active: true, creatorHandle: creator.handle }).sort({ createdAt: -1 }).limit(3).project({ cosmeticId: 1 }).toArray();
    return publicCreator(creator, count, preview.map((p) => ({ cosmetic_id: p.cosmeticId })));
  }));
  const body = { schema: 1, creators: list };
  return json(body, 200, { ETag: strongEtag(body, "creators") });
}
export async function creatorPage(db, request, handle) {
  if (!/^[A-Za-z0-9][A-Za-z0-9_.-]{0,39}$/.test(handle)) return json({ error: "not_found" }, 404);
  const creator = await db.collection("store_creators").findOne({ handle: new RegExp(`^${handle}$`, "i"), active: true });
  if (!creator) return json({ error: "not_found" }, 404);
  const products = await db.collection("store_products").find({ active: true, creatorHandle: creator.handle }).sort({ createdAt: -1 }).limit(250).toArray();
  const cosmetics = products.map((p) => ({
    cosmetic_id: p.cosmeticId, slug: p.slug, kind: p.kind, name: p.name, price_coins: p.priceCoins,
    direct_price_minor: p.priceInr * 100, direct_currency: "INR", animated: Boolean(p.asset?.animation), source: "store", asset: p.asset || null,
  }));
  const body = { schema: 1, creator: publicCreator(creator, products.length), cosmetics, featured: creator.featured || [], sections: creator.sections || [] };
  return json(body, 200, { ETag: strongEtag(body, "creator") });
}
export async function creatorReferral(db, request) {
  const ref = new URL(request.url).searchParams.get("ref")?.trim();
  if (!ref || !/^[A-Za-z0-9_]{3,20}$/.test(ref)) return json({ error: "invalid" }, 400);
  const creator = await db.collection("store_creators").findOne({ active: true, $or: [{ code: new RegExp(`^${escapeRegex(ref)}$`, "i") }, { handle: new RegExp(`^${escapeRegex(ref)}$`, "i") }, { aliases: { $elemMatch: { $regex: `^${escapeRegex(ref)}$`, $options: "i" } } }] });
  if (!creator) return json({ ok: false }, 404);
  return json({ ok: true, creator: { code: creator.code, name: creator.displayName, username: creator.handle } }, 200, noStore);
}
export async function connections(db, session) {
  if (!session) return json({ error: "unauthorized" }, 401, noStore);
  return json({ schema: 1, enabled: false, reason: "discord_unconfigured", invite_url: process.env.DISCORD_INVITE_URL || null, discord: null }, 200, noStore);
}
export async function discordStart(db, session) {
  if (!session) return json({ error: "unauthorized" }, 401, noStore);
  return json({ error: "discord_unconfigured" }, 503, noStore);
}
export async function discordAttempt(db, request, session, attemptId) {
  if (!session) return json({ error: "unauthorized" }, 401, noStore);
  return json({ error: "not_found" }, 404, noStore);
}
export async function discordDelete(db, session) {
  if (!session) return json({ error: "unauthorized" }, 401, noStore);
  const result = await db.collection("store_discord_links").deleteOne({ uuid: session.uuid });
  if (result.deletedCount) await db.collection("store_accounts").updateOne({ _id: session.uuid }, { $inc: { version: 1 } });
  return json({ ok: true, unlinked: result.deletedCount > 0 }, 200, noStore);
}
export async function rewardsView(db, request, session) {
  if (!session) return json({ error: "unauthorized" }, 401, noStore);
  const rewardRows = await db.collection("store_rewards").find({ active: true }).sort({ sort: 1 }).limit(100).toArray();
  const owned = await db.collection("store_entitlements").find({ uuid: session.uuid, active: true }).toArray();
  const ownedIds = new Set(owned.map((entry) => entry.cosmeticId));
  const link = await db.collection("store_discord_links").findOne({ uuid: session.uuid });
  const configured = Boolean(discordConfig());
  const standing = configured ? {
    linked: Boolean(link), member: Boolean(link?.member), booster: Boolean(link?.booster), pending: Boolean(link?.pending),
    state: link?.state || "disconnected",
  } : null;
  const rewards = rewardRows.map((reward) => {
    let status = ownedIds.has(reward.cosmeticId) ? "owned" : "locked";
    if (!ownedIds.has(reward.cosmeticId) && reward.requirement === "discord_member" && link?.state === "unavailable") status = "unavailable";
    else if (!ownedIds.has(reward.cosmeticId) && reward.requirement === "discord_member" && link?.member) status = "eligible";
    else if (!ownedIds.has(reward.cosmeticId) && reward.requirement === "discord_booster" && link?.state === "unavailable") status = "unavailable";
    else if (!ownedIds.has(reward.cosmeticId) && reward.requirement === "discord_booster" && link?.booster) status = "eligible";
    return {
      cosmetic_id: reward.cosmeticId, requirement: reward.requirement,
      permanence: reward.requirement.startsWith("discord_") ? "conditional" : "permanent", status,
      action: { kind: status !== "locked" ? "none" : reward.requirement === "first_launch" ? "launch" : reward.requirement === "discord_booster" ? "boost_discord" : reward.requirement === "discord_member" ? "join_discord" : "none" },
    };
  });
  return json({ schema: 1, discord: standing, rewards }, 200, noStore);
}
export async function buyWithMerit(db, request, session) {
  if (!session) return json({ error: "unauthorized" }, 401, noStore);
  const input = await bodyJson(request, 4096);
  const cosmeticId = input.cosmeticId;
  const key = input.idempotencyKey;
  if (!canonicalUuid(cosmeticId) || typeof key !== "string" || !/^[A-Za-z0-9_-]{8,128}$/.test(key)) return json({ error: "invalid" }, 400, noStore);
  const purchases = db.collection("store_coin_purchases");
  const replay = await purchases.findOne({ uuid: session.uuid, idempotencyKey: key });
  if (replay) return json({ ok: true, replay: true, order_id: replay.orderId, status: "paid", balance: replay.balanceAfter }, 200, noStore);
  const product = await db.collection("store_products").findOne({ cosmeticId, active: true, priceCoins: { $ne: null } });
  if (!product || !Number.isSafeInteger(product.priceCoins)) return json({ error: "not_for_sale" }, 409, noStore);
  if (await db.collection("store_entitlements").findOne({ uuid: session.uuid, cosmeticId, active: true })) return json({ error: "already_owned" }, 409, noStore);
  if (input.expectedPrice != null && (!Number.isSafeInteger(input.expectedPrice) || input.expectedPrice !== product.priceCoins)) return json({ error: "price_changed", price_coins: product.priceCoins }, 409, noStore);
  const account = await db.collection("store_accounts").findOne({ _id: session.uuid }, { projection: { balance: 1 } });
  if ((account?.balance || 0) < product.priceCoins) return json({ error: "insufficient_coins", balance: account?.balance || 0 }, 409, noStore);
  const mongoSession = db.client.startSession();
  const orderId = randomUUID();
  const now = new Date();
  let balanceAfter = 0;
  try {
    await mongoSession.withTransaction(async () => {
      const existing = await purchases.findOne({ uuid: session.uuid, idempotencyKey: key }, { session: mongoSession });
      if (existing) { balanceAfter = existing.balanceAfter; return; }
      const updated = await db.collection("store_accounts").findOneAndUpdate(
        { _id: session.uuid, balance: { $gte: product.priceCoins } },
        { $inc: { balance: -product.priceCoins, version: 1 } },
        { returnDocument: "after", session: mongoSession },
      );
      const changed = updated?.value ?? updated;
      if (!changed) throw new Error("INSUFFICIENT_MERIT");
      balanceAfter = changed.balance || 0;
      await db.collection("store_entitlements").insertOne({ uuid: session.uuid, cosmeticId, source: "purchase", orderId, grantedAt: now, active: true }, { session: mongoSession });
      await purchases.insertOne({ uuid: session.uuid, idempotencyKey: key, orderId, cosmeticId, priceCoins: product.priceCoins, balanceAfter, createdAt: now }, { session: mongoSession });
      await db.collection("store_orders").insertOne({
        minecraftUuid: session.uuid, reference: orderId, productId: product._id,
        productSnapshot: { cosmeticId, slug: product.slug, name: product.name, kind: product.kind },
        accountType: "online", amountInr: 0, amountMinor: 0, currency: "MERIT", coins: product.priceCoins, status: "paid", paymentMethod: "merit", gift: false,
        idempotencyKey: key, createdAt: now, expiresAt: new Date(now.getTime() + 90 * 24 * 60 * 60_000),
      }, { session: mongoSession });
      await db.collection("store_wallet_ledger").insertOne({ uuid: session.uuid, delta: -product.priceCoins, balanceAfter, reason: "cosmetic_purchase", orderId, createdAt: now }, { session: mongoSession });
    });
  } catch (error) {
    if (error.message === "INSUFFICIENT_MERIT") return json({ error: "insufficient_coins", balance: account?.balance || 0 }, 409, noStore);
    if (error.code === 11000) {
      const previous = await purchases.findOne({ uuid: session.uuid, idempotencyKey: key });
      if (previous) return json({ ok: true, replay: true, order_id: previous.orderId, status: "paid", balance: previous.balanceAfter }, 200, noStore);
      return json({ error: "already_owned" }, 409, noStore);
    }
    throw error;
  } finally { await mongoSession.endSession(); }
  return json({ ok: true, replay: false, order_id: orderId, status: "paid", balance: balanceAfter, price_coins: product.priceCoins, coupons: [] }, 200, noStore);
}

export async function creatorLink(db, request, session) {
  if (!session) return json({ error: "unauthorized" }, 401, noStore);
  const input = await bodyJson(request, 2048);
  const code = typeof input.code === "string" ? input.code.toUpperCase().replace(/[^A-Z0-9]/g, "") : "";
  if (!/^[A-Z0-9]{8}$/.test(code)) return json({ error: "invalid_code" }, 400, noStore);
  const account = await db.collection("store_accounts").findOne({ _id: session.uuid });
  if (!account) return json({ error: "unauthorized" }, 401, noStore);
  if (account.creatorHandle) return json({ error: "already_linked" }, 409, noStore);
  const linkCode = await db.collection("store_creator_link_codes").findOne({ code, usedAt: null, expiresAt: { $gt: new Date() } });
  if (!linkCode) return json({ error: "invalid_code" }, 400, noStore);
  const creator = await db.collection("store_creators").findOne({ handle: linkCode.handle, active: true });
  if (!creator) return json({ error: "invalid_code" }, 400, noStore);
  const now = new Date();
  const mongoSession = db.client.startSession();
  let granted = 0;
  let version = account.version || 1;
  try {
    await mongoSession.withTransaction(async () => {
      const claimed = await db.collection("store_creator_link_codes").updateOne({ _id: linkCode._id, usedAt: null }, { $set: { usedAt: now, usedBy: session.uuid } }, { session: mongoSession });
      if (claimed.modifiedCount !== 1) throw new Error("CREATOR_CODE_USED");
      const linked = await db.collection("store_accounts").updateOne({ _id: session.uuid, creatorHandle: { $exists: false } }, { $set: { creatorHandle: creator.handle }, $inc: { version: 1 } }, { session: mongoSession });
      if (linked.modifiedCount !== 1) throw new Error("CREATOR_ALREADY_LINKED");
      const products = await db.collection("store_products").find({ creatorHandle: creator.handle, active: true }, { session: mongoSession }).toArray();
      for (const product of products) {
        const entitlement = await db.collection("store_entitlements").updateOne(
          { uuid: session.uuid, cosmeticId: product.cosmeticId },
          { $setOnInsert: { uuid: session.uuid, cosmeticId: product.cosmeticId, source: "creator", orderId: null, grantedAt: now, active: true } },
          { upsert: true, session: mongoSession },
        );
        granted += entitlement.upsertedCount;
      }
      const after = await db.collection("store_accounts").findOne({ _id: session.uuid }, { projection: { version: 1 }, session: mongoSession });
      version = after?.version || version + 1;
    });
  } catch (error) {
    if (error.message === "CREATOR_CODE_USED") return json({ error: "invalid_code" }, 400, noStore);
    if (error.message === "CREATOR_ALREADY_LINKED") return json({ error: "already_linked" }, 409, noStore);
    throw error;
  } finally { await mongoSession.endSession(); }
  return json({ creator: { username: creator.handle, display_name: creator.displayName }, capesOwned: granted, capesGiven: creator.capesGiven || 0, version }, 200, noStore);
}

export function publicCreator(creator, count = 0, previewItems = undefined) {
  const publicAsset = (value) => {
    if (typeof value !== "string" || !value) return null;
    if (!value.startsWith("/assets/")) return value;
    let base = "https://tgglauncher.netlify.app";
    try {
      const configured = new URL(process.env.STORE_SITE_BASE_URL || base);
      if (configured.protocol === "https:" && configured.pathname === "/" && !configured.search && !configured.hash && !configured.username && !configured.password) base = configured.origin;
    } catch { /* Use the documented public Store origin. */ }
    return new URL(value, base).href;
  };
  return {
    handle: creator.handle, display_name: creator.displayName, accent: creator.accent || null, bio: creator.bio || null,
    links: creator.links || [], item_count: count, avatar_url: publicAsset(creator.avatarUrl), banner_url: publicAsset(creator.bannerUrl),
    ...(previewItems ? { preview_items: previewItems } : {}),
  };
}
function escapeRegex(value) { return value.replace(/[.*+?^${}()|[\]\\]/g, "\\$&"); }
