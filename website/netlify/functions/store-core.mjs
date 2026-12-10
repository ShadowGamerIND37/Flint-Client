import { createHash, randomUUID, timingSafeEqual } from "node:crypto";

export const json = (body, status = 200, extra = {}) => new Response(JSON.stringify(body), {
  status,
  headers: { "Content-Type": "application/json; charset=utf-8", "Cache-Control": "no-store", ...extra },
});

export async function bodyJson(request, maxBytes = 256 * 1024) {
  const length = Number(request.headers.get("content-length") || 0);
  if (length > maxBytes) throw new Error("REQUEST_TOO_LARGE");
  const raw = await request.text();
  if (Buffer.byteLength(raw, "utf8") > maxBytes) throw new Error("REQUEST_TOO_LARGE");
  try { return JSON.parse(raw); } catch { throw new Error("BAD_JSON"); }
}

export function localDeviceId(value) {
  return typeof value === "string" && /^[a-f0-9]{8}-[a-f0-9]{4}-4[a-f0-9]{3}-[89ab][a-f0-9]{3}-[a-f0-9]{12}$/i.test(value);
}

export function deviceHash(value) {
  return createHash("sha256").update(value).digest("hex");
}

export function validProduct(input) {
  if (!input || typeof input !== "object") return null;
  const slug = typeof input.slug === "string" ? input.slug.trim().toLowerCase() : "";
  const name = typeof input.name === "string" ? input.name.trim() : "";
  const kind = typeof input.kind === "string" ? input.kind.trim().toLowerCase() : "";
  const description = typeof input.description === "string" ? input.description.trim().slice(0, 600) : "";
  const priceInr = input.priceInr;
  const priceCoins = input.priceCoins === "" || input.priceCoins == null ? null : Number(input.priceCoins);
  const creatorHandle = typeof input.creatorHandle === "string" ? input.creatorHandle.trim() : "";
  const collection = typeof input.collection === "string" ? input.collection.trim().slice(0, 80) : "";
  const imageUrl = typeof input.imageUrl === "string" ? input.imageUrl.trim() : "";
  const cosmeticId = typeof input.cosmeticId === "string" && /^[a-f0-9]{8}-[a-f0-9]{4}-4[a-f0-9]{3}-[89ab][a-f0-9]{3}-[a-f0-9]{12}$/i.test(input.cosmeticId) ? input.cosmeticId.toLowerCase() : randomUUID();
  let asset = null;
  if (input.asset && typeof input.asset === "object") {
    const { id, version, url, sha256 } = input.asset;
    if (typeof id !== "string" || !/^[a-f0-9]{8}-[a-f0-9]{4}-4[a-f0-9]{3}-[89ab][a-f0-9]{3}-[a-f0-9]{12}$/i.test(id)
      || !Number.isSafeInteger(version) || version < 0 || typeof url !== "string" || !/^https:\/\//i.test(url) || url.length > 1000
      || typeof sha256 !== "string" || !/^[a-f0-9]{64}$/.test(sha256)) return null;
    asset = { id: id.toLowerCase(), version, url, sha256 };
  }
  if (!/^[a-z0-9][a-z0-9-]{0,79}$/.test(slug) || !name || name.length > 100) return null;
  if (!/^(cape|wings|headwear|aura|pet|shield|gloves|emote|other)$/.test(kind)) return null;
  if (!Number.isSafeInteger(priceInr) || priceInr < 1 || priceInr > 100_000) return null;
  if (priceCoins !== null && (!Number.isSafeInteger(priceCoins) || priceCoins < 0 || priceCoins > 1_000_000_000)) return null;
  if (creatorHandle && !/^[A-Za-z0-9][A-Za-z0-9_.-]{0,39}$/.test(creatorHandle)) return null;
  if (collection && !/^[a-zA-Z0-9_-]{1,80}$/.test(collection)) return null;
  if (imageUrl && (imageUrl.length > 1000 || !/^https:\/\//i.test(imageUrl) && !imageUrl.startsWith("/assets/"))) return null;
  return { cosmeticId, slug, name, kind, description, priceInr, priceCoins, creatorHandle, collection, imageUrl, asset, active: input.active !== false };
}

export function upiUri({ vpa, payeeName, amountInr, reference }) {
  if (!vpa || !/^[A-Za-z0-9._-]{2,128}@[A-Za-z0-9.-]{2,64}$/.test(vpa)) throw new Error("PAYMENT_NOT_CONFIGURED");
  if (!payeeName || payeeName.length > 80) throw new Error("PAYMENT_NOT_CONFIGURED");
  const q = new URLSearchParams({ pa: vpa, pn: payeeName, am: amountInr.toFixed(2), cu: "INR", tn: reference });
  return `upi://pay?${q.toString()}`;
}

export function adminAuthorized(request, expected) {
  const provided = request.headers.get("authorization")?.replace(/^Bearer\s+/i, "") ?? "";
  if (!expected || !provided || provided.length !== expected.length) return false;
  return timingSafeEqual(Buffer.from(provided), Buffer.from(expected));
}
