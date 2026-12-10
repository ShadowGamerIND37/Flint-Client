import { storeDb, proofBucket } from "./store-db.mjs";

export const config = { schedule: "@daily" };

/** Remove old GridFS files through GridFSBucket so their chunks are deleted too. */
export default async function storeCleanup() {
  const db = await storeDb();
  const cutoff = new Date(Date.now() - 90 * 24 * 60 * 60 * 1000);
  const bucket = proofBucket(db);
  const oldFiles = await bucket.find({ uploadDate: { $lt: cutoff } }).limit(500).toArray();
  let removed = 0;
  for (const file of oldFiles) {
    try {
      await bucket.delete(file._id);
      removed += 1;
    } catch (error) {
      if (error.code !== "ENOENT") throw error;
    }
  }
  return { removed };
}
