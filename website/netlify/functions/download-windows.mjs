const OWNER = "ShadowGamerIND37";
const REPO = "Flint-Client";
const FALLBACK_TAG = "v1.0.10";
const FALLBACK_URL = `https://github.com/${OWNER}/${REPO}/releases/download/${FALLBACK_TAG}/TGGClient_1.0.10_x64-setup.exe`;
const RELEASES_API = `https://api.github.com/repos/${OWNER}/${REPO}/releases/latest`;

function redirect(url) {
  return new Response(null, {
    status: 302,
    headers: {
      Location: url,
      "Cache-Control": "no-store",
      "Referrer-Policy": "no-referrer",
    },
  });
}

export default async function downloadWindows(request) {
  if (request.method !== "GET" && request.method !== "HEAD") {
    return new Response("Method not allowed", { status: 405, headers: { Allow: "GET, HEAD" } });
  }

  const controller = new AbortController();
  const timeout = setTimeout(() => controller.abort(), 4500);
  try {
    const response = await fetch(RELEASES_API, {
      cache: "no-store",
      headers: { Accept: "application/vnd.github+json", "User-Agent": "TGGClient-website" },
      signal: controller.signal,
    });
    if (response.ok) {
      const release = await response.json();
      const version = /^v(\d+\.\d+\.\d+)$/.exec(release.tag_name ?? "")?.[1];
      const asset = version && !release.draft && !release.prerelease
        ? release.assets?.find((item) => item.name === `TGGClient_${version}_x64-setup.exe`)
        : null;
      if (asset?.browser_download_url) {
        const target = new URL(asset.browser_download_url);
        if (target.protocol === "https:" && target.hostname === "github.com") return redirect(target.href);
      }
    }
  } catch {
    // Keep the download route useful if the GitHub API is down or rate-limited.
  } finally {
    clearTimeout(timeout);
  }

  return redirect(FALLBACK_URL);
}
