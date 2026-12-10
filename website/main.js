const OWNER = "ShadowGamerIND37";
const REPO = "Flint-Client";
const LATEST_RELEASE_API = `https://api.github.com/repos/${OWNER}/${REPO}/releases/latest`;

const navToggle = document.querySelector(".nav-toggle");
const primaryNav = document.querySelector("#primary-nav");

function closeMenu() {
  navToggle?.setAttribute("aria-expanded", "false");
  navToggle?.setAttribute("aria-label", "Open navigation");
  primaryNav?.classList.remove("is-open");
  document.body.classList.remove("menu-open");
}

navToggle?.addEventListener("click", () => {
  const isOpen = navToggle.getAttribute("aria-expanded") === "true";
  navToggle.setAttribute("aria-expanded", String(!isOpen));
  navToggle.setAttribute("aria-label", isOpen ? "Open navigation" : "Close navigation");
  primaryNav?.classList.toggle("is-open", !isOpen);
  document.body.classList.toggle("menu-open", !isOpen);
});

primaryNav?.querySelectorAll("a").forEach((link) => link.addEventListener("click", closeMenu));
document.addEventListener("pointerdown", (event) => {
  if (navToggle?.getAttribute("aria-expanded") !== "true") return;
  if (primaryNav?.contains(event.target) || navToggle?.contains(event.target)) return;
  closeMenu();
});
document.addEventListener("keydown", (event) => {
  if (event.key === "Escape") {
    const wasOpen = navToggle?.getAttribute("aria-expanded") === "true";
    closeMenu();
    if (wasOpen) navToggle?.focus();
  }
});

const desktopViewport = window.matchMedia("(min-width: 761px)");
if (desktopViewport.addEventListener) {
  desktopViewport.addEventListener("change", (event) => {
    if (event.matches) closeMenu();
  });
} else {
  desktopViewport.addListener?.((event) => {
    if (event.matches) closeMenu();
  });
}

function humanSize(bytes) {
  if (!Number.isFinite(bytes) || bytes <= 0) return "";
  return `${(bytes / 1024 / 1024).toFixed(1)} MB`;
}

function applyRelease(release, installer) {
  const version = release.tag_name.replace(/^v/, "");
  const size = humanSize(installer.size);
  const meta = [version, "Windows x64", size].filter(Boolean).join(" · ");

  document.querySelectorAll(".js-download").forEach((link) => {
    link.href = installer.browser_download_url;
    link.setAttribute("aria-label", `Download TGGClient ${version} for Windows x64 from GitHub`);
  });
  const releaseVersion = document.querySelector("#release-version");
  const announcementVersion = document.querySelector("#announcement-version");
  const footerVersion = document.querySelector("#footer-version");
  const downloadMeta = document.querySelector("#download-meta-text");
  if (releaseVersion) releaseVersion.textContent = `Version ${version}`;
  if (announcementVersion) announcementVersion.textContent = `TGGCLIENT ${version} IS OUT`;
  if (footerVersion) footerVersion.textContent = version;
  if (downloadMeta) downloadMeta.textContent = `${meta} · Direct from GitHub`;

  document.querySelectorAll(".announcement a, .release-link, .footer-bottom>a").forEach((link) => {
    link.href = release.html_url;
  });
}

const RELEASES_API = `https://api.github.com/repos/${OWNER}/${REPO}/releases?per_page=20`;
const RELEASES_PAGE = `https://github.com/${OWNER}/${REPO}/releases`;
const CHANGELOG_PAGE_SIZE = 3;
let stableChangelogReleases = [];
let changelogVisibleCount = CHANGELOG_PAGE_SIZE;

function releaseSummary(body = "") {
  const lines = body
    .split("\n")
    .map((line) => line.trim())
    .filter((line) => /^[-*]\s+/.test(line))
    .map((line) => line.replace(/^[-*]\s+/, "")
      .replace(/\*\*([^*]+)\*\*/g, "$1")
      .replace(/`([^`]+)`/g, "$1")
      .replace(/\[([^\]]+)\]\([^)]+\)/g, "$1")
      .trim())
    .filter(Boolean);
  const summary = lines.length ? lines : body.trim().split(/\n\s*\n/).filter(Boolean).slice(0, 2);
  return summary.slice(0, 3).map((line) => line.length > 170 ? `${line.slice(0, 167).trimEnd()}…` : line);
}

function makeReleaseCard(release) {
  const isLatest = release === stableChangelogReleases[0];
  const card = document.createElement("article");
  card.className = `changelog-entry${isLatest ? " changelog-entry-latest" : ""}`;

  const meta = document.createElement("div");
  meta.className = "changelog-entry-meta";
  const version = document.createElement("span");
  version.className = "changelog-version";
  version.textContent = release.tag_name || "Release";
  meta.append(version);

  if (isLatest) {
    const latest = document.createElement("span");
    latest.className = "changelog-latest-badge";
    latest.textContent = "LATEST";
    meta.append(latest);
  }

  if (release.published_at) {
    const date = new Date(release.published_at);
    if (!Number.isNaN(date.valueOf())) {
      const time = document.createElement("time");
      time.dateTime = date.toISOString();
      time.textContent = new Intl.DateTimeFormat("en", { month: "short", day: "numeric", year: "numeric" }).format(date);
      meta.append(time);
    }
  }

  const title = document.createElement("h3");
  title.textContent = release.name || release.tag_name || "TGGClient update";
  card.append(meta, title);

  const notes = releaseSummary(release.body || "");
  if (notes.length) {
    const list = document.createElement("ul");
    list.className = "changelog-notes";
    notes.forEach((note) => {
      const item = document.createElement("li");
      item.textContent = note;
      list.append(item);
    });
    card.append(list);
  } else {
    const empty = document.createElement("p");
    empty.className = "changelog-no-notes";
    empty.textContent = "Release notes are available on the release page.";
    card.append(empty);
  }

  const link = document.createElement("a");
  link.className = "changelog-release-link";
  link.href = release.html_url;
  link.target = "_blank";
  link.rel = "noreferrer";
  link.textContent = "Full release notes ↗";
  card.append(link);
  return card;
}

function showChangelogStatus(message) {
  const container = document.querySelector("#changelog-list");
  if (!container) return;
  const status = document.createElement("p");
  status.className = "changelog-status";
  status.append(document.createTextNode(`${message} `));
  const link = document.createElement("a");
  link.href = RELEASES_PAGE;
  link.target = "_blank";
  link.rel = "noreferrer";
  link.textContent = "Browse all GitHub releases ↗";
  status.append(link);
  container.replaceChildren(status);
  container.setAttribute("aria-busy", "false");
}

function renderChangelog() {
  const container = document.querySelector("#changelog-list");
  const search = document.querySelector("#changelog-search-input");
  const results = document.querySelector("#changelog-results");
  const more = document.querySelector("#changelog-more");
  if (!container) return;

  const query = search?.value.trim().toLocaleLowerCase() || "";
  const matching = query
    ? stableChangelogReleases.filter((release) =>
      `${release.tag_name} ${release.name || ""} ${release.body || ""}`.toLocaleLowerCase().includes(query))
    : stableChangelogReleases;
  const visible = query ? matching : matching.slice(0, changelogVisibleCount);

  if (visible.length) {
    container.replaceChildren(...visible.map(makeReleaseCard));
  } else {
    const empty = document.createElement("p");
    empty.className = "changelog-empty";
    empty.textContent = query
      ? "No release notes match that search. Try a version number or another keyword."
      : "There are no published releases to show yet.";
    container.replaceChildren(empty);
  }

  if (results) {
    results.textContent = query
      ? `${matching.length} matching ${matching.length === 1 ? "release" : "releases"}`
      : `Showing ${visible.length} of ${stableChangelogReleases.length} stable releases`;
  }
  if (more) more.hidden = Boolean(query) || visible.length >= stableChangelogReleases.length;
  container.setAttribute("aria-busy", "false");
}

async function loadChangelog() {
  const container = document.querySelector("#changelog-list");
  if (!container) return;
  container.setAttribute("aria-busy", "true");
  const controller = new AbortController();
  const timeout = window.setTimeout(() => controller.abort(), 6000);
  try {
    const response = await fetch(RELEASES_API, {
      headers: { Accept: "application/vnd.github+json" },
      signal: controller.signal,
    });
    if (!response.ok) throw new Error("Release history unavailable");
    const releases = await response.json();
    stableChangelogReleases = Array.isArray(releases)
      ? releases.filter((release) => !release.draft && !release.prerelease && release.tag_name && /^https:\/\/github\.com\//.test(release.html_url || ""))
      : [];
    if (!stableChangelogReleases.length) throw new Error("No published releases found");
    const tools = document.querySelector("#changelog-tools");
    if (tools) tools.hidden = false;
    renderChangelog();
  } catch {
    showChangelogStatus("Release notes couldn’t be loaded right now.");
  } finally {
    window.clearTimeout(timeout);
  }
}

const changelogSearch = document.querySelector("#changelog-search-input");
changelogSearch?.addEventListener("input", renderChangelog);
document.querySelector("#changelog-more")?.addEventListener("click", () => {
  changelogVisibleCount += CHANGELOG_PAGE_SIZE;
  renderChangelog();
});

async function updateReleaseLinks() {
  const controller = new AbortController();
  const timeout = window.setTimeout(() => controller.abort(), 5000);
  try {
    const response = await fetch(LATEST_RELEASE_API, {
      headers: { Accept: "application/vnd.github+json" },
      signal: controller.signal,
    });
    if (!response.ok) return;
    const release = await response.json();
    if (release.draft || release.prerelease || !Array.isArray(release.assets)) return;
    const installer = release.assets.find((asset) => /^TGGClient_\d+\.\d+\.\d+_x64-setup\.exe$/i.test(asset.name));
    if (!installer?.browser_download_url) return;
    const downloadUrl = new URL(installer.browser_download_url);
    if (downloadUrl.protocol !== "https:" || downloadUrl.hostname !== "github.com") return;
    applyRelease(release, installer);
  } catch {
    // The /download/windows route is the server-side GitHub lookup and fallback, including on Netlify.
  } finally {
    window.clearTimeout(timeout);
  }
}

updateReleaseLinks();
loadChangelog();

const faqItems = [...document.querySelectorAll("#faq-list details")];
const faqToggle = document.querySelector("#faq-toggle");
function syncFaqToggle() {
  if (!faqToggle || !faqItems.length) return;
  const allOpen = faqItems.every((item) => item.open);
  faqToggle.setAttribute("aria-expanded", String(allOpen));
  faqToggle.textContent = allOpen ? "Collapse all questions" : "Expand all questions";
}
faqToggle?.addEventListener("click", () => {
  const shouldOpen = !faqItems.every((item) => item.open);
  faqItems.forEach((item) => { item.open = shouldOpen; });
  syncFaqToggle();
});
faqItems.forEach((item) => item.addEventListener("toggle", syncFaqToggle));

const year = document.querySelector("#year");
if (year) year.textContent = String(new Date().getFullYear());

const tourTabs = [...document.querySelectorAll('[role="tab"][data-tab]')];

function activateTourTab(tab, moveFocus = false) {
  tourTabs.forEach((item) => {
    const active = item === tab;
    item.setAttribute("aria-selected", String(active));
    item.tabIndex = active ? 0 : -1;
    const panel = document.getElementById(item.dataset.tab);
    if (panel) panel.hidden = !active;
  });
  if (moveFocus) tab.focus();
}

tourTabs.forEach((tab, index) => {
  tab.addEventListener("click", () => activateTourTab(tab));
  tab.addEventListener("keydown", (event) => {
    let next = index;
    if (event.key === "ArrowRight") next = (index + 1) % tourTabs.length;
    else if (event.key === "ArrowLeft") next = (index - 1 + tourTabs.length) % tourTabs.length;
    else if (event.key === "Home") next = 0;
    else if (event.key === "End") next = tourTabs.length - 1;
    else return;
    event.preventDefault();
    activateTourTab(tourTabs[next], true);
  });
});

// Reveal content only when it enters view; if observers are unavailable, the page stays visible.
const reducedMotion = window.matchMedia("(prefers-reduced-motion: reduce)").matches;
if ("IntersectionObserver" in window && !reducedMotion) {
  const revealTargets = document.querySelectorAll(
    ".section-heading, .feature-card, .start-step, .version-copy, .download-panel, .faq-list",
  );
  if (revealTargets.length) {
    document.documentElement.classList.add("has-js");
    const revealObserver = new IntersectionObserver((entries, observer) => {
      entries.forEach((entry) => {
        if (!entry.isIntersecting) return;
        entry.target.classList.add("is-visible");
        observer.unobserve(entry.target);
      });
    }, { threshold: 0.12, rootMargin: "0px 0px -32px 0px" });
    revealTargets.forEach((element) => {
      element.classList.add("reveal");
      revealObserver.observe(element);
    });
  }
}

// Keep the active section apparent in the desktop and mobile navigation.
const sectionLinks = [...(primaryNav?.querySelectorAll('a[href^="#"]') ?? [])]
  .map((link) => ({ link, section: document.querySelector(link.getAttribute("href")) }))
  .filter(({ section }) => section);
if ("IntersectionObserver" in window && sectionLinks.length) {
  const sectionObserver = new IntersectionObserver((entries) => {
    const current = entries
      .filter((entry) => entry.isIntersecting)
      .sort((a, b) => b.intersectionRatio - a.intersectionRatio)[0];
    if (!current) return;
    sectionLinks.forEach(({ link, section }) => {
      if (section === current.target) link.setAttribute("aria-current", "location");
      else link.removeAttribute("aria-current");
    });
  }, { rootMargin: "-24% 0px -65% 0px", threshold: [0, 0.1, 0.25, 0.5] });
  sectionLinks.forEach(({ section }) => sectionObserver.observe(section));
}

const backToTop = document.querySelector("#back-to-top");
const heroSection = document.querySelector("#top");
if ("IntersectionObserver" in window && backToTop && heroSection) {
  const topObserver = new IntersectionObserver(([entry]) => {
    if (entry.isIntersecting) {
      backToTop.classList.remove("is-visible");
      backToTop.hidden = true;
    } else {
      backToTop.hidden = false;
      requestAnimationFrame(() => backToTop.classList.add("is-visible"));
    }
  }, { threshold: 0.05 });
  topObserver.observe(heroSection);
}
