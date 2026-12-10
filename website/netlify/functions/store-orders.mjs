import { ObjectId } from "mongodb";
import QRCode from "qrcode";
import { randomBytes } from "node:crypto";
import { storeDb } from "./store-db.mjs";
import { linkedMinecraftAccount } from "./store-auth.mjs";
import { bodyJson, deviceHash, json, localDeviceId, upiUri } from "./store-core.mjs";

const orderIdOk = (s) => typeof s === "string" && /^[a-f0-9]{24}$/i.test(s);

export default async function storeOrders(request) {
  try {
    if (request.method === "POST") return await createOrder(request);
    if (request.method === "GET") return await orderStatus(request);
    return json({ error: "Method not allowed" }, 405, { Allow: "GET, POST" });
  } catch (error) {
    if (error.message === "REQUEST_TOO_LARGE") return json({ error: "Request too large" }, 413);
    if (error.message === "BAD_JSON") return json({ error: "Invalid request" }, 400);
    if (error.message === "STORE_NOT_CONFIGURED" || error.message === "PAYMENT_NOT_CONFIGURED") return json({ error: "Store checkout is not configured yet" }, 503);
    console.error("Store order request failed", error.message);
    return json({ error: "Store temporarily unavailable" }, 503);
  }
}

async function createOrder(request) {
  const input = await bodyJson(request);
  if (!localDeviceId(input.deviceId) || !ObjectId.isValid(input.productId)) {
    return json({ error: "Choose a valid device-local store item" }, 400);
  }
  if (!["offline", "online"].includes(input.accountType)) return json({ error: "Choose either this-device offline ownership or a linked Minecraft account" }, 400);
  const db = await storeDb();
  const linkedAccount = input.accountType === "online" ? await linkedMinecraftAccount(db, request) : null;
  if (input.accountType === "online" && !linkedAccount) return json({ error: "Sign in with Microsoft and link your launcher before buying for an online account" }, 401);
  const giftTo = typeof input.giftTo === "string" && input.giftTo.trim() ? input.giftTo.trim().toLowerCase() : null;
  if (giftTo && (input.accountType !== "online" || !/^[a-f0-9]{8}-[a-f0-9]{4}-4[a-f0-9]{3}-[89ab][a-f0-9]{3}-[a-f0-9]{12}$/i.test(giftTo) || giftTo === linkedAccount?.uuid)) return json({ error: "Gifting requires a different, valid online Minecraft account" }, 400);
  const giftRecipient = giftTo ? await db.collection("store_accounts").findOne({ _id: giftTo }, { projection: { uuid: 1, name: 1 } }) : null;
  if (giftTo && !giftRecipient) return json({ error: "The recipient must sign in to the launcher at least once before you can gift them" }, 404);
  const giftMessage = typeof input.giftMessage === "string" ? input.giftMessage.replace(/[\u0000-\u001f\u007f]/g, "").slice(0, 300) : "";
  const product = await db.collection("store_products").findOne({ _id: new ObjectId(input.productId), active: true });
  if (!product) return json({ error: "That item is no longer for sale" }, 404);
  if (!product.cosmeticId || !/^[a-f0-9-]{36}$/i.test(product.cosmeticId)) return json({ error: "This item is not ready for account delivery" }, 409);
  if (input.accountType === "online" && (!product.asset?.url || !/^[a-f0-9]{64}$/.test(product.asset.sha256 || ""))) return json({ error: "This item is missing launcher asset metadata and cannot be sold to an online account yet" }, 409);
  if (input.accountType === "online") {
    const recipientUuid = giftRecipient?.uuid || linkedAccount.uuid;
    const alreadyOwned = await db.collection("store_entitlements").findOne({ uuid: recipientUuid, cosmeticId: product.cosmeticId, active: true });
    if (alreadyOwned) return json({ error: "That Minecraft account already owns this item" }, 409);
  }
  if (!Number.isSafeInteger(product.priceInr) || product.priceInr < 1) return json({ error: "Item price is unavailable" }, 409);

  const reference = `TGG-${randomBytes(8).toString("hex").toUpperCase()}`;
  const now = new Date();
  const order = {
    reference,
    deviceHash: deviceHash(input.deviceId),
    accountType: input.accountType,
    ...(linkedAccount ? { minecraftUuid: linkedAccount.uuid } : {}),
    ...(giftRecipient ? { giftTo: giftRecipient.uuid, recipientName: giftRecipient.name, giftMessage } : {}),
    gift: Boolean(giftRecipient),
    productId: product._id,
    productSnapshot: { cosmeticId: product.cosmeticId, slug: product.slug, name: product.name, kind: product.kind },
    amountInr: product.priceInr,
    currency: "INR",
    status: "awaiting_payment",
    proofFileId: null,
    review: null,
    createdAt: now,
    expiresAt: new Date(now.getTime() + 30 * 60_000),
  };
  const paymentUri = upiUri({
    vpa: process.env.UPI_VPA,
    payeeName: process.env.UPI_PAYEE_NAME,
    amountInr: product.priceInr,
    reference,
  });
  const qrCode = await QRCode.toDataURL(paymentUri, { errorCorrectionLevel: "M", margin: 2, width: 300 });
  const result = await db.collection("store_orders").insertOne(order);
  return json({
    orderId: String(result.insertedId), reference, status: order.status, amountInr: order.amountInr,
    currency: order.currency, expiresAt: order.expiresAt.toISOString(), paymentUri, qrCode,
    item: order.productSnapshot, gift: order.gift, recipientName: order.recipientName || null,
    note: "Payment remains pending until a person verifies the matching bank transaction. A screenshot alone does not confirm payment.",
  }, 201);
}

async function orderStatus(request) {
  const url = new URL(request.url);
  const orderId = url.searchParams.get("orderId");
  const deviceId = url.searchParams.get("deviceId");
  if (!orderIdOk(orderId) || !localDeviceId(deviceId)) return json({ error: "Invalid order" }, 400);
  const db = await storeDb();
  const order = await db.collection("store_orders").findOne({ _id: new ObjectId(orderId), deviceHash: deviceHash(deviceId) });
  if (!order) return json({ error: "Order not found" }, 404);
  if (order.status === "awaiting_payment" && order.expiresAt <= new Date()) {
    await db.collection("store_orders").updateOne(
      { _id: order._id, status: "awaiting_payment", expiresAt: { $lte: new Date() } },
      { $set: { status: "expired" } },
    );
    order.status = "expired";
  }
  return json({
    orderId: String(order._id), reference: order.reference, status: order.status,
    amountInr: order.amountInr, currency: order.currency, item: order.productSnapshot,
    gift: Boolean(order.gift), recipientName: order.recipientName || null,
    approvedAt: order.approvedAt?.toISOString?.() ?? null,
    message: order.status === "expired" ? "This order's payment window expired. Start a new order before paying."
      : order.status === "approved"
        ? order.accountType === "online" ? order.gift ? `Payment was manually confirmed and the gift was granted to ${order.recipientName || "the recipient"}'s Minecraft account.` : "Payment was manually confirmed and the item was granted to the linked Minecraft account." : "Payment was manually confirmed. This purchase is saved locally in this browser/device only."
      : order.status === "under_review"
        ? "Payment proof received. Your order is waiting for a manual bank-transaction check."
        : order.status === "rejected" ? "This order was not approved. Contact TGGClient support before paying again."
          : "Complete the UPI payment and upload your proof for manual review.",
  });
}
