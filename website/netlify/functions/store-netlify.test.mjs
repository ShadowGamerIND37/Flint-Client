import test from "node:test";
import assert from "node:assert/strict";
import { readFile } from "node:fs/promises";

test("Netlify routes serve Store pages and preserve the launcher v1 API paths", async () => {
  const config = await readFile(new URL("../../../netlify.toml", import.meta.url), "utf8");
  assert.match(config, /base = "website"/);
  assert.match(config, /from = "\/api\/v1\/\*"[\s\S]*?to = "\/.netlify\/functions\/store-api-v1\/:splat"/);
  assert.match(config, /from = "\/api\/store\/proof"/);
  assert.match(config, /from = "\/api\/store\/setup"/);
});
