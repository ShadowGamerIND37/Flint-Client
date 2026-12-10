import test from "node:test";
import assert from "node:assert/strict";
import { approveLauncherLink } from "./store-auth.mjs";

test("launcher pairing consumes its one-time code and writes the linked identities atomically", async () => {
  const uuid = "12345678-90ab-cdef-1234-567890abcdef";
  const identity = { tenantId: "aaaaaaaa-aaaa-4aaa-8aaa-aaaaaaaaaaaa", objectId: "bbbbbbbb-bbbb-4bbb-8bbb-bbbbbbbbbbbb", subject: "tenant:user" };
  const codeRecord = { _id: "link-code", userCode: "ABCD-EFGH", identity, status: "pending", expiresAt: new Date(Date.now() + 60_000) };
  const links = new Map();
  const accounts = new Map();
  const db = {
    client: { startSession: () => ({ withTransaction: async (work) => work(), endSession: async () => {} }) },
    collection(name) {
      if (name === "store_link_codes") return {
        async findOne(filter) {
          return codeRecord.userCode === filter.userCode && codeRecord.status === filter.status && codeRecord.expiresAt > filter.expiresAt.$gt ? codeRecord : null;
        },
        async updateOne(filter, update) {
          if (codeRecord._id !== filter._id || codeRecord.status !== filter.status || codeRecord.expiresAt <= filter.expiresAt.$gt) return { modifiedCount: 0 };
          Object.assign(codeRecord, update.$set);
          return { modifiedCount: 1 };
        },
      };
      if (name === "store_microsoft_links") return {
        async findOne(filter) {
          if (filter.subject) return links.get(filter.subject) || null;
          return [...links.values()].find((link) => link.uuid === filter.uuid) || null;
        },
        async updateOne(filter, update) {
          links.set(filter.subject, { ...update.$setOnInsert, ...update.$set });
          return { upsertedCount: 1 };
        },
      };
      if (name === "store_accounts") return {
        async updateOne(filter, update) { accounts.set(filter._id, update.$set); return { modifiedCount: 1 }; },
      };
      throw new Error(`Unexpected collection ${name}`);
    },
  };
  const request = () => new Request("https://store.test/api/v1/store-link/approve/", {
    method: "POST", headers: { "Content-Type": "application/json" }, body: JSON.stringify({ code: "abcd-efgh" }),
  });

  const approved = await approveLauncherLink(db, request(), { uuid, name: "Steve" });
  assert.equal(approved.status, 200);
  assert.equal(codeRecord.status, "approved");
  assert.equal(links.get(identity.subject).uuid, uuid);
  assert.equal(accounts.get(uuid).microsoftSubject, identity.subject);

  const replay = await approveLauncherLink(db, request(), { uuid, name: "Steve" });
  assert.equal(replay.status, 409);
  assert.equal((await replay.json()).error, "code_invalid");
  assert.equal(links.size, 1);
});
