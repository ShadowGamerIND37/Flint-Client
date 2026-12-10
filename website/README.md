# TGGClient website

The website landing page, Store UI, and Netlify serverless API live in this directory. The Store uses MongoDB for catalog, orders, sessions, inventory, and private GridFS payment proofs; setup and safety requirements are in [`STORE_SETUP.md`](STORE_SETUP.md).

## Local checks and preview

```sh
cd website
npm ci
npm run check
npm run dev
```

The Node preview serves the static pages on `0.0.0.0:4173` (override with `PORT`/`HOST`). It deliberately responds `503` to Store API routes; it does not emulate Netlify Functions or connect to a database. Do not enter production credentials in a local shell. For isolated backend integration tests, use a dedicated non-production MongoDB and the documented Netlify-compatible environment.

## Netlify deployment

The repository-root `netlify.toml` sets `website/` as the build base, runs `npm run check`, publishes the website, and bundles `website/netlify/functions/`. It rewrites `/api/v1/*`, `/api/store/*`, Microsoft sign-in, launcher linking, Discord callback, and Store page aliases to the corresponding functions/pages. Ensure the Netlify site is connected to this repository and uses the checked-in configuration; do not override its base or publish directory in the dashboard.

Before enabling paid or account-linked features, follow [`STORE_SETUP.md`](STORE_SETUP.md): rotate the previously exposed MongoDB credential, configure server-only database/OAuth/admin variables, verify the merchant UPI details, initialize indexes, and test on a transaction-capable non-production database. The static local preview is not evidence that those services are configured.

## Downloads

- `/download/windows` resolves the latest stable `TGGClient_<version>_x64-setup.exe` release asset and redirects to GitHub; if GitHub cannot be reached, it falls back to the v1.0.9 installer.
- `/download` redirects to the latest GitHub release.

The landing-page changelog reads public stable release metadata from GitHub and falls back to the release history when unavailable. Artwork and font credits are listed in [`ASSET_SOURCES.md`](ASSET_SOURCES.md).
