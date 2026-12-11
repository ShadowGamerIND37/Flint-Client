# Release process

How a TGGClient version goes from source to installed copies. The current public release workflow builds an unsigned
Windows installer and runtime jars; automatic self-updates are paused and labeled Coming Soon. The stable release stays a
draft until its assets are built and verified, then is published for manual installation.

```
source branch ──► CI: tests and build
version tag ──► draft release + Windows installer + runtime jars ──► verify ──► publish for manual installation

Future: signed updater assets and automatic update promotion, after the updater is re-enabled and its release path is verified.
```

## One-time setup

1. **Repositories.** See docs/GITHUB_REPOSITORIES.md (private `Flint-Client-Development`, public `Flint-Client`).
2. **Updater signing key (future use only).** It is not required for current releases; see docs/UPDATE_SYSTEM.md → Signing key (inactive).
3. **Environment `release`** in the private repository: **done on 2026-10-17.** Its deployment branches and tags are
   limited to `main` and `v*`, so its secrets never reach other branches or pull requests. Required reviewers aren't
   available for private repositories on this account's plan. If the plan changes, add yourself under Settings →
   Environments → `release` → Required reviewers. Until then, the safeguard is that only you can start these workflows
   (keep the repository free of other collaborators with write access).
4. **Updater secrets**: currently not required. The public Windows workflow deliberately does not read
   `TAURI_SIGNING_PRIVATE_KEY` or `TAURI_SIGNING_PRIVATE_KEY_PASSWORD`; self-updates are marked Coming Soon. Keep any
   existing private key secure for future use, but do not add it to GitHub for this release.
5. **Public repository settings**: the runtime-assets workflow uses public environment variables and the GitHub-provided
   token to upload runtime files. Windows installer publishing uses the workflow token and does not require updater keys.
6. **Online game services** (presence, Daily Rewards and short profile codes). The game runtime is built with Flint Backend's
   Supabase address and its **publishable (anon)** key, read from the build's environment by `game-runtime/flint-services.gradle`
   and written into each runtime jar as `assets/flintclient/flint-services.json`. These are public values limited by the
   database, never service-role secrets. Add them as **variables** in the `release` environment in both the private release
   repository and the public `ShadowGamerIND37/Flint-Client` repository (Settings → Environments → `release` → Add variable):
   - `FLINT_SUPABASE_URL`: `https://<project ref>.supabase.co`
   - `FLINT_SUPABASE_ANON_KEY`: Supabase → Project Settings → API Keys → the publishable (anon) key. The build refuses
     a secret / service-role key.

   For a local runtime build, set the same two in the shell before Gradle. Without them a local build remains possible,
   but presence, Daily Rewards and short profile codes are unavailable; published runtime assets are guarded against this.
   The corresponding Flint Backend migrations must be applied before release.

Apple notarization (optional, later): with an Apple Developer account, add `APPLE_CERTIFICATE`,
`APPLE_CERTIFICATE_PASSWORD`, `APPLE_SIGNING_IDENTITY`, `APPLE_API_ISSUER`, `APPLE_API_KEY` and the key file (see
Tauri's "macOS code signing" guide) to the `release` environment and to the macOS build step's `env:` in
`release.yml`. Until then, builds are ad-hoc signed and labelled as test builds.

## Each release

1. **Version.** Set the same version in `app/package.json` and `app/src-tauri/Cargo.toml`, update both lockfiles, and
   keep the latest release-notes entry in `app/src/data/releaseNotes.json` in sync. The unit tests check version consistency.
2. **Checks.** Push to the active source branch; CI must pass.
3. **Build.** Create a version tag and draft release only after the feature work and checks are complete. The current
   Windows workflow builds a normal NSIS installer and the runtime assets workflow attaches per-Minecraft jars plus a
   SHA-256 manifest. It does not create updater archives or `latest.json`.
4. **Verify.** Check the draft's installer, runtime jars and manifest; test the Windows installer on a real Windows PC.
   Windows publisher signing is separate and not yet configured.
5. **Publish.** Publish the draft only after required assets and smoke checks are verified. Players install the release
   manually; automatic updates remain Coming Soon.

The old signed-updater promotion process below is inactive until the updater is re-enabled.

## Future: stopping a bad update (inactive)

Delete the `latest.json` asset from the `updater-beta` release. Installed copies then quietly find nothing, and those
that already updated stay on that version (no downgrades). Fix the problem and release a newer version.

## Local release build

```sh
cd app
npm run release
```

Current builds do not produce updater archives. Output is under `app/src-tauri/target.noindex/release/bundle/`.

## Windows

The current workflow produces a normal unsigned NSIS installer only. Test it on a real PC before publishing. SmartScreen
may warn until separate Windows publisher signing is set up. Automatic in-place updates are disabled.

### Windows publisher signing (Azure Artifact Signing)

The updater key (`TAURI_SIGNING_PRIVATE_KEY`) only lets installed copies trust updates; it is not a Windows publisher
signature. A Microsoft Store/Partner Center developer account doesn't sign installers either. The release workflow
signs `flint-app.exe` and the installer with Azure Artifact Signing once these exist in the private repository
(Settings → Secrets and variables → Actions):

- Variables: `ARTIFACT_SIGNING_ENDPOINT` (the account's region endpoint, e.g. `https://eus.codesigning.azure.net`),
  `ARTIFACT_SIGNING_ACCOUNT`, `ARTIFACT_SIGNING_PROFILE` (the Public Trust certificate profile).
- Secrets in the `release` environment: `AZURE_TENANT_ID`, `AZURE_CLIENT_ID`, `AZURE_CLIENT_SECRET`, an app
  registration with the "Artifact Signing Certificate Profile Signer" role on the certificate profile.

Tauri signs before it writes the update signature, so updates keep verifying. "Check the publisher signature" fails the
release if signing is configured but the installer doesn't come out validly signed. Public Trust identity validation
is open to organizations in the US, Canada, EU, UK, Australia, New Zealand, Japan, South Korea, Singapore,
Switzerland, Norway and Israel, and to individuals in the US and Canada; elsewhere, use an OV certificate from a
commercial CA through `bundle.windows.signCommand` instead. Signed builds still build SmartScreen reputation over time.
