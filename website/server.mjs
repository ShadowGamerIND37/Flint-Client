import { createServer } from "node:http";
import { readFile } from "node:fs/promises";
import { extname, resolve, sep } from "node:path";
import { fileURLToPath } from "node:url";

const root = resolve(fileURLToPath(new URL(".", import.meta.url)));
const host = process.env.HOST || "0.0.0.0";
const port = Number.parseInt(process.env.PORT || "4173", 10);
const fallbackDownload = "https://github.com/ShadowGamerIND37/Flint-Client/releases/download/v1.0.9/TGGClient_1.0.9_x64-setup.exe";
const mime = {
  ".css": "text/css; charset=utf-8",
  ".html": "text/html; charset=utf-8",
  ".ico": "image/x-icon",
  ".js": "text/javascript; charset=utf-8",
  ".jpg": "image/jpeg",
  ".jpeg": "image/jpeg",
  ".json": "application/json; charset=utf-8",
  ".png": "image/png",
  ".svg": "image/svg+xml",
  ".txt": "text/plain; charset=utf-8",
  ".webp": "image/webp",
  ".woff2": "font/woff2",
};

async function latestWindowsDownload() {
  const controller = new AbortController();
  const timeout = setTimeout(() => controller.abort(), 4000);
  try {
    const result = await fetch("https://api.github.com/repos/ShadowGamerIND37/Flint-Client/releases/latest", {
      headers: { Accept: "application/vnd.github+json", "User-Agent": "TGGClient-website-local" },
      signal: controller.signal,
    });
    if (!result.ok) return fallbackDownload;
    const release = await result.json();
    const version = /^v(\d+\.\d+\.\d+)$/.exec(release.tag_name || "")?.[1];
    const asset = version && !release.draft && !release.prerelease
      ? release.assets?.find((item) => item.name === `TGGClient_${version}_x64-setup.exe`)
      : null;
    if (!asset?.browser_download_url) return fallbackDownload;
    const target = new URL(asset.browser_download_url);
    return target.protocol === "https:" && target.hostname === "github.com" ? target.href : fallbackDownload;
  } catch {
    return fallbackDownload;
  } finally {
    clearTimeout(timeout);
  }
}

const server = createServer(async (request, response) => {
  if (request.method !== "GET" && request.method !== "HEAD") {
    response.writeHead(405, { Allow: "GET, HEAD" }).end("Method not allowed");
    return;
  }

  let pathname;
  let search;
  try {
    const requestUrl = new URL(request.url || "/", "http://localhost");
    pathname = decodeURIComponent(requestUrl.pathname);
    search = requestUrl.search;
  } catch {
    response.writeHead(400).end("Bad request");
    return;
  }
  if (pathname === "/download/windows") {
    const target = await latestWindowsDownload();
    response.writeHead(302, { Location: target, "Cache-Control": "no-store", "Referrer-Policy": "no-referrer" }).end();
    return;
  }

  if (pathname.startsWith("/api/store/") || pathname.startsWith("/api/auth/") || pathname.startsWith("/api/v1/")) {
    response.writeHead(503, { "Content-Type": "application/json; charset=utf-8", "Cache-Control": "no-store" }).end(JSON.stringify({ error: "Store API is available after Netlify environment setup." }));
    return;
  }
  const isStorePage = pathname === "/store" || pathname.startsWith("/store/") || pathname === "/cosmetics" || pathname.startsWith("/cosmetics/");
  const relative = isStorePage ? "store.html" : pathname === "/" ? "index.html" : pathname.replace(/^\/+/, "");
  const file = resolve(root, relative);
  if (file !== root && !file.startsWith(`${root}${sep}`)) {
    response.writeHead(403).end("Forbidden");
    return;
  }

  try {
    const body = await readFile(file);
    response.writeHead(200, {
      "Content-Type": mime[extname(file).toLowerCase()] || "application/octet-stream",
      "Cache-Control": "no-cache",
      "X-Content-Type-Options": "nosniff",
      "Referrer-Policy": "strict-origin-when-cross-origin",
    });
    if (request.method === "HEAD") response.end();
    else response.end(body);
  } catch {
    response.writeHead(404, { "Content-Type": "text/plain; charset=utf-8" }).end("Not found");
  }
});

server.listen(port, host, () => {
  console.log(`TGGClient website listening on http://${host}:${port}`);
});
