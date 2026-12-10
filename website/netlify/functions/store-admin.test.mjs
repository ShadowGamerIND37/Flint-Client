import test from "node:test";
import assert from "node:assert/strict";
import { reviewOrder } from "./store-admin.mjs";

test("payment approval is rejected without a matched bank transaction reference", async () => {
  const response = await reviewOrder(null, {
    orderId: "507f1f77bcf86cd799439011",
    decision: "approve",
    note: "",
  });
  assert.equal(response.status, 400);
  assert.match((await response.json()).error, /transaction reference/i);
});
