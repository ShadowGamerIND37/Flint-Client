/*
 * Home's news shows TGGClient's own releases (Minecraft's patch notes aren't shown). Bundled release notes are the offline
 * fallback; newer releases come from the public release feed. Release rows always open the matching GitHub tag derived from
 * a validated version, never a URL supplied by the feed.
 */

export type NewsRelease = { version: string; date: string; title: string; summary: string; page_url?: string | null };

const VERSION = /^\d{1,3}\.\d{1,3}\.\d{1,3}$/;
const DAY = /^\d{4}-\d{2}-\d{2}$/;
const RELEASES = "https://github.com/ShadowGamerIND37/Flint-Client/releases/tag/v";

export function releasePage(note: { version: string }): string | null {
  return VERSION.test(note.version) ? `${RELEASES}${note.version}` : null;
}

export const NEWS_SINCE = "1.0.3";

function newestFirst(a: Pick<NewsRelease, "version">, b: Pick<NewsRelease, "version">): number {
  const x = a.version.split(".").map(Number);
  const y = b.version.split(".").map(Number);
  for (let i = 0; i < 3; i++) if (x[i] !== y[i]) return y[i] - x[i];
  return 0;
}

const isNews = (n: Pick<NewsRelease, "version">) => newestFirst(n, { version: NEWS_SINCE }) <= 0;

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
    extra.push({ version: r.version, date: r.date, title: r.title, summary: r.summary ?? "", page_url: typeof r.page_url === "string" ? r.page_url : null });
  }
  return [...bundled.filter((n) => VERSION.test(n.version)), ...extra].filter(isNews).sort(newestFirst).slice(0, count);
}
