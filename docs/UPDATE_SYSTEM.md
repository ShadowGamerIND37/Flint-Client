# Update system

TGGClient updates itself with Tauri's official updater (`tauri-plugin-updater` 2.14, `tauri-plugin-process` 2.4).
Every update is signed with the release signing key and checked against the public key built into the app before anything
is installed. This document describes how it works, what was tested, and its limits.

## How it works

1. **Check.** About 4 seconds after start-up, then every 6 hours, the launcher checks the configured Tauri updater
   endpoint in the background (15-second timeout). A quiet network failure never blocks launch or replaces a good
   status; it is retried with backoff. Settings → General → About → "Check for updates" also checks on demand.
2. **No update.** A successful check with no newer version records "You're up to date" in Settings → About.
3. **Automatic update.** When a newer version is offered, the launcher immediately downloads it and shows real progress
   from the updater's byte events. Tauri verifies the signature against the public key compiled into the app; a bad or
   incomplete download is rejected.
4. **Safe install.** Once verified, the launcher installs and restarts itself automatically as soon as no Minecraft
   game launched by TGGClient is starting or running. If a game is active, the download waits ready and installation
   resumes automatically after the game closes. The game is never interrupted. Profiles, worlds, accounts and settings
   are not touched.
5. **Recovery.** Failed downloads or installs show a short error and a Retry action. Check failures are retried quietly;
   a manual check reports "You're up to date", the available version, or a short error.

| State | Top bar | Settings → About |
|---|---|---|
| Up to date | nothing | "You're up to date" (after any successful check) |
| Checking (manual) | nothing | "Checking…" |
| Downloading | spinner and real percentage | "Downloading TGGClient x.y.z" |
| Waiting for Minecraft to close | ready update chip | update version and wait message |
| Installing | spinner | install/restart message |
| Failed check (manual) | nothing | the error |
| Failed download or install | **Update failed** (red) with Retry | nothing |

**Why v1.0.11 could not update:** release v1.0.12's `latest.json` has an empty `platforms` object. The check therefore
has no Windows package to offer, and automatic download/install can never start. This is a release-pipeline issue, not a
button or polling issue. The Windows workflow requires the updater signing secrets on version tags, produces the signed NSIS installer and its
signature, and refuses to publish a no-platform manifest. Tauri v2's updater installs this signed installer directly;
`.nsis.zip` is only for its legacy v1-compatible updater format, which this app does not use. If either secret is absent,
the tagged build fails before publishing updater assets; configure the secrets in the public repository's `release`
environment first.
Do not weaken signature verification to work around missing release assets.

### Safety properties

- **Signed updates only.** The app contains only the *public* key (minisign key ID `EE44136DEFE21C45`). Each update file
  needs a signature from the matching private key, which never leaves the release machine or the restricted GitHub
  environment.
- **Signed version.** `requireSignedVersion` is on: each signature records the version it was made for, so an older
  (validly signed) build can't be offered as a newer version.
- **No downgrades.** Only a strictly newer version is offered (`allowDowngrades` is off).
- **HTTPS only.** Release builds refuse a plain-HTTP update address. Local tests pass a test-only override on the build
  command line; it is never in `tauri.conf.json` (a unit test checks this).
- **Only built platforms.** `latest.json` lists only platforms explicitly supplied with a signed artifact
  (`app/scripts/updater-manifest.mjs` refuses a missing signature file or a non-HTTPS URL).
- **No unsigned fallback.** If a published release has no signed artifact for the current platform, the launcher keeps
  running and does not install anything. The v1.0.10 manifest intentionally lists no platforms.

## Files

| File | Role |
|---|---|
| `app/src/lib/updater.ts` | Shared update state, checks, download with progress, install and restart, error messages |
| `app/src/features/shell/UpdateButton.tsx` | The top-bar chip and its panel |
| `app/src/features/pages/SettingsPage.tsx` (`AboutVersion`) | Manual check in Settings |
| `app/src/styles/shell.css` (`.update-*`) | Styling (TGG Client charcoal and orange, same chip shape as Downloads) |
| `app/src-tauri/tauri.conf.json` → `plugins.updater` | Public key, update address, `requireSignedVersion`; `bundle.createUpdaterArtifacts` |
| `app/src-tauri/src/lib.rs` | Registers the updater and process plugins |
| `app/src-tauri/capabilities/default.json` | `updater:default`, `process:allow-restart` |
| `app/scripts/updater-manifest.mjs` | Writes `latest.json` from the signed build outputs |
| `app/scripts/release-build.mjs` | Release build; produces signed updater installers when the key is present |
| `.github/workflows/windows-beta.yml` | Builds Windows release artifacts; version tags require the updater key and publish the signed NSIS installer, its signature and a non-empty manifest |

## The update manifest (`latest.json`)

```json
{
  "version": "0.5.1",
  "notes": "Title\nSummary\n• point",
  "pub_date": "2026-10-20T12:00:00Z",
  "platforms": {
    "darwin-aarch64": {
      "url": "https://github.com/IconicDemon/Flint-Client/releases/download/v0.5.1/Flint_Client_0.5.1_aarch64.app.tar.gz",
      "signature": "<contents of the .sig file the build wrote>"
    }
  }
}
```

Platform keys: `darwin-aarch64` (Apple silicon), `darwin-x86_64` (Intel Mac, not built yet), `windows-x86_64` (NSIS
installer `…_x64-setup.exe`, not verified yet).

## TGG Client updater signing key

The updater signing keypair is generated by the release owner; the private key file and chosen password must remain in
that owner's secure storage and must never be committed. The matching public key is embedded in `app/src-tauri/tauri.conf.json`.
For Windows release builds, add the private key contents and its password as GitHub environment secrets
`TAURI_SIGNING_PRIVATE_KEY` and `TAURI_SIGNING_PRIVATE_KEY_PASSWORD` under `ShadowGamerIND37/Flint-Client` → Settings →
Environments → `release`. GitHub will not show a secret's value again after saving it, so keep a separate secure backup.
Never paste either secret into chat, an issue, source, or a workflow log.

Version 1.0.14 was published without the updater. The first build using the newly configured key must be installed manually;
properly signed newer releases can then update automatically. If the key is lost, users must manually install a build
containing its replacement public key before automatic updates can resume.

Updater signing is separate from Windows publisher signing and Apple code signing/notarization.

## Test results (2026-10-17, macOS 27, Apple silicon)

Two builds of the real launcher from this source were signed with the previous release key: 0.5.0 and 0.5.1 (the same code; 0.5.1
only by a build-time version override). Both pointed at a local test server through the test-only command-line override.

### In the app (isolated copy, own data folder; the owner's installed launcher and account untouched)

| Check | Result |
|---|---|
| 0.5.0 finds 0.5.1 a few seconds after start-up; Update chip beside the account | PASS |
| Panel shows version, notes, "Signature verified" | PASS |
| Download progress is real (12% → 25% → 37% …, "2.0 MB of 15.6 MB") | PASS |
| "Restart to update" installs and relaunches; app bundle now 0.5.1; signature valid | PASS |
| Relaunched app shows 0.5.1 and offers no update | PASS |
| Data folder byte-identical before and after (checksums) | PASS |
| Settings → Check for updates → "You're up to date" | PASS |
| Corrupted download → "didn't pass the signature check", app stays 0.5.0, Retry shown | PASS |

### Windowless (`tauri-plugin-updater` 2.14 on Tauri's mock runtime, same plugin code as the app)

| Case | Result |
|---|---|
| Same version offered → no update | PASS |
| Older version offered (0.6.0 installed, 0.5.1 offered) → ignored | PASS |
| Update downloaded in 47 chunks with Content-Length, signature verified | PASS |
| Corrupted archive (bytes flipped) → rejected | PASS |
| Connection cut halfway → rejected | PASS |
| Signature of another file → rejected | PASS |
| Signed with a different key → rejected | PASS |
| Older signed build announced as newer → rejected ("signed for version 0.5.0") | PASS |
| Archive missing (404) → rejected | PASS |
| Offline / nothing listening → check fails (quiet in the launcher) | PASS |
| Server error 503, manifest 404, manifest not JSON → check fails | PASS |
| Server never answers → check fails after the timeout | PASS |
| Manifest without this platform (Windows only) → "no update for this computer" | PASS |
| Intel Mac (`darwin-x86_64`) against an Apple-silicon-only manifest → no update | PASS |
| Plain-HTTP address in a release configuration → refused | PASS |
| Install replaces the app bundle (0.5.0 → 0.5.1) | PASS |

Each failure's exact message is mapped to a short, URL-free text in `friendlyError` and checked in
`app/src/lib/updater.test.ts`. The install gate (`canInstallNow`) is unit-tested: no install while a game is
starting or running.

### Not yet verified

- **Minecraft running during an update, in the app**: covered by the unit test and the disabled button; not yet
  exercised with a real game open.
- **Retry and interrupted download in the app UI**: verified in the windowless harness; in the app only the corrupted
  case was clicked through (testing stopped at the owner's request to avoid windows).
- **Windows**: nothing on Windows is verified. Windows uses the NSIS installer in passive mode.
- **The real GitHub address**: the release workflows have not run yet; the first real update will be 0.5.1.

## Limits

- **macOS signing.** Builds are ad-hoc signed and not notarized. Gatekeeper blocks the first launch of a downloaded DMG
  (right-click → Open, or System Settings → Privacy & Security → Open Anyway). Updates installed by the updater are not
  quarantined, so they open normally. Because an ad-hoc build's identity is its code hash, macOS may ask once for
  Keychain access to the saved account after each update. A Developer ID certificate removes both.
- **Games started outside TGG Client** aren't detected, so they don't hold back the install button.
- **Install location.** If the app sits where the user can't write (installed by another admin account), macOS asks for
  an administrator password during install.
- **Prerelease labels.** Use plain versions (0.5.1, 0.6.0). The channel check in `promote-update.yml` uses `sort -V`,
  which orders prerelease labels differently from semantic versioning.
