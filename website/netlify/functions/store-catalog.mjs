import { storeDb } from "./store-db.mjs";
import { json } from "./store-core.mjs";

export default async function storeCatalog(request) {
  if (request.method !== "GET" && request.method !== "HEAD") return json({ error: "Method not allowed" }, 405, { Allow: "GET, HEAD" });
  try {
    const db = await storeDb();
    const rows = await db.collection("store_products").find({ active: true }).sort({ createdAt: -1 }).limit(250).toArray();
    const items = rows.map(({ _id, cosmeticId, slug, name, kind, description, priceInr, imageUrl, asset, creatorHandle, priceCoins }) => ({
      id: String(_id), cosmeticId, slug, name, kind, description, priceInr, priceCoins: priceCoins ?? null, imageUrl: imageUrl || null, asset: asset || null, creatorHandle: creatorHandle || null,
    }));
    return json({ items });
  } catch (error) {
    const code = error.message === "STORE_NOT_CONFIGURED" ? 503 : 503;
    return json({ error: code === 503 ? "Store temporarily unavailable" : "Store error" }, code);
  }
}
