import { storeDb } from "./store-db.mjs";
import { adminAuthorized, json } from "./store-core.mjs";

export default async function storeSchema(request) {
  const token = process.env.STORE_ADMIN_TOKEN;
  if (request.method !== "POST" || !token || token.length < 32 || !adminAuthorized(request, token)) {
    return json({ error: "Unauthorized" }, 401, { "WWW-Authenticate": "Bearer" });
  }
  try {
    const db = await storeDb();
    const products = db.collection("store_products");
    await Promise.all([
      products.createIndex({ slug: 1 }, { unique: true, name: "store_product_slug_unique" }),
      products.createIndex({ cosmeticId: 1 }, { unique: true, sparse: true, name: "store_product_cosmetic_id_unique" }),
      products.createIndex({ active: 1, createdAt: -1 }, { name: "store_catalog_active" }),
      products.createIndex({ creatorHandle: 1, active: 1 }, { name: "store_creator_items" }),
      db.collection("store_creators").createIndex({ handle: 1 }, { unique: true, name: "store_creator_handle_unique" }),
      db.collection("store_creators").createIndex({ code: 1 }, { unique: true, name: "store_creator_code_unique" }),
      db.collection("store_rewards").createIndex({ cosmeticId: 1 }, { unique: true, name: "store_reward_cosmetic_unique" }),
      db.collection("store_discord_links").createIndex({ uuid: 1 }, { unique: true, name: "store_discord_account_unique" }),
      db.collection("store_discord_links").createIndex({ discordId: 1 }, { unique: true, name: "store_discord_user_unique" }),
      db.collection("store_discord_attempts").createIndex({ attemptId: 1 }, { unique: true, name: "store_discord_attempt_unique" }),
      db.collection("store_discord_attempts").createIndex({ stateHash: 1 }, { unique: true, name: "store_discord_state_unique" }),
      db.collection("store_discord_attempts").createIndex({ expiresAt: 1 }, { expireAfterSeconds: 0, name: "store_discord_attempt_ttl" }),
      db.collection("store_orders").createIndex({ minecraftUuid: 1, createdAt: -1 }, { name: "store_account_orders" }),
      db.collection("store_orders").createIndex({ reference: 1 }, { unique: true, name: "store_order_reference_unique" }),
      db.collection("store_orders").createIndex({ status: 1, createdAt: 1 }, { name: "store_order_review_queue" }),
      db.collection("store_orders").createIndex({ deviceHash: 1, createdAt: -1 }, { name: "store_order_device" }),
      db.collection("store_orders").createIndex({ expiresAt: 1 }, { expireAfterSeconds: 60 * 60 * 24 * 90, name: "store_order_ttl" }),
      db.collection("store_auth_challenges").createIndex({ expiresAt: 1 }, { expireAfterSeconds: 0, name: "auth_challenge_ttl" }),
      db.collection("store_sessions").createIndex({ expiresAt: 1 }, { expireAfterSeconds: 0, name: "store_session_ttl" }),
      db.collection("store_sessions").createIndex({ tokenHash: 1 }, { unique: true, name: "store_session_token_unique" }),
      db.collection("store_web_sessions").createIndex({ sessionHash: 1 }, { unique: true, name: "web_session_unique" }),
      db.collection("store_web_sessions").createIndex({ expiresAt: 1 }, { expireAfterSeconds: 0, name: "web_session_ttl" }),
      db.collection("store_oauth_states").createIndex({ stateHash: 1 }, { unique: true, name: "oauth_state_unique" }),
      db.collection("store_oauth_states").createIndex({ expiresAt: 1 }, { expireAfterSeconds: 0, name: "oauth_state_ttl" }),
      db.collection("store_microsoft_links").createIndex({ subject: 1 }, { unique: true, name: "microsoft_subject_unique" }),
      db.collection("store_microsoft_links").createIndex({ uuid: 1 }, { unique: true, name: "microsoft_minecraft_unique" }),
      db.collection("store_link_codes").createIndex({ userCode: 1 }, { unique: true, name: "launcher_link_code_unique" }),
      db.collection("store_link_codes").createIndex({ expiresAt: 1 }, { expireAfterSeconds: 0, name: "launcher_link_ttl" }),
      db.collection("store_link_sessions").createIndex({ tokenHash: 1 }, { unique: true, name: "launcher_link_session_unique" }),
      db.collection("store_link_sessions").createIndex({ expiresAt: 1 }, { expireAfterSeconds: 0, name: "launcher_link_session_ttl" }),
      db.collection("store_accounts").createIndex({ name: 1 }, { name: "store_account_name" }),
      db.collection("store_entitlements").createIndex({ uuid: 1, cosmeticId: 1 }, { unique: true, name: "store_entitlement_unique" }),
      db.collection("store_coin_purchases").createIndex({ uuid: 1, idempotencyKey: 1 }, { unique: true, name: "coin_purchase_idempotency" }),
      db.collection("store_creator_link_codes").createIndex({ code: 1 }, { unique: true, name: "creator_link_code_unique" }),
      db.collection("store_creator_link_codes").createIndex({ expiresAt: 1 }, { expireAfterSeconds: 0, name: "creator_link_code_ttl" }),
      db.collection("store_wallet_ledger").createIndex({ uuid: 1, createdAt: -1 }, { name: "wallet_ledger_account" }),
      db.collection("store_payment_proofs.files").createIndex({ uploadDate: 1 }, { name: "store_proof_cleanup" }),
    ]);
    return json({ ok: true, collections: ["store_products", "store_orders", "store_payment_proofs.files", "store_payment_proofs.chunks"] });
  } catch (error) {
    console.error("Store database setup failed", error.message);
    return json({ error: "Database setup failed" }, 503);
  }
}
