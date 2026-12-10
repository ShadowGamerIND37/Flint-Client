import test from "node:test";
import assert from "node:assert/strict";
import { adminAuthorized, deviceHash, localDeviceId, upiUri, validProduct } from "./store-core.mjs";

test("device IDs require v4 UUIDs and ownership hashes remain non-reversible identifiers", () => {
  const id = "02f051a6-0cec-4e9c-80b2-8213fa9b21ab";
  assert.equal(localDeviceId(id), true);
  assert.equal(localDeviceId("not-a-device"), false);
  assert.equal(deviceHash(id).length, 64);
  assert.notEqual(deviceHash(id), id);
});

test("product input is constrained and normalized before it reaches MongoDB", () => {
  const product = validProduct({ slug: "Moon-Cape", name: "Moon Cape", kind: "cape", priceInr: 199, imageUrl: "/assets/moon.webp", active: true });
  assert.equal(product.slug, "moon-cape");
  assert.match(product.cosmeticId, /^[a-f0-9-]{36}$/);
  assert.equal(product.asset, null);
  assert.equal(validProduct({ slug: "x", name: "Bad", kind: "cape", priceInr: 1.5 }), null);
  assert.equal(validProduct({ slug: "x", name: "Bad", kind: "cape", priceInr: 20, asset: { id: "not-a-uuid", version: 1, url: "https://assets.example/file.png", sha256: "x".repeat(64) } }), null);
  assert.equal(validProduct({ slug: "x", name: "Bad", kind: "script", priceInr: 2 }), null);
  assert.equal(validProduct({ slug: "x", name: "Bad", kind: "cape", priceInr: 2, imageUrl: "javascript:alert(1)" }), null);
});

test("UPI intent uses exact INR amount and unique payment reference", () => {
  const uri = upiUri({ vpa: "example@bank", payeeName: "TGGClient", amountInr: 199, reference: "TGG-A1B2C3D4" });
  assert.match(uri, /^upi:\/\/pay\?/);
  const query = new URLSearchParams(uri.split("?")[1]);
  assert.equal(query.get("am"), "199.00");
  assert.equal(query.get("tn"), "TGG-A1B2C3D4");
  assert.throws(() => upiUri({ vpa: "invalid", payeeName: "Shop", amountInr: 1, reference: "x" }), /PAYMENT_NOT_CONFIGURED/);
});

test("admin bearer tokens are constant-time checked after length validation", () => {
  const request = new Request("https://example.test", { headers: { Authorization: "Bearer a-very-long-admin-token-for-tests" } });
  assert.equal(adminAuthorized(request, "a-very-long-admin-token-for-tests"), true);
  assert.equal(adminAuthorized(request, "a-different-long-token-for-tests"), false);
  assert.equal(adminAuthorized(request, ""), false);
});
