# TGGClient runtime release assets

Each published `vX.Y.Z` GitHub release in `ShadowGamerIND37/Flint-Client` should carry:

- `tggclient-runtimes.json`, a schema-1 manifest containing the release version and each supported Minecraft line's exact jar filename, byte size and SHA-256;
- one Gradle-built `tggclient-runtime-<line>.jar` for every line listed in `app/src-tauri/src/runtime.rs`.

`.github/workflows/runtime-release-assets.yml` builds the release tag's Gradle runtimes and uploads the jars plus manifest to that same release. The job requires `FLINT_SUPABASE_URL` and `FLINT_SUPABASE_ANON_KEY` as **public variables** in the GitHub repository's `release` environment: the runtime embeds these publishable service settings, and without them it cannot provide presence or daily Merits. It refuses to publish unconfigured jars rather than silently shipping a non-working Daily Rewards screen. The workflow can also be manually dispatched with an existing release tag to rebuild and replace that release's runtime assets (including v1.0.8). `app/src-tauri/src/runtime.rs` requests only the manifest and the jar matching the profile's Minecraft line. It checks the manifest schema/version, fixed asset name, size and SHA-256 before saving to the app cache and installing it into that profile's `mods` folder. It never follows a manifest-supplied URL. The launcher falls back to its bundled copy if a release has no runtime assets yet or GitHub can't be reached, so existing releases and offline play remain usable.

To test the publisher locally from a checkout whose `app/package.json` version matches the release tag:

```sh
node app/scripts/runtime-release-assets.mjs 1.0.5
```

The output is written to ignored `app/src-tauri/target.noindex/runtime-release-assets/`. The release workflow uploads those files; don't commit the generated jars.
