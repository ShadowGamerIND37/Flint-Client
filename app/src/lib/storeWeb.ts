/** Public URLs for the browser storefront. API requests continue to use the Store origin supplied by TGGClient. */
export const STORE_WEBSITE_BASE = "https://tgglauncher.netlify.app";
const PRODUCTION_STORE_ORIGIN = "https://tgglauncher.netlify.app";

/** Route a production Store URL through the public website alias; leave staging and local QA stores untouched. */
export function storeWebsiteUrl(url: string): string {
  try {
    const parsed = new URL(url);
    if (parsed.origin !== PRODUCTION_STORE_ORIGIN) return url;
    const path = parsed.pathname === "/" ? "/store/" : parsed.pathname;
    return `${STORE_WEBSITE_BASE}${path}${parsed.search}${parsed.hash}`;
  } catch {
    return url;
  }
}

/** The browser-facing base for generated Store URLs. */
export function storeWebsiteBase(storeUrl: string): string {
  const clean = storeUrl.replace(/\/+$/, "");
  try {
    if (new URL(clean).origin === PRODUCTION_STORE_ORIGIN) return `${STORE_WEBSITE_BASE}/store`;
  } catch {
    // Keep unparseable and test-only URLs exactly as supplied.
  }
  return clean;
}
