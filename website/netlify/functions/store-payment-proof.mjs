import { ObjectId } from "mongodb";
import { Readable } from "node:stream";
import { storeDb, proofBucket } from "./store-db.mjs";
import { bodyJson, deviceHash, json, localDeviceId } from "./store-core.mjs";

const TYPES = new Map([["image/jpeg", "jpg"], ["image/png", "png"], ["image/webp", "webp"]]);
const MAX_FILE_BYTES = 2 * 1024 * 1024;

export default async function storePaymentProof(request) {
  if (request.method !== "POST") return json({ error: "Method not allowed" }, 405, { Allow: "POST" });
  try {
    const input = await bodyJson(request, 3 * 1024 * 1024);
    if (typeof input.orderId !== "string" || !/^[a-f0-9]{24}$/i.test(input.orderId) || !localDeviceId(input.deviceId)) {
      return json({ error: "Invalid order or device" }, 400);
    }
    const extension = TYPES.get(input.contentType);
    if (!extension || typeof input.base64 !== "string" || input.base64.length > Math.ceil(MAX_FILE_BYTES * 4 / 3) + 8) {
      return json({ error: "Upload a JPG, PNG, or WebP screenshot under 2 MB" }, 400);
    }
    const bytes = Buffer.from(input.base64, "base64");
    const canonical = input.base64.replace(/=+$/, "") + "=".repeat((4 - input.base64.replace(/=+$/, "").length % 4) % 4);
    const magicOk = input.contentType === "image/png"
      ? bytes.subarray(0, 8).equals(Buffer.from([0x89, 0x50, 0x4e, 0x47, 0x0d, 0x0a, 0x1a, 0x0a]))
      : input.contentType === "image/jpeg" ? bytes[0] === 0xff && bytes[1] === 0xd8 && bytes[2] === 0xff
        : bytes.subarray(0, 4).toString("ascii") === "RIFF" && bytes.subarray(8, 12).toString("ascii") === "WEBP";
    if (!bytes.length || bytes.length > MAX_FILE_BYTES || bytes.toString("base64") !== canonical || !magicOk) {
      return json({ error: "Invalid image upload" }, 400);
    }
    const db = await storeDb();
    const orders = db.collection("store_orders");
    const order = await orders.findOne({ _id: new ObjectId(input.orderId), deviceHash: deviceHash(input.deviceId) });
    if (!order || order.status !== "awaiting_payment" || order.expiresAt < new Date()) return json({ error: "This order is no longer accepting proof" }, 409);

    const bucket = proofBucket(db);
    const upload = bucket.openUploadStream(`proof-${order.reference}.${extension}`, {
      metadata: { orderId: order._id, purpose: "manual-upi-payment-review", contentType: input.contentType },
    });
    await new Promise((resolve, reject) => {
      upload.once("error", reject);
      upload.once("finish", resolve);
      Readable.from(bytes).pipe(upload);
    });
    const changed = await orders.updateOne(
      { _id: order._id, deviceHash: order.deviceHash, status: "awaiting_payment", proofFileId: null },
      { $set: { proofFileId: upload.id, status: "under_review", proofUploadedAt: new Date() } },
    );
    if (changed.modifiedCount !== 1) {
      await bucket.delete(upload.id).catch(() => {});
      return json({ error: "Proof was already submitted for this order" }, 409);
    }
    return json({ status: "under_review", message: "Proof received. The order stays pending until a person confirms the payment in the bank account." }, 202);
  } catch (error) {
    if (error.message === "REQUEST_TOO_LARGE") return json({ error: "Upload too large" }, 413);
    if (error.message === "BAD_JSON") return json({ error: "Invalid upload" }, 400);
    console.error("Store payment proof upload failed", error.message);
    return json({ error: "Proof upload failed" }, 503);
  }
}
