import { ObjectId } from "mongodb";
import { newCreatorLinkCode, saveCreator, saveFeatured, saveReward } from "./store-admin-extra.mjs";
import { storeDb, proofBucket } from "./store-db.mjs";
import { adminAuthorized, bodyJson, json, validProduct } from "./store-core.mjs";

const MAX_ADMIN_BODY = 128 * 1024;
function requireAdmin(request) {
  const token = process.env.STORE_ADMIN_TOKEN;
  return typeof token === "string" && token.length >= 32 && adminAuthorized(request, token);
}

export default async function storeAdmin(request) {
  if (!requireAdmin(request)) return json({ error: "Unauthorized" }, 401, { "WWW-Authenticate": "Bearer" });
  try {
    const url = new URL(request.url);
    const db = await storeDb();
    if (request.method === "GET" && url.searchParams.get("action") === "orders") {
      const status = url.searchParams.get("status") || "under_review";
      if (!new Set(["under_review", "awaiting_payment", "approved", "rejected"]).has(status)) return json({ error: "Invalid status" }, 400);
      const orders = await db.collection("store_orders").find({ status }).sort({ createdAt: 1 }).limit(100).toArray();
      return json({ orders: orders.map((o) => ({
        id: String(o._id), reference: o.reference, amountInr: o.amountInr, accountType: o.accountType, gift: Boolean(o.gift),
        minecraftUuid: o.minecraftUuid || null, recipientName: o.recipientName || null, recipientUuid: o.giftTo || null,
        item: o.productSnapshot, status: o.status, createdAt: o.createdAt?.toISOString?.() ?? null,
        proofUploadedAt: o.proofUploadedAt?.toISOString?.() ?? null, proofFileId: o.proofFileId ? String(o.proofFileId) : null,
        paymentExpiresAt: o.expiresAt?.toISOString?.() ?? null,
      })) });
    }
    if (request.method === "GET" && url.searchParams.get("action") === "proof") {
      const fileId = url.searchParams.get("fileId");
      if (!fileId || !ObjectId.isValid(fileId)) return json({ error: "Invalid proof" }, 400);
      const bucket = proofBucket(db);
      const files = await bucket.find({ _id: new ObjectId(fileId) }).limit(1).toArray();
      const file = files[0];
      if (!file || file.metadata?.purpose !== "manual-upi-payment-review") return json({ error: "Proof not found" }, 404);
      const chunks = [];
      let totalBytes = 0;
      for await (const part of bucket.openDownloadStream(file._id)) {
        totalBytes += part.length;
        if (totalBytes > 2 * 1024 * 1024) return json({ error: "Proof too large" }, 413);
        chunks.push(part);
      }
      const contentType = file.metadata?.contentType;
      const type = new Set(["image/jpeg", "image/png", "image/webp"]).has(contentType) ? contentType : "application/octet-stream";
      return new Response(Buffer.concat(chunks), { status: 200, headers: {
        "Content-Type": type, "Content-Length": String(file.length), "Cache-Control": "no-store",
        "X-Content-Type-Options": "nosniff", "Content-Security-Policy": "default-src 'none'; sandbox",
      } });
    }
    if (request.method === "POST") {
      const input = await bodyJson(request, MAX_ADMIN_BODY);
      if (input.action === "review") return reviewOrder(db, input);
      if (input.action === "saveProduct") return saveProduct(db, input.product);
      if (input.action === "saveCreator") return saveCreator(db, input.creator);
      if (input.action === "saveFeatured") return saveFeatured(db, input.featured);
      if (input.action === "saveReward") return saveReward(db, input.reward);
      if (input.action === "newCreatorLinkCode") return newCreatorLinkCode(db, input.handle);
    }
    return json({ error: "Not found" }, 404);
  } catch (error) {
    if (error.message === "REQUEST_TOO_LARGE") return json({ error: "Request too large" }, 413);
    if (error.message === "BAD_JSON") return json({ error: "Invalid request" }, 400);
    console.error("Store admin request failed", error.message);
    return json({ error: "Store admin temporarily unavailable" }, 503);
  }
}

export async function reviewOrder(db, input) {
  if (typeof input.orderId !== "string" || !/^[a-f0-9]{24}$/i.test(input.orderId) || !["approve", "reject"].includes(input.decision)) {
    return json({ error: "Invalid review" }, 400);
  }
  const note = typeof input.note === "string" ? input.note.trim().slice(0, 400) : "";
  if (input.decision === "approve" && note.length < 4) return json({ error: "Enter the bank transaction reference you matched before approving" }, 400);
  const now = new Date();
  const status = input.decision === "approve" ? "approved" : "rejected";
  const mongoSession = db.client.startSession();
  let order = null;
  try {
    await mongoSession.withTransaction(async () => {
      const changed = await db.collection("store_orders").findOneAndUpdate(
        { _id: new ObjectId(input.orderId), status: "under_review", proofFileId: { $ne: null } },
        { $set: { status, review: { note, reviewedAt: now }, ...(status === "approved" ? { approvedAt: now } : {}) } },
        { returnDocument: "after", session: mongoSession },
      );
      order = changed?.value ?? changed;
      if (!order) throw new Error("ORDER_NOT_AWAITING_REVIEW");
      if (status === "approved" && order.accountType === "online" && order.minecraftUuid) {
        const recipientUuid = order.giftTo || order.minecraftUuid;
        const entitlementFilter = { uuid: recipientUuid, cosmeticId: order.productSnapshot.cosmeticId, active: true };
        const existingEntitlement = await db.collection("store_entitlements").findOne(entitlementFilter, { session: mongoSession });
        if (existingEntitlement) throw new Error("ORDER_RECIPIENT_ALREADY_OWNS");
        await db.collection("store_entitlements").insertOne({
          uuid: recipientUuid, cosmeticId: order.productSnapshot.cosmeticId,
          source: order.giftTo ? "admin_gift" : "purchase", orderId: order._id, grantedAt: now, active: true,
          ...(order.giftTo ? { gift: true, giftFrom: order.minecraftUuid, giftMessage: order.giftMessage || "" } : {}),
        }, { session: mongoSession });
        await db.collection("store_accounts").updateOne({ _id: recipientUuid }, { $inc: { version: 1 } }, { session: mongoSession });
        await db.collection("store_orders").updateOne({ _id: order._id }, { $set: { fulfillmentStatus: "delivered" } }, { session: mongoSession });
      }
    });
  } catch (error) {
    if (error.message === "ORDER_NOT_AWAITING_REVIEW") return json({ error: "Order is not awaiting review" }, 409);
    if (error.message === "ORDER_RECIPIENT_ALREADY_OWNS" || error.code === 11000) return json({ error: "The recipient already owns this item; reject the order and handle any refund manually" }, 409);
    throw error;
  } finally { await mongoSession.endSession(); }
  // For online orders, a human approval and the account entitlement commit together. Offline ownership stays browser-local.
  return json({ orderId: String(order._id), status: order.status, fulfillmentStatus: order.accountType === "online" && status === "approved" ? "delivered" : "local-only", reviewedAt: now.toISOString() });
}

async function saveProduct(db, input) {
  const current = typeof input?.slug === "string" ? await db.collection("store_products").findOne({ slug: input.slug.trim().toLowerCase() }) : null;
  const product = validProduct({ ...input, cosmeticId: input?.cosmeticId || current?.cosmeticId });
  if (!product) return json({ error: "Invalid product; check slug, kind, price, and asset fields" }, 400);
  if (product.creatorHandle) {
    const creator = await db.collection("store_creators").findOne({ handle: new RegExp(`^${product.creatorHandle.replace(/[.*+?^${}()|[\\]\\\\]/g, "\\\\$&")}$`, "i"), active: true });
    if (!creator) return json({ error: "Creator handle must belong to an active creator" }, 400);
    product.creatorHandle = creator.handle;
  }
  const now = new Date();
  const result = await db.collection("store_products").findOneAndUpdate(
    { slug: product.slug },
    { $set: { ...product, updatedAt: now }, $setOnInsert: { createdAt: now } },
    { upsert: true, returnDocument: "after" },
  );
  const saved = result?.value ?? result;
  return json({ product: { id: String(saved._id), cosmeticId: saved.cosmeticId, slug: saved.slug, name: saved.name, kind: saved.kind, priceInr: saved.priceInr, priceCoins: saved.priceCoins, active: saved.active } }, 201);
}
