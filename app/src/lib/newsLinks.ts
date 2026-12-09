/*
 * Home's news shows TGGClient's own releases (Minecraft's patch notes aren't shown). Bundled release notes are the offline
 * fallback; TGGClient's public release feed comes from the site's pinned GitHub release asset. Release rows always open the
 * matching TGGClient GitHub release tag, derived from the validated version rather than trusting a URL from the feed.
 */

/** One release in Home's news. `cover`: its row picture from the feed (see {@link coverThumbnail}), when it has one. */
export type NewsRelease = { version: string; date: string; title: string; summary: string; page_url?: string | null; cover?: string | null };

const VERSION = /^\d{1,3}\.\d{1,3}\.\d{1,3}$/;
const DAY = /^\d{4}-\d{2}-\d{2}$/;
const RELEASES = "https://github.com/ShadowGamerIND37/Flint-Client/releases/tag/v";

/** A validated release's GitHub page. The fixed repository and checked version prevent feed URLs opening arbitrary sites. */
export function releasePage(note: { version: string }): string | null {
  return VERSION.test(note.version) ? `${RELEASES}${note.version}` : null;
}

/**
 * A feed release's row picture: the 960-wide cover flintclient.com serves next to the release's own cover
 * (`/releases/covers/<version>-960.webp`), only when the feed's `image.url` is exactly that version's cover (.webp or .png).
 * Anything else: null (the row shows TGGClient's own picture).
 */
export function coverThumbnail(version: string, image: unknown): string | null {
  if (!VERSION.test(version) || !image || typeof image !== "object") return null;
  const url = (image as Record<string, unknown>).url;
  const base = `https://flintclient.com/releases/covers/${version}`;
  return url === `${base}.webp` || url === `${base}.png` ? `${base}-960.webp` : null;
}

/** The oldest release Home's news lists: older notes stay in the app, but aren't news any more. */
export const NEWS_SINCE = "1.0.3";

/** Newest first by version number (1.0.10 comes before 1.0.9). */
function newestFirst(a: Pick<NewsRelease, "version">, b: Pick<NewsRelease, "version">): number {
  const x = a.version.split(".").map(Number);
  const y = b.version.split(".").map(Number);
  for (let i = 0; i < 3; i++) if (x[i] !== y[i]) return y[i] - x[i];
  return 0;
}

/** Whether a release is {@link NEWS_SINCE} or newer. */
const isNews = (n: Pick<NewsRelease, "version">) => newestFirst(n, { version: NEWS_SINCE }) <= 0;

/**
 * The releases Home's news shows, newest first, `count` at most: this build's own notes, plus each release from TGGClient's
 * feed that they don't have, checked again here (a plain x.y.z version, a YYYY-MM-DD date, a title of at most 120
 * characters, a summary of at most 400; anything else is left out). For a version both have, this build's notes win.
 */
export function newsReleases(bundled: readonly NewsRelease[], feed: readonly unknown[] | null | undefined, count = 3): NewsRelease[] {
  const known = new Set(bundled.map((n) => n.version));
  const extra: NewsRelease[] = [];
  for (const raw of feed ?? []) {
    if (!raw || typeof raw !== "object") continue;
    const r = raw as Record<string, unknown>;
    if (typeof r.version !== "string" || !VERSION.test(r.version) || known.has(r.version)) continue;
    if (typeof r.date !== "string" || !DAY.test(r.date)) continue;
    if (typeof r.title !== "string" || !r.title.trim() || r.title.length > 120) continue;
    if (r.summary != null && (typeof r.summary !== "string" || r.summary.length > 400)) continue;
    known.add(r.version);
    extra.push({ version: r.version, date: r.date, title: r.title, summary: r.summary ?? "", page_url: typeof r.page_url === "string" ? r.page_url : null, cover: coverThumbnail(r.version, r.image) });
  }
  return [...bundled.filter((n) => VERSION.test(n.version)), ...extra].filter(isNews).sort(newestFirst).slice(0, count);
}
