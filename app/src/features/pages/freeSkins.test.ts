import assert from "node:assert/strict";
import { readFile } from "node:fs/promises";
import test from "node:test";

const presets = ["tgg-starter.png", "ember.png", "moss.png"];

test("the bundled free offline skin presets are valid Minecraft-size PNG files", async () => {
  for (const name of presets) {
    const bytes = await readFile(new URL(`../../assets/free-skins/${name}`, import.meta.url));
    assert.deepEqual([...bytes.subarray(0, 8)], [137, 80, 78, 71, 13, 10, 26, 10], name);
    assert.equal(bytes.readUInt32BE(16), 64, `${name}: width`);
    assert.equal(bytes.readUInt32BE(20), 64, `${name}: height`);
    assert.ok(bytes.length <= 64 * 1024, `${name}: fits the offline skin limit`);
  }
});
