import { MongoClient, GridFSBucket } from "mongodb";

const CACHE = Symbol.for("tggclient.mongo.connection");

/** Reuse warm serverless connections; the URI is read only from Netlify's server-side environment. */
export async function storeDb() {
  const uri = process.env.MONGODB_URI;
  if (!uri) throw new Error("STORE_NOT_CONFIGURED");
  const state = globalThis[CACHE] ??= {};
  if (!state.promise) {
    const client = new MongoClient(uri, {
      appName: "TGGClient-Store",
      maxPoolSize: 5,
      serverSelectionTimeoutMS: 7000,
      connectTimeoutMS: 7000,
    });
    state.promise = client.connect().then((connected) => ({ client: connected, db: connected.db(process.env.MONGODB_DB || "tggclient") }));
    state.promise.catch(() => { state.promise = null; });
  }
  return (await state.promise).db;
}

export function proofBucket(db) {
  return new GridFSBucket(db, { bucketName: "store_payment_proofs", chunkSizeBytes: 256 * 1024 });
}
