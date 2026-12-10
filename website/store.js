const DEVICE_KEY = "tgg-store-device-v1";
const ORDERS_KEY = "tgg-store-local-orders-v1";
const OWNED_KEY = "tgg-store-local-owned-v1";
const api = (path, options = {}) => fetch(`/api/store/${path}`, { cache: "no-store", ...options });
const $ = (selector, root = document) => root.querySelector(selector);
const text = (node, value) => { node.textContent = value ?? ""; };
const escapeUrl = (value) => {
  if (typeof value !== "string") return null;
  if (value.startsWith("/assets/")) return value;
  try { const u = new URL(value); return u.protocol === "https:" ? u.href : null; } catch { return null; }
};
const money = (amount) => new Intl.NumberFormat("en-IN", { style: "currency", currency: "INR", maximumFractionDigits: 0 }).format(amount);
let items = [];
let activeCreator = null;
let activeOrder = null;
let pendingCheckout = null;
let pollTimer = 0;
let adminToken = sessionStorage.getItem("tgg-store-admin-token") || "";
let accountState = null;
let linkPollTimer = 0;

function deviceId() {
  let id = localStorage.getItem(DEVICE_KEY);
  if (!/^[a-f0-9-]{36}$/i.test(id || "")) {
    id = crypto.randomUUID();
    localStorage.setItem(DEVICE_KEY, id);
  }
  return id;
}
function orders() {
  try { const value = JSON.parse(localStorage.getItem(ORDERS_KEY) || "[]"); return Array.isArray(value) ? value : []; }
  catch { return []; }
}
function ownedIds() {
  try { const value = JSON.parse(localStorage.getItem(OWNED_KEY) || "[]"); return new Set(Array.isArray(value) ? value.filter((x) => typeof x === "string") : []); }
  catch { return new Set(); }
}
function setStatus(message, error = false) {
  const node = $("#status");
  text(node, message);
  node.classList.toggle("is-error", error);
}
async function loadAccount() {
  try {
    const response = await fetch("/api/auth/me", { cache: "no-store", credentials: "same-origin" });
    accountState = response.ok ? await response.json() : { signedIn: false };
  } catch { accountState = { signedIn: false }; }
  const signedIn = Boolean(accountState?.signedIn);
  $("#microsoft-signin").hidden = signedIn;
  $("#signout").hidden = !signedIn;
  $("#link-launcher").hidden = !signedIn || Boolean(accountState?.minecraft);
  text($("#account-title"), signedIn ? `Signed in · ${accountState.name || "Microsoft account"}` : "Sign in to link your launcher");
  text($("#account-status"), signedIn
    ? accountState.minecraft ? `Linked to Minecraft Java account ${accountState.minecraft.name}. Online inventory is account-bound.` : "Microsoft verified. Link the Minecraft account by approving a one-time code in the launcher."
      : "Microsoft sign-in lets you link a Minecraft account after approving the code in your launcher.");
  if (items.length) renderItems();
}
async function startLauncherLink() {
  const button = $("#link-launcher"); button.disabled = true;
  const codeBox = $("#link-code"); codeBox.hidden = false; text(codeBox, "Starting secure link…");
  try {
    const response = await fetch("/api/store/link/start", { method: "POST", credentials: "same-origin", headers: { "Content-Type": "application/json" }, body: "{}" });
    const result = await response.json();
    if (!response.ok) throw new Error(result.error || "Could not start launcher link");
    codeBox.replaceChildren();
    const code = document.createElement("strong"); text(code, result.userCode);
    const hint = document.createElement("small"); text(hint, "Enter this code in the signed-in TGGClient launcher. Expires in 10 minutes.");
    codeBox.append(code, hint);
    clearInterval(linkPollTimer);
    linkPollTimer = window.setInterval(async () => {
      try {
        const poll = await fetch("/api/store/link/poll", { method: "POST", credentials: "same-origin", headers: { "Content-Type": "application/json" }, body: "{}", cache: "no-store" });
        const result = await poll.json();
        if (result.status === "approved") {
          clearInterval(linkPollTimer); codeBox.hidden = true; await loadAccount();
        } else if (result.status === "expired") {
          clearInterval(linkPollTimer); text(codeBox, "This code expired. Start a new launcher link."); button.disabled = false;
        }
      } catch { /* retry on next poll */ }
    }, 3000);
  } catch (error) {
    text(codeBox, error.message); button.disabled = false;
  }
}
async function signOut() {
  clearInterval(linkPollTimer);
  await fetch("/api/auth/logout", { method: "POST", credentials: "same-origin" }).catch(() => {});
  accountState = { signedIn: false }; $("#link-code").hidden = true; $("#link-launcher").disabled = false; await loadAccount();
}
async function loadCatalog() {
  try {
    const response = await api("catalog");
    const result = await response.json();
    if (!response.ok) throw new Error(result.error || "Could not load the collection");
    items = Array.isArray(result.items) ? result.items : [];
    const creatorRoute = location.pathname.match(/^\/store\/creator\/([A-Za-z0-9_.-]{1,40})\/?$/i);
    if (creatorRoute) {
      const page = await fetch(`/api/v1/creators/${encodeURIComponent(creatorRoute[1])}/`, { cache: "no-store" });
      const creatorData = await page.json();
      if (!page.ok) throw new Error(creatorData.error || "Creator not found");
      activeCreator = creatorData.creator;
      $("#creator-section").hidden = true;
      text($("#creator-heading"), activeCreator.display_name || activeCreator.handle);
      text($(".shop-toolbar h2"), "Creator cosmetics");
      text($(".shop-toolbar .section-label"), `CREATOR · ${activeCreator.handle}`);
    } else {
      activeCreator = null; $("#creator-section").hidden = false;
      text($(".shop-toolbar h2"), "Cosmetics"); text($(".shop-toolbar .section-label"), "THE COLLECTION");
      void loadCreators();
    }
    renderItems();
    showOwned();
    const itemPath = location.pathname.match(/^\/(?:store\/)?cosmetics\/([a-z0-9-]+)\/?$/i)?.[1];
    if (itemPath) {
      const selected = items.find((item) => item.slug === itemPath);
      if (selected) window.setTimeout(() => startPurchase(selected, accountState?.minecraft ? "online" : "offline"), 100);
    }
  } catch (error) {
    setStatus(`${error.message}. Configure the Netlify MongoDB and Store environment variables to enable this catalog.`, true);
  }
}
async function loadCreators() {
  const section = $("#creator-section"); const root = $("#creators"); root.replaceChildren();
  try {
    const response = await fetch("/api/v1/creators/", { cache: "no-store" });
    if (!response.ok) { section.hidden = true; return; }
    const result = await response.json();
    const creators = Array.isArray(result.creators) ? result.creators : [];
    section.hidden = creators.length === 0;
    for (const creator of creators) {
      const link = document.createElement("a"); link.className = "creator-card"; link.href = `/store/creator/${encodeURIComponent(creator.handle)}/`;
      const avatarUrl = escapeUrl(creator.avatar_url);
      if (avatarUrl) { const img = document.createElement("img"); img.src = avatarUrl; img.alt = ""; img.loading = "lazy"; img.referrerPolicy = "no-referrer"; link.append(img); }
      else { const avatar = document.createElement("span"); avatar.className = "creator-avatar"; avatar.textContent = "✦"; avatar.setAttribute("aria-hidden", "true"); link.append(avatar); }
      const copy = document.createElement("span"); const name = document.createElement("strong"); text(name, creator.display_name || creator.handle);
      const bio = document.createElement("small"); text(bio, creator.bio || `${creator.item_count || 0} cosmetics`); copy.append(name, bio); link.append(copy); root.append(link);
    }
  } catch { section.hidden = true; }
}
function renderItems() {
  const search = $("#search").value.trim().toLocaleLowerCase();
  const kind = $("#kind").value;
  const visible = items.filter((item) => (!activeCreator || item.creatorHandle?.toLowerCase() === activeCreator.handle.toLowerCase()) && (kind === "all" || item.kind === kind) && `${item.name} ${item.kind} ${item.description || ""}`.toLocaleLowerCase().includes(search));
  const grid = $("#items");
  grid.replaceChildren();
  for (const item of visible) grid.append(itemCard(item));
  setStatus(items.length ? `${visible.length} item${visible.length === 1 ? "" : "s"}` : "The collection is empty. Store admins can add products in the admin panel.");
}
function itemCard(item) {
  const article = document.createElement("article");
  article.className = "item-card";
  const art = document.createElement("div");
  art.className = "item-art";
  const imgUrl = escapeUrl(item.imageUrl);
  if (imgUrl) {
    const image = document.createElement("img");
    image.src = imgUrl; image.alt = `${item.name} preview`; image.loading = "lazy"; image.referrerPolicy = "no-referrer";
    image.addEventListener("error", () => { image.remove(); placeholder(art); }, { once: true });
    art.append(image);
  } else placeholder(art);
  const body = document.createElement("div");
  body.className = "item-body";
  const kind = document.createElement("div"); kind.className = "item-kind"; text(kind, item.kind);
  const title = document.createElement("h3"); text(title, item.name);
  const description = document.createElement("p"); text(description, item.description || "A TGGClient cosmetic, ready for your local collection.");
  const foot = document.createElement("div"); foot.className = "item-foot";
  const price = document.createElement("span"); price.className = "price"; text(price, money(item.priceInr));
  const owned = ownedIds().has(item.id);
  if (owned) {
    const pill = document.createElement("span"); pill.className = "owned-pill"; text(pill, "OWNED ON THIS DEVICE"); foot.append(price, pill);
  } else {
    const actions = document.createElement("div"); actions.className = "item-actions";
    const buy = document.createElement("button"); buy.type = "button"; buy.className = "button button-primary";
    text(buy, accountState?.minecraft ? "Buy for account" : "Buy offline");
    buy.addEventListener("click", () => startPurchase(item, accountState?.minecraft ? "online" : "offline"));
    actions.append(buy);
    if (accountState?.minecraft) {
      const offline = document.createElement("button"); offline.type = "button"; offline.className = "button button-quiet"; text(offline, "This device only");
      offline.addEventListener("click", () => startPurchase(item, "offline")); actions.append(offline);
    }
    foot.append(price, actions);
  }
  body.append(kind, title, description, foot); article.append(art, body); return article;
}
function placeholder(parent) {
  const glyph = document.createElement("span"); glyph.className = "item-placeholder"; glyph.setAttribute("aria-hidden", "true"); glyph.textContent = "✦"; parent.append(glyph);
}

async function startPurchase(item, accountType = "offline") {
  const dialog = $("#checkout");
  if (!dialog) return;
  activeOrder = null;
  pendingCheckout = { item, accountType };
  clearInterval(pollTimer);
  text($("#checkout-item"), `${item.name} · ${item.kind} · ${accountType === "online" ? `Minecraft ${accountState?.minecraft?.name || "account"}` : "saved only on this device"}`);
  $("#gift-fields").hidden = accountType !== "online";
  const query = new URLSearchParams(location.search);
  const rawGiftTo = query.get("to") || "";
  const hexGiftTo = rawGiftTo.replaceAll("-", "");
  $("#gift-to").value = accountType === "online" && query.get("for") === "gift" && /^[a-f0-9]{32}$/i.test(hexGiftTo) ? `${hexGiftTo.slice(0, 8)}-${hexGiftTo.slice(8, 12)}-${hexGiftTo.slice(12, 16)}-${hexGiftTo.slice(16, 20)}-${hexGiftTo.slice(20)}` : "";
  $("#gift-message").value = "";
  $("#checkout-initial").hidden = false; $("#checkout-step").hidden = true;
  $("#create-order").disabled = false; text($("#create-order"), "Continue to UPI");
  text($("#checkout-amount"), ""); text($("#checkout-reference"), ""); text($("#proof-status"), "");
  $("#qr").removeAttribute("src"); $("#proof-file").value = ""; $("#proof-form").hidden = true;
  dialog.showModal();
}
async function createCheckoutOrder() {
  if (!pendingCheckout) return;
  const button = $("#create-order"); button.disabled = true; text(button, "Creating order…");
  const { item, accountType } = pendingCheckout;
  try {
    const response = await api("orders", { method: "POST", headers: { "Content-Type": "application/json" }, body: JSON.stringify({
      productId: item.id, deviceId: deviceId(), accountType,
      giftTo: accountType === "online" ? $("#gift-to").value.trim() || null : null,
      giftMessage: accountType === "online" ? $("#gift-message").value.trim() : "",
    }) });
    const result = await response.json();
    if (!response.ok) throw new Error(result.error || "Could not start checkout");
    activeOrder = { orderId: result.orderId, reference: result.reference, itemId: item.id, itemName: item.name, accountType, gift: Boolean(result.gift), recipientName: result.recipientName || null };
    const saved = orders().filter((order) => order.reference !== result.reference);
    saved.unshift({ ...activeOrder, at: Date.now() });
    localStorage.setItem(ORDERS_KEY, JSON.stringify(saved.slice(0, 20)));
    $("#checkout-initial").hidden = true; $("#checkout-step").hidden = false;
    $("#qr").src = result.qrCode;
    text($("#checkout-amount"), money(result.amountInr)); text($("#checkout-reference"), result.reference);
    $("#proof-form").hidden = false; text($("#proof-status"), result.note);
    pendingCheckout = null;
    pollTimer = window.setInterval(() => void pollOrder().catch(() => {}), 12_000);
    showOwned();
  } catch (error) {
    text($("#checkout-amount"), error.message); button.disabled = false; text(button, "Try again");
  }
}
async function pollOrder() {
  if (!activeOrder) return;
  const params = new URLSearchParams({ orderId: activeOrder.orderId, deviceId: deviceId() });
  try {
    const response = await api(`orders?${params}`);
    const result = await response.json();
    if (!response.ok) throw new Error(result.error || "Could not check order");
    text($("#proof-status"), result.message || result.status);
    if (result.status === "approved") {
      if (activeOrder.accountType === "offline") {
        const ids = ownedIds(); ids.add(activeOrder.itemId); localStorage.setItem(OWNED_KEY, JSON.stringify([...ids]));
      } else {
        text($("#proof-status"), activeOrder.gift
          ? `Payment was manually confirmed and the gift was granted to ${activeOrder.recipientName || "the recipient"}'s Minecraft account.`
          : "Payment was manually confirmed and the item is now in your Minecraft account inventory. Refresh the launcher Store/wardrobe to sync.");
      }
      clearInterval(pollTimer); renderItems(); showOwned();
    } else if (result.status === "rejected" || result.status === "expired") {
      clearInterval(pollTimer); $("#proof-form").hidden = true;
    }
  } catch { /* status remains pending; retry on the next poll */ }
}
async function uploadProof(event) {
  event.preventDefault();
  if (!activeOrder) return;
  const file = $("#proof-file").files?.[0];
  if (!file || !["image/jpeg", "image/png", "image/webp"].includes(file.type) || file.size > 2 * 1024 * 1024) {
    text($("#proof-status"), "Choose a JPG, PNG or WebP payment screenshot under 2 MB."); return;
  }
  const button = $("#proof-form button"); button.disabled = true; text(button, "Uploading…");
  try {
    const base64 = await new Promise((resolve, reject) => {
      const reader = new FileReader(); reader.onerror = () => reject(new Error("Could not read the file"));
      reader.onload = () => resolve(String(reader.result).split(",")[1] || ""); reader.readAsDataURL(file);
    });
    const response = await api("proof", { method: "POST", headers: { "Content-Type": "application/json" }, body: JSON.stringify({ orderId: activeOrder.orderId, deviceId: deviceId(), contentType: file.type, base64 }) });
    const result = await response.json();
    if (!response.ok) throw new Error(result.error || "Upload failed");
    text($("#proof-status"), result.message); button.textContent = "Sent for review";
    button.disabled = true;
  } catch (error) {
    text($("#proof-status"), error.message); button.disabled = false; text(button, "Send for manual review");
  }
}
function showOwned() {
  const node = $("#owned");
  const owned = ownedIds();
  node.replaceChildren();
  const products = items.filter((item) => owned.has(item.id));
  text(node, products.length ? `This browser owns: ${products.map((p) => p.name).join(", ")}. No item or skin is shared with other players.` : "No locally approved items yet.");
}
async function lookupOrder(event) {
  event.preventDefault();
  const reference = new FormData(event.currentTarget).get("reference").toString().trim().toUpperCase();
  const match = orders().find((order) => order.reference === reference);
  if (!match) { text($("#owned"), "No matching order saved in this browser. Use the same device/browser used to place the order."); return; }
  activeOrder = match;
  pendingCheckout = null;
  $("#checkout").showModal();
  $("#checkout-initial").hidden = true; $("#checkout-step").hidden = false;
  text($("#checkout-item"), `${match.itemName} · ${match.accountType === "online" ? "Minecraft account" : "device-local"}`);
  text($("#checkout-amount"), "Checking order…");
  $("#proof-form").hidden = true;
  try { await pollOrder(); } catch (error) { text($("#proof-status"), error.message); }
  if (activeOrder) pollTimer = window.setInterval(() => void pollOrder().catch(() => {}), 12_000);
}

function adminHeaders(jsonBody = false) {
  return { ...(jsonBody ? { "Content-Type": "application/json" } : {}), Authorization: `Bearer ${adminToken}` };
}
async function adminFetch(url, options = {}) {
  const response = await api(url, { ...options, headers: { ...adminHeaders(options.method === "POST"), ...(options.headers || {}) } });
  const data = response.headers.get("content-type")?.includes("application/json") ? await response.json() : null;
  if (!response.ok) throw new Error(data?.error || "Admin request failed");
  return { response, data };
}
async function openAdmin(event) {
  event.preventDefault();
  adminToken = $("#admin-token").value.trim();
  if (adminToken.length < 32) return;
  sessionStorage.setItem("tgg-store-admin-token", adminToken);
  $("#admin-tools").hidden = false;
  await refreshQueue();
}
async function refreshQueue() {
  const root = $("#review-queue"); root.replaceChildren();
  try {
    const { data } = await adminFetch("admin?action=orders");
    if (!data.orders.length) { text(root, "No payment proofs are waiting for review."); return; }
    for (const order of data.orders) root.append(await reviewCard(order));
  } catch (error) { text(root, error.message); }
}
async function reviewCard(order) {
  const card = document.createElement("article"); card.className = "review-card";
  const detail = document.createElement("div");
  const title = document.createElement("h4"); text(title, `${order.reference} · ${money(order.amountInr)} · ${order.status}`);
  const item = document.createElement("p"); text(item, `${order.item?.name || "Item"} · ${order.accountType === "online" ? `Minecraft ${order.minecraftUuid || "account"}` : "offline device-only"}${order.gift ? ` · gift to ${order.recipientName || order.recipientUuid || "recipient"}` : ""}`);
  const date = document.createElement("p"); text(date, `Proof received: ${order.proofUploadedAt || "unknown"}`);
  const reviewActions = document.createElement("div"); reviewActions.className = "review-actions";
  if (order.status === "under_review") {
    const transactionRef = document.createElement("input");
    transactionRef.type = "text"; transactionRef.maxLength = 100; transactionRef.minLength = 4;
    transactionRef.autocomplete = "off"; transactionRef.placeholder = "Matched bank transaction reference (not screenshot text)";
    transactionRef.setAttribute("aria-label", "Matched bank transaction reference");
    const verifiedLabel = document.createElement("label"); verifiedLabel.className = "payment-verified";
    const verified = document.createElement("input"); verified.type = "checkbox";
    verifiedLabel.append(verified, document.createTextNode("I verified this settled transaction in the bank account."));
    const evidence = document.createElement("p"); text(evidence, "A payment screenshot is not evidence of settlement. Record only the transaction reference; do not enter bank credentials or account details.");
    reviewActions.append(transactionRef, verifiedLabel, evidence);
    for (const [decision, label] of [["approve", "Confirm bank payment"], ["reject", "Reject"]]) {
      const button = document.createElement("button"); button.className = `button ${decision === "approve" ? "button-primary" : "button-quiet"}`; button.type = "button"; text(button, label);
      button.addEventListener("click", async () => {
        const note = transactionRef.value.trim();
        if (decision === "approve" && (!verified.checked || note.length < 4)) {
          text(date, "Approval requires a matched bank transaction reference and the settlement confirmation checkbox."); return;
        }
        button.disabled = true;
        try {
          await adminFetch("admin", { method: "POST", body: JSON.stringify({ action: "review", orderId: order.id, decision, ...(decision === "approve" ? { note } : {}) }) });
          await refreshQueue();
        } catch (error) { text(date, error.message); button.disabled = false; }
      }); reviewActions.append(button);
    }
  }
  detail.append(title, item, date, reviewActions);
  if (order.proofFileId) {
    const image = document.createElement("img"); image.alt = `Payment proof for ${order.reference}`;
    try {
      const { response } = await adminFetch(`admin?action=proof&fileId=${encodeURIComponent(order.proofFileId)}`);
      image.src = URL.createObjectURL(await response.blob());
    } catch { image.alt = "Proof could not be loaded"; }
    card.append(detail, image);
  } else card.append(detail);
  return card;
}
async function saveJsonAdmin(event, action, field) {
  event.preventDefault();
  const form = event.currentTarget;
  const payloadText = new FormData(form).get(field).toString();
  try {
    const payload = JSON.parse(payloadText);
    const { data } = await adminFetch("admin", { method: "POST", body: JSON.stringify({ action, [action === "saveCreator" ? "creator" : action === "saveFeatured" ? "featured" : "reward"]: payload }) });
    text($("#admin-message"), data.creator ? `Saved creator ${data.creator.handle}` : data.code ? `Creator code: ${data.code}` : "Saved successfully.");
    form.reset();
    await loadCatalog();
  } catch (error) { text($("#admin-message"), error instanceof SyntaxError ? "Enter valid JSON." : error.message); }
}
async function newCreatorCode(event) {
  event.preventDefault();
  const handle = new FormData(event.currentTarget).get("handle").toString();
  try {
    const { data } = await adminFetch("admin", { method: "POST", body: JSON.stringify({ action: "newCreatorLinkCode", handle }) });
    text($("#admin-message"), `Creator code for ${handle}: ${data.code} (expires ${data.expiresAt}).`);
  } catch (error) { text($("#admin-message"), error.message); }
}
async function saveProduct(event) {
  event.preventDefault();
  const form = event.currentTarget;
  const data = new FormData(form);
  const product = Object.fromEntries(data.entries());
  product.priceInr = Number(product.priceInr);
  product.priceCoins = product.priceCoins === "" ? null : Number(product.priceCoins);
  product.active = data.has("active");
  const assetJson = String(product.assetJson || "").trim();
  delete product.assetJson;
  if (assetJson) {
    try { product.asset = JSON.parse(assetJson); }
    catch { window.alert("Launcher asset must be valid JSON."); return; }
  } else product.asset = null;
  try {
    await adminFetch("admin", { method: "POST", body: JSON.stringify({ action: "saveProduct", product }) });
    form.reset(); await loadCatalog();
  } catch (error) { window.alert(error.message); }
}

$("#year").textContent = String(new Date().getFullYear());
$("#search").addEventListener("input", renderItems);
$("#link-launcher").addEventListener("click", startLauncherLink);
$("#signout").addEventListener("click", signOut);
$("#kind").addEventListener("change", renderItems);
const requestedKind = new URLSearchParams(location.search).get("kind");
if ([...$("#kind").options].some((option) => option.value === requestedKind)) $("#kind").value = requestedKind;
$("#create-order").addEventListener("click", createCheckoutOrder);
$("#proof-form").addEventListener("submit", uploadProof);
$("#order-lookup").addEventListener("submit", lookupOrder);
$("#admin-auth").addEventListener("submit", openAdmin);
$("#product-form").addEventListener("submit", saveProduct);
$("#creator-form").addEventListener("submit", (event) => saveJsonAdmin(event, "saveCreator", "payload"));
$("#featured-form").addEventListener("submit", (event) => saveJsonAdmin(event, "saveFeatured", "payload"));
$("#reward-form").addEventListener("submit", (event) => saveJsonAdmin(event, "saveReward", "payload"));
$("#creator-code-form").addEventListener("submit", newCreatorCode);
$("#checkout").addEventListener("close", () => clearInterval(pollTimer));
if (adminToken) { $("#admin-token").value = adminToken; $("#admin-tools").hidden = false; void refreshQueue(); }
void loadAccount().then(loadCatalog);
