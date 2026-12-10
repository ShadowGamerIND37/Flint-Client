import assert from "node:assert/strict";
import { test } from "node:test";
import { storeItemLink, storeLink } from "./storeLinks.ts";

test("a kind opens the public Store alias for it; none opens the Store home", () => {
  assert.equal(storeLink("https://tgglauncher.netlify.app", "wings"), "https://tgglauncher.netlify.app/store/cosmetics/?kind=wings");
  assert.equal(storeLink("https://tgglauncher.netlify.app/", "headwear"), "https://tgglauncher.netlify.app/store/cosmetics/?kind=headwear");
  assert.equal(storeLink("https://tgglauncher.netlify.app"), "https://tgglauncher.netlify.app/store/");
  assert.equal(storeLink("https://tgglauncher.netlify.app", null), "https://tgglauncher.netlify.app/store/");
  assert.equal(storeLink("https://tgglauncher.netlify.app", "x&y=1"), "https://tgglauncher.netlify.app/store/", "only a plain kind name");
  assert.equal(storeLink("https://staging.example.workers.dev", "wings"), "https://staging.example.workers.dev/cosmetics/?kind=wings");
});

test("a locked item opens its own page through the public alias", () => {
  assert.equal(storeItemLink("https://tgglauncher.netlify.app", "monarch-s-cape-notspyking-s-themed-t1tf2", "cape"), "https://tgglauncher.netlify.app/store/cosmetics/monarch-s-cape-notspyking-s-themed-t1tf2/");
  assert.equal(storeItemLink("https://tgglauncher.netlify.app/", "../evil", "cape"), "https://tgglauncher.netlify.app/store/cosmetics/?kind=cape", "never an odd path");
  assert.equal(storeItemLink("https://tgglauncher.netlify.app", null, null), "https://tgglauncher.netlify.app/store/");
});
