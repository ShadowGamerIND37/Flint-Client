import test from "node:test";
import assert from "node:assert/strict";
import { handleStoreApiV1, normalizePath } from "./store-api-v1.mjs";
import { routePath } from "./store-auth.mjs";
import { publicCreator } from "./store-api-extra.mjs";

test("launcher API wildcard rewrite keeps the versioned route shape", () => {
  assert.equal(normalizePath("/.netlify/functions/store-api-v1/auth/challenge/"), "/api/v1/auth/challenge/");
  assert.equal(normalizePath("/.netlify/functions/store-api-v1/me/inventory/"), "/api/v1/me/inventory/");
  assert.equal(normalizePath("/api/v1/catalog/cosmetics/"), "/api/v1/catalog/cosmetics/");
});

test("creator images under /assets resolve to absolute public URLs for launcher downloads", () => {
  const creator = publicCreator({ handle: "builder", displayName: "Builder", avatarUrl: "/assets/avatar.png", bannerUrl: "https://cdn.example/banner.png" });
  assert.equal(creator.avatar_url, "https://tgglauncher.netlify.app/assets/avatar.png");
  assert.equal(creator.banner_url, "https://cdn.example/banner.png");
});

test("OAuth and launcher-link Netlify rewrites reach their intended routes", () => {
  assert.equal(routePath("/.netlify/functions/store-auth/microsoft/start"), "/api/auth/microsoft/start");
  assert.equal(routePath("/.netlify/functions/store-auth/microsoft/callback"), "/api/auth/microsoft/callback");
  assert.equal(routePath("/.netlify/functions/store-auth/store/link/start"), "/api/store/link/start");
  assert.equal(routePath("/.netlify/functions/store-auth/store/link/poll"), "/api/store/link/poll");
});

test("launcher challenge sign-in verifies Mojang identity and consumes the challenge once", async () => {
  const documents = new Map();
  const accounts = new Map();
  const sessions = [];
  const db = {
    collection(name) {
      if (name === "store_auth_challenges") return {
        async insertOne(document) { documents.set(document._id, document); },
        async findOneAndDelete({ _id, expiresAt }) {
          const found = documents.get(_id);
          if (!found || found.expiresAt <= expiresAt.$gt) return null;
          documents.delete(_id);
          return found;
        },
      };
      if (name === "store_accounts") return {
        async updateOne(filter, update) { accounts.set(filter._id, { ...update.$setOnInsert, ...update.$set }); },
      };
      if (name === "store_sessions") return { async insertOne(document) { sessions.push(document); } };
      throw new Error(`Unexpected collection ${name}`);
    },
  };
  const originalFetch = globalThis.fetch;
  globalThis.fetch = async (url) => {
    assert.match(String(url), /^https:\/\/sessionserver\.mojang\.com\/session\/minecraft\/hasJoined/);
    return Response.json({ id: "1234567890abcdef1234567890abcdef", name: "Steve" });
  };
  try {
    const challengeReply = await handleStoreApiV1(new Request("https://store.test/api/v1/auth/challenge/", { method: "POST", body: "{}" }), db);
    assert.equal(challengeReply.status, 200);
    const challenge = await challengeReply.json();
    assert.match(challenge.challengeId, /^[0-9a-f-]{36}$/i);
    assert.match(challenge.serverId, /^[0-9a-f]{40}$/);

    const verifyRequest = () => new Request("https://store.test/api/v1/auth/verify/", {
      method: "POST", headers: { "Content-Type": "application/json" },
      body: JSON.stringify({ challengeId: challenge.challengeId, username: "Steve" }),
    });
    const verified = await handleStoreApiV1(verifyRequest(), db);
    assert.equal(verified.status, 200);
    const body = await verified.json();
    assert.equal(body.player.uuid, "12345678-90ab-cdef-1234-567890abcdef");
    assert.equal(body.player.name, "Steve");
    assert.match(body.token, /^[A-Za-z0-9_-]{43}$/);
    assert.equal(accounts.get(body.player.uuid).name, "Steve");
    assert.equal(sessions.length, 1);

    const replay = await handleStoreApiV1(verifyRequest(), db);
    assert.equal(replay.status, 400);
    assert.equal((await replay.json()).error, "challenge_invalid");
    assert.equal(sessions.length, 1);
  } finally {
    globalThis.fetch = originalFetch;
  }
});

test("inventory uses the launcher v1 field names and a version-bound ETag", async () => {
  const uuid = "12345678-90ab-cdef-1234-567890abcdef";
  const token = "t".repeat(43);
  const cosmeticId = "aaaaaaaa-aaaa-4aaa-8aaa-aaaaaaaaaaaa";
  const account = { _id: uuid, uuid, name: "Steve", version: 7, balance: 125, equipped: { cape: cosmeticId }, emotes: Array(8).fill(null) };
  const entitlement = { uuid, cosmeticId, active: true, source: "purchase", grantedAt: new Date("2026-01-02T03:04:05.000Z") };
  const product = { cosmeticId, slug: "aurora-cape", kind: "cape", name: "Aurora", priceInr: 49, priceCoins: 100, asset: null };
  const db = {
    collection(name) {
      if (name === "store_sessions") return { async findOne(filter) { assert.match(filter.tokenHash, /^[a-f0-9]{64}$/); return { _id: "session-id", uuid, revokedAt: null }; } };
      if (name === "store_accounts") return { async findOne(filter) { return filter._id === uuid ? account : null; } };
      if (name === "store_discord_links") return { async findOne() { return null; } };
      if (name === "store_rewards") return {
        async findOne() { return null; },
        find() { return { async toArray() { return []; } }; },
      };
      if (name === "store_entitlements") return { find() { return { async toArray() { return [entitlement]; } }; } };
      if (name === "store_products") return { find() { return { async toArray() { return [product]; } }; } };
      throw new Error(`Unexpected collection ${name}`);
    },
  };
  const request = (headers = {}) => new Request("https://store.test/api/v1/me/inventory/", {
    headers: { Authorization: `Bearer ${token}`, ...headers },
  });
  const response = await handleStoreApiV1(request(), db);
  assert.equal(response.status, 200);
  const body = await response.json();
  assert.deepEqual({ version: body.version, uuid: body.minecraft_uuid, balance: body.balance }, { version: 7, uuid, balance: 125 });
  assert.deepEqual(body.owned[0], {
    cosmetic_id: cosmeticId, slug: "aurora-cape", kind: "cape", name: "Aurora", source: "purchase", obtained_via: "purchase",
    granted_at: "2026-01-02T03:04:05.000Z", gift: false, gift_from: null, gift_message: null, permanence: "permanent", state: "owned",
    price_coins: 100, direct_price_minor: 4900, direct_currency: "INR", asset: null,
  });
  assert.deepEqual(body.equipped, { cape: cosmeticId });
  const etag = response.headers.get("etag");
  assert.equal(etag, `W/"inv-${uuid.replaceAll("-", "")}-7"`);
  const cached = await handleStoreApiV1(request({ "If-None-Match": etag }), db);
  assert.equal(cached.status, 304);
});

test("public equipped-cosmetic lookup only exposes active products the player owns or is eligible to use", async () => {
  const memberUuid = "12345678-90ab-cdef-1234-567890abcdef";
  const boosterUuid = "87654321-90ab-cdef-1234-567890abcdef";
  const ownedId = "aaaaaaaa-aaaa-4aaa-8aaa-aaaaaaaaaaaa";
  const memberRewardId = "bbbbbbbb-bbbb-4bbb-8bbb-bbbbbbbbbbbb";
  const boosterRewardId = "cccccccc-cccc-4ccc-8ccc-cccccccccccc";
  const inactiveId = "dddddddd-dddd-4ddd-8ddd-dddddddddddd";
  const accounts = [
    { _id: memberUuid, equipped: { cape: ownedId, aura: memberRewardId, head: boosterRewardId, back: inactiveId } },
    { _id: boosterUuid, equipped: { cape: boosterRewardId } },
  ];
  const products = [ownedId, memberRewardId, boosterRewardId].map((cosmeticId) => ({ cosmeticId, kind: "cape", asset: null }));
  const db = {
    collection(name) {
      if (name === "store_accounts") return { find() { return { async toArray() { return accounts; } }; } };
      if (name === "store_products") return { find() { return { async toArray() { return products; } }; } };
      if (name === "store_entitlements") return { find() { return { async toArray() { return [{ uuid: memberUuid, cosmeticId: ownedId }]; } }; } };
      if (name === "store_discord_links") return { find() { return { async toArray() { return [
        { uuid: memberUuid, member: true, booster: false, pending: false },
        { uuid: boosterUuid, member: true, booster: true, pending: false },
      ]; } }; } };
      if (name === "store_rewards") return { find() { return { async toArray() { return [
        { cosmeticId: memberRewardId, requirement: "discord_member" },
        { cosmeticId: boosterRewardId, requirement: "discord_booster" },
      ]; } }; } };
      throw new Error(`Unexpected collection ${name}`);
    },
  };
  const url = `https://store.test/api/v1/players/cosmetics/?uuids=${memberUuid},${boosterUuid}`;
  const response = await handleStoreApiV1(new Request(url), db);
  assert.equal(response.status, 200);
  const { players } = await response.json();
  assert.deepEqual(Object.keys(players[memberUuid]), ["cape", "aura"]);
  assert.deepEqual(Object.keys(players[boosterUuid]), ["cape"]);
  assert.equal(players[memberUuid].cape.cosmetic_id, ownedId);
  assert.equal(players[memberUuid].aura.cosmetic_id, memberRewardId);
});
