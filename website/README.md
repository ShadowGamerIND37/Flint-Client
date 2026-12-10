# TGGClient website

A dependency-free, responsive landing and download site for the TGGClient launcher. Windows download buttons resolve the latest stable `TGGClient_<version>_x64-setup.exe` from GitHub Releases and send visitors directly to GitHub.

## Run locally

```sh
cd website
npm run dev
```

The server binds to `0.0.0.0:4173` by default. Set `PORT` or `HOST` to change it. It uses only Node.js built-ins and serves the folder as static files.

## Verify

```sh
npm run check
```

## Deploy to Netlify

`../netlify.toml` configures the repository root for Netlify. Connect this GitHub repository to Netlify and leave the base directory blank; Netlify will run the validation command, publish `website/`, and deploy the function in `netlify/functions/`. There are no environment variables or API tokens to configure.

- `/download/windows` resolves the latest stable installer on the server and redirects to its GitHub asset. If GitHub is unavailable, it falls back to the v1.0.7 installer.
- `/download` redirects to the latest GitHub release page.
- `website/404.html` and `website/_headers` provide a branded not-found page and basic security/cache headers.

The browser also refreshes the displayed release version and download URL from GitHub's public Releases API. The Changelog section loads recent stable release notes from that API, with search and progressive loading; if the API is unavailable, the site links visitors to the complete GitHub release history. For local preview, the built-in Node server implements the same download route.

The site is plain static HTML, CSS, JavaScript and assets apart from the single small Netlify Function. The installer asset must follow `TGGClient_<major>.<minor>.<patch>_x64-setup.exe` for automatic discovery.

The launcher window in the hero is an interface illustration, not a screenshot of a particular build. Artwork and font credits are listed in `ASSET_SOURCES.md`.
