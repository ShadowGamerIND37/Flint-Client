import { randomBytes } from "node:crypto";
import { json } from "./store-core.mjs";

const slugOk = (v) => typeof v === "string" && /^[a-z0-9][a-z0-9_-]{0,79}$/i.test(v);
const httpsOrPath = (v) => typeof v === "string" && (!v || v.startsWith("/assets/") || /^https:\/\//i.test(v));
export async function saveCreator(db, input) {
  if (!input || typeof input !== "object") return json({ error: "Invalid creator" }, 400);
  const handle = typeof input.handle === "string" ? input.handle.trim() : "";
  const displayName = typeof input.displayName === "string" ? input.displayName.trim().slice(0, 64) : "";
  const bio = typeof input.bio === "string" ? input.bio.trim().slice(0, 600) : "";
  const links = Array.isArray(input.links) ? input.links.slice(0, 8) : [];
  if (!/^[A-Za-z0-9][A-Za-z0-9_.-]{0,39}$/.test(handle) || !displayName) return json({ error: "Handle and display name are required" }, 400);
  if (!links.every((l) => l && typeof l.label === "string" && l.label.length <= 40 && typeof l.url === "string" && l.url.length <= 1000 && /^https:\/\//i.test(l.url))) return json({ error: "Creator links must be HTTPS URLs" }, 400);
  for (const url of [input.avatarUrl, input.bannerUrl]) if (!httpsOrPath(url || "")) return json({ error: "Creator images must use HTTPS or /assets/" }, 400);
  const now = new Date();
  const doc = {
    handle, displayName, bio,
    code: typeof input.code === "string" && /^[A-Za-z0-9]{3,16}$/.test(input.code) ? input.code.toUpperCase() : handle.toUpperCase().slice(0, 16),
    aliases: Array.isArray(input.aliases) ? input.aliases.filter((a) => typeof a === "string" && /^[A-Za-z0-9_]{3,20}$/.test(a)).slice(0, 20) : [],
    accent: typeof input.accent === "string" && /^#[0-9a-f]{6}$/i.test(input.accent) ? input.accent.toLowerCase() : null,
    links, avatarUrl: input.avatarUrl || null, bannerUrl: input.bannerUrl || null,
    active: input.active !== false, updatedAt: now,
  };
  const result = await db.collection("store_creators").findOneAndUpdate({ handle }, { $set: doc, $setOnInsert: { createdAt: now } }, { upsert: true, returnDocument: "after" });
  const saved = result?.value ?? result;
  return json({ creator: { handle: saved.handle, displayName: saved.displayName, code: saved.code, active: saved.active } }, 201);
}
export async function saveFeatured(db, input) {
  if (!input || typeof input !== "object") return json({ error: "Invalid featured content" }, 400);
  const featured = Array.isArray(input.featured) ? input.featured : [];
  const collections = Array.isArray(input.collections) ? input.collections : [];
  const banners = Array.isArray(input.banners) ? input.banners : [];
  if (featured.length > 300 || !featured.every(isUuid) || collections.length > 50 || banners.length > 12) return json({ error: "Featured IDs, collections, or banner count is invalid" }, 400);
  const cleanCollections = [];
  for (const c of collections) {
    if (!slugOk(c?.slug) || typeof c.title !== "string" || !c.title.trim() || c.title.length > 80 || !Array.isArray(c.cosmetic_ids) || c.cosmetic_ids.length > 300 || !c.cosmetic_ids.every(isUuid)) return json({ error: "Invalid collection" }, 400);
    cleanCollections.push({ slug: c.slug, title: c.title.trim(), description: typeof c.description === "string" ? c.description.slice(0, 300) : null, cosmetic_ids: [...new Set(c.cosmetic_ids)] });
  }
  const cleanBanners = [];
  for (const b of banners) {
    if (!slugOk(b?.id) || typeof b.title !== "string" || b.title.length > 120 || typeof b.alt !== "string" || b.alt.length > 200 || !/^https:\/\//i.test(b.image_url || "")) return json({ error: "Invalid banner" }, 400);
    const linkUrl = typeof b.link_url === "string" && /^https:\/\/tgglauncher\.netlify\.app\//i.test(b.link_url) ? b.link_url : null;
    cleanBanners.push({ id: b.id, title: b.title, alt: b.alt, image_url: b.image_url, width: bounded(b.width, 1, 16384), height: bounded(b.height, 1, 16384), collection: slugOk(b.collection) ? b.collection : null, link_cosmetic_id: isUuid(b.link_cosmetic_id) ? b.link_cosmetic_id : null, link_url: linkUrl });
  }
  const rotateMs = bounded(input.rotate_ms, 2000, 60000) || 6000;
  const doc = { _id: "home", active: true, featured: [...new Set(featured)], collections: cleanCollections, banners: cleanBanners, rotateMs, updatedAt: new Date() };
  await db.collection("store_featured").replaceOne({ _id: "home" }, doc, { upsert: true });
  return json({ ok: true, featured: doc.featured.length, banners: doc.banners.length, collections: doc.collections.length });
}
export async function saveReward(db, input) {
  if (!input || !isUuid(input.cosmeticId) || !new Set(["first_launch", "event", "discord_member", "discord_booster"]).has(input.requirement)) return json({ error: "Invalid reward" }, 400);
  const product = await db.collection("store_products").findOne({ cosmeticId: input.cosmeticId });
  if (!product) return json({ error: "Cosmetic does not exist" }, 404);
  const doc = { cosmeticId: input.cosmeticId, requirement: input.requirement, label: typeof input.label === "string" ? input.label.trim().slice(0, 120) : input.requirement, description: typeof input.description === "string" ? input.description.trim().slice(0, 300) : null, sort: bounded(input.sort, 0, 10000) || 0, active: input.active !== false, updatedAt: new Date() };
  await db.collection("store_rewards").updateOne({ cosmeticId: input.cosmeticId }, { $set: doc, $setOnInsert: { createdAt: new Date() } }, { upsert: true });
  return json({ reward: doc }, 201);
}
export async function newCreatorLinkCode(db, rawHandle) {
  if (typeof rawHandle !== "string" || !/^[A-Za-z0-9][A-Za-z0-9_.-]{0,39}$/.test(rawHandle)) return json({ error: "Invalid creator handle" }, 400);
  const creator = await db.collection("store_creators").findOne({ handle: new RegExp(`^${rawHandle.replace(/[.*+?^${}()|[\]\\]/g, "\\$&")}$`, "i"), active: true });
  if (!creator) return json({ error: "Creator not found" }, 404);
  for (let attempt = 0; attempt < 3; attempt++) {
    const alphabet = "ABCDEFGHJKLMNPQRSTUVWXYZ23456789";
    let code = "";
    for (let i = 0; i < 8; i++) code += alphabet[randomBytes(1)[0] % alphabet.length];
    try {
      await db.collection("store_creator_link_codes").insertOne({ code, handle: creator.handle, usedAt: null, createdAt: new Date(), expiresAt: new Date(Date.now() + 24 * 60 * 60_000) });
      return json({ code: `${code.slice(0, 4)}-${code.slice(4)}`, expiresAt: new Date(Date.now() + 24 * 60 * 60_000).toISOString() }, 201);
    } catch (error) { if (error.code !== 11000) throw error; }
  }
  return json({ error: "Could not create link code" }, 503);
}
function bounded(v, min, max) { const n = Number(v); return Number.isSafeInteger(n) && n >= min && n <= max ? n : null; }
function isUuid(v) { return typeof v === "string" && /^[a-f0-9]{8}-[a-f0-9]{4}-4[a-f0-9]{3}-[89ab][a-f0-9]{3}-[a-f0-9]{12}$/i.test(v); }
