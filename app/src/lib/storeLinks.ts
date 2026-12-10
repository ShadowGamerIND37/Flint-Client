/* Links into the browser storefront. Production links use the public Netlify alias; API traffic stays on the Store origin. */
import { storeWebsiteBase } from "./storeWeb.ts";

/** The Store's catalog for one kind (cape, wings, headwear, aura, pet, shield, gloves, emote); no kind: the Store's home. */
export function storeLink(storeUrl: string, kind?: string | null): string {
  const base = storeWebsiteBase(storeUrl);
  return kind && /^[a-z]{1,20}$/.test(kind) ? `${base}/cosmetics/?kind=${kind}` : `${base}/`;
}

/** One item's page in the Store (`/cosmetics/<slug>/`, as the game links it); without a usable slug, its kind's catalog. */
export function storeItemLink(storeUrl: string, slug: string | null | undefined, kind?: string | null): string {
  const base = storeWebsiteBase(storeUrl);
  return slug && /^[a-z0-9][a-z0-9-]{0,79}$/.test(slug) ? `${base}/cosmetics/${slug}/` : storeLink(storeUrl, kind);
}
