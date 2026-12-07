# TGGClient

**A community rebrand of the Flint Client launcher and in-game client for Minecraft: Java Edition.**

TGGClient is built from this repository. It installs Minecraft and Fabric, manages profiles, and provides an in-game client.
This fork currently retains upstream technical identifiers and service integrations for compatibility; it is not an official
Flint Client build, and its Store, Friends, AI, and update services are not operated by TGGClient.

## Build downloads

There is no published TGGClient release yet. For a Windows test installer, use the
[Windows beta build workflow](https://github.com/ShadowGamerIND37/Flint-Client/actions/workflows/windows-beta.yml).
After a successful run, download the `tggclient-windows-beta` artifact from the run summary. Test builds are unsigned and may
show a Windows SmartScreen warning. If the build has no launch-attestation key, TGGClient-specific in-game features are disabled by
the runtime's integrity check.

## Features

**Launcher**
- Microsoft sign-in and multiple Minecraft accounts.
- Separate profiles for Minecraft versions, with mods, resource packs, shader packs, worlds and memory settings.
- Modrinth content management, profile imports, and skin and cape previews.

**In game**
- The Right Shift menu, HUD modules, settings and a HUD editor.
- Performance tools and quality-of-life features across supported Minecraft versions.

**Supported Minecraft versions:** 26.3, 26.2, 26.1.x, 1.21.11, 1.21.10, 1.21.1 and 1.8.9.

## Repository

```text
app/            The desktop launcher (Tauri 2: a Rust core and a React interface)
game-runtime/   The Fabric runtime that runs inside Minecraft
docs/            Architecture, multi-version support, update and release notes
```

## Building from source

See [BUILDING.md](BUILDING.md). In short: Java 25, Node 22 and Rust stable, then:

```sh
cd game-runtime && ./gradlew build
cd ../app && npm ci && npm run tauri dev
```

## Contributing and security

- [CONTRIBUTING.md](CONTRIBUTING.md): how to report bugs and propose changes.
- [SECURITY.md](SECURITY.md): how to report a vulnerability privately.

## Licence and attribution

The source code is GPL-3.0-only; see [LICENSE](LICENSE) and [THIRD_PARTY_NOTICES.md](THIRD_PARTY_NOTICES.md).
TGGClient is a community rebrand and is not affiliated with Mojang or Microsoft. Minecraft is a trademark of Mojang Synergies AB;
you need to own Minecraft: Java Edition to play. This repository does not include Minecraft game files.

Some technical identifiers, data-folder paths, service hostnames, protocol names, and legacy assets retain their upstream
Flint identifiers so existing profiles, integrations and migrations continue to work. Replace those deliberately before
publishing a fully independent fork; changing them blindly can break sign-in, profiles, and updates.
