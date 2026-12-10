import assert from "node:assert/strict";
import test from "node:test";
import downloadWindows from "./download-windows.mjs";

const fallback = "https://github.com/ShadowGamerIND37/Flint-Client/releases/download/v1.0.10/TGGClient_1.0.10_x64-setup.exe";
const originalFetch = globalThis.fetch;

async function withRelease(release, run) {
  globalThis.fetch = async () => ({ ok: true, json: async () => release });
  try {
    await run();
  } finally {
    globalThis.fetch = originalFetch;
  }
}

test("redirects to the latest stable, version-matched Windows installer", async () => {
  const url = "https://github.com/ShadowGamerIND37/Flint-Client/releases/download/v1.0.8/TGGClient_1.0.8_x64-setup.exe";
  await withRelease({
    tag_name: "v1.0.8",
    draft: false,
    prerelease: false,
    assets: [{ name: "TGGClient_1.0.8_x64-setup.exe", browser_download_url: url }],
  }, async () => {
    const response = await downloadWindows(new Request("https://tggclient.example/download/windows"));
    assert.equal(response.status, 302);
    assert.equal(response.headers.get("location"), url);
    assert.equal(response.headers.get("cache-control"), "no-store");
  });
});

test("falls back when there is no stable release asset", async () => {
  await withRelease({
    tag_name: "v1.0.8-rc.1",
    draft: false,
    prerelease: true,
    assets: [{ name: "TGGClient_1.0.8_x64-setup.exe", browser_download_url: "https://github.com/example/app/file.exe" }],
  }, async () => {
    const response = await downloadWindows(new Request("https://tggclient.example/download/windows"));
    assert.equal(response.status, 302);
    assert.equal(response.headers.get("location"), fallback);
  });
});

test("rejects non-GitHub download URLs", async () => {
  await withRelease({
    tag_name: "v1.0.8",
    draft: false,
    prerelease: false,
    assets: [{ name: "TGGClient_1.0.8_x64-setup.exe", browser_download_url: "https://bad.example/payload.exe" }],
  }, async () => {
    const response = await downloadWindows(new Request("https://tggclient.example/download/windows"));
    assert.equal(response.headers.get("location"), fallback);
  });
});

test("rejects methods other than GET and HEAD", async () => {
  const response = await downloadWindows(new Request("https://tggclient.example/download/windows", { method: "POST" }));
  assert.equal(response.status, 405);
  assert.equal(response.headers.get("allow"), "GET, HEAD");
});
