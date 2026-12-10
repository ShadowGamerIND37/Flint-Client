import assert from "node:assert/strict";
import { test } from "node:test";
import { storeWebsiteBase, storeWebsiteUrl } from "./storeWeb.ts";

test("production browser links use the public site alias and retain paths and query strings", () => {
  assert.equal(storeWebsiteUrl("https://tgglauncher.netlify.app/cosmetics/flint-bound-4b8ra/?for=gift"), "https://tgglauncher.netlify.app/cosmetics/flint-bound-4b8ra/?for=gift");
  assert.equal(storeWebsiteUrl("https://tgglauncher.netlify.app/"), "https://tgglauncher.netlify.app/store/");
  assert.equal(storeWebsiteBase("https://tgglauncher.netlify.app/"), "https://tgglauncher.netlify.app/store");
});

test("staging, local, and lookalike origins are not rewritten", () => {
  for (const url of [
    "https://flint-store-website-preview.example.workers.dev/cosmetics/a/",
    "http://localhost:3214/cosmetics/a/",
    "https://tgglauncher.netlify.app.evil.example/cosmetics/a/",
    "https://tgglauncher.netlify.app:8443/cosmetics/a/",
  ]) assert.equal(storeWebsiteUrl(url), url);
});
