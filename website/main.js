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
document.addEventListener("keydown", (event) => {
  if (event.key === "Escape") closeMenu();
});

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
