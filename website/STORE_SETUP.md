# TGGClient Store — Netlify + MongoDB setup

## Current implementation scope

The Store website and serverless API are part of this Netlify site. MongoDB holds the product catalog, order state, manual review metadata, uploaded payment proof (GridFS), launcher challenge/session records, and account inventory. Proof images are private: there is no public proof URL and the review endpoint requires the server-side admin bearer secret.

The launcher production base is switched to `https://tgglauncher.netlify.app`, with a compatibility handler at `/api/v1/*`. The implementation includes Mojang `hasJoined` launcher sign-in, inventory/equipment, Merit purchases, creator/referral/featured/catalog routes, Discord rewards (when configured), Microsoft website OAuth, one-time launcher pairing, UPI/manual-review purchases, and online gifts. The v1 surface is still an initial replacement, not yet validated against every launcher feature or a live Atlas deployment. Treat this as in-progress and do not point production buyers at it until integration tests pass. UPI is the only direct payment method; each proof stays pending until a human verifies the settled bank transaction.

The checkout supports two explicit ownership scopes: Microsoft-signed-in + launcher-paired online Minecraft account, or this-device offline profile. Offline purchases never create an online entitlement and offline profile/skin data are not uploaded or shared. Online account identity is linked only after the launcher approves a one-time code using its separate Mojang-verified session. Do not enable paid checkout until OAuth is configured and you have a support contact and operating process for manual review/refunds.

A payment order has a random merchant reference, a server-set amount copied from the active product, `awaiting_payment` state, and a 30-minute payment window. Proof upload transitions the order to `under_review`, never `paid`. Only the authenticated admin can set it to `approved` after independently finding the matching settled bank transaction, or `rejected`. Approval is blocked unless the admin checks the settlement-confirmation box and records the matched transaction reference; the screenshot and any AI assistance are not payment evidence and cannot approve the order. For an online order, the human approval and server-side entitlement write commit together in a MongoDB transaction. For an offline order, approval only lets that browser save the item locally; clearing browser storage loses local entitlements.

## Netlify configuration

The repository root `netlify.toml` builds from `website/`, publishes the website files, bundles functions from `website/netlify/functions/`, and wires `/api/store/*` to the serverless functions.

Set these in Netlify Site configuration → Environment variables (all contexts you use):

- `MONGODB_URI`: a **newly rotated** Atlas database-user URI. The previously pasted credential should be treated as compromised and rotated/disabled first. Never put this in client code, commit it, or use a browser-exposed `VITE_`/`NEXT_PUBLIC_` variable.
- `MONGODB_DB`: database name, e.g. `tggclient`.
- `UPI_VPA`: confirm the merchant accepts the supplied `9733832815@fam` VPA.
- `UPI_PAYEE_NAME`: merchant name shown by the UPI app; verify with the merchant.
- `STORE_ADMIN_TOKEN`: a high-entropy random secret, at least 32 characters. Treat it as a password. Use a password manager, do not commit it, and revoke/replace it if exposed. The admin UI stores it only in session storage for the current tab/session.

Website sign-in uses Microsoft Entra authorization-code flow with PKCE and server-side ID-token signature/issuer/audience/nonce validation. Register an Entra application with the exact redirect URI `https://tgglauncher.netlify.app/api/auth/microsoft/callback`, enable the account types you intend to support, then configure `MICROSOFT_CLIENT_ID`, `MICROSOFT_CLIENT_SECRET`, `MICROSOFT_TENANT`, and `MICROSOFT_REDIRECT_URI` in Netlify. Keep the client secret server-side. Web sign-in is a Microsoft identity until explicitly linked to the Minecraft Java account that the launcher independently verifies with Mojang. The one-time link code expires after ten minutes; Microsoft and Minecraft identities are unique-linked one to one. Re-run the database setup endpoint after deploy to create these indexes.

Optional Discord community rewards require a Discord OAuth application and a bot in the target guild. Configure `DISCORD_CLIENT_ID`, `DISCORD_CLIENT_SECRET`, `DISCORD_BOT_TOKEN`, `DISCORD_GUILD_ID`, and, if used, `DISCORD_BOOSTER_ROLE_ID`, `DISCORD_INVITE_URL`, and `STORE_SITE_BASE_URL`. Register the exact redirect URI `https://tgglauncher.netlify.app/connect/discord/callback/`. The code requests only `identify`, uses PKCE, never stores the Discord access token, and checks membership/booster roles server-side with the bot token. Keep the bot token private and grant only the permissions required to read guild members.

Paid online checkout, gifts, Merit purchases, creator/referral, featured/catalog, profile, and rewards endpoints now have initial implementations, but the entire existing Store contract is not yet proven compatible end-to-end. Run the Rust ignored Store integration test against a Netlify-compatible local deployment and a test MongoDB before calling this production-ready.

Netlify builds from the `website` base directory, so its publish and function paths are relative to that base. Ensure the Netlify site is actually connected to this repository/root configuration; do not set a competing base or publish directory in the dashboard.

## One-time database initialization

After setting server environment variables and deploying, initialize safe indexes once:

```sh
curl -X POST 'https://tgglauncher.netlify.app/api/store/setup' \
  -H 'Authorization: Bearer <STORE_ADMIN_TOKEN>'
```

Use the token from a secure local shell or API client; do not paste it into chat or source control. The call is idempotent. It creates indexes for unique product slugs and order references, review queues, and 90-day order expiry. MongoDB Atlas must allow connections from Netlify Functions; use the provider's documented egress/network access policy for your plan rather than leaving the database open to all addresses where avoidable.

Add catalog items using Store → Store admin, with the same secret. Images should be HTTPS URLs or `/assets/...` files. Keep product price as integer INR rupees; the server takes the amount from MongoDB, never from the browser. `kind` must be one of cape, wings, headwear, aura, pet, shield, gloves, emote, other.

## Manual payment operations

1. Buyer creates an order; server stores a pending order and returns a UPI intent QR with exact INR amount and merchant reference.
2. Buyer pays, then uploads a JPG, PNG, or WebP image up to 2 MiB. The image is stored privately in MongoDB GridFS and the order becomes `under_review`.
3. A human checks the merchant bank/UPI account for the settled transaction, exact amount, and matching order reference. Do not rely on a screenshot, payer display name, OCR, or AI result.
4. In Store admin, `Confirm bank payment` records human approval; rejection is also available. The endpoint uses an atomic state transition and cannot approve an order without an uploaded proof and `under_review` state. It cannot auto-approve.
5. Orders expire after 90 days and the scheduled daily `store-cleanup` function deletes older proof files through GridFS (including chunks). Establish and publish a support/refund/retention policy before launch. Proofs are private but still personal financial data; limit admin access and the MongoDB account's privileges.

The website has an HTML admin interface; keep Netlify function logs free of tokens, URIs, payment screenshots, and payer personal data.

Microsoft/Minecraft identity pairing, Store Merit checkout, first-launch entitlement grants, and online payment fulfillment use MongoDB transactions. Use a replica-set or sharded MongoDB deployment that supports multi-document transactions; a standalone MongoDB server will fail these flows. Verify transaction support and the network allowlist from Netlify before opening checkout.

## Local checks

From `website/`: `npm install` and `npm run check`. Set `MONGODB_URI` only in a local untracked `.env`/shell if you intentionally test against a non-production database. Netlify's production environment is not emulated by the simple local static server.
