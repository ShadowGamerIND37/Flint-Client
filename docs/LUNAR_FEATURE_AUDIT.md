# Lunar feature parity audit (first pass)

Reference checked: `origin/main:Lunar-Client-Reversal-main`, especially `src/main/resources/assets/conversion/V0toV1/features.json`, the shipped profile `mods.json` files, `src/main/java/com/moonsworth/lunar/client/framework/feature/`, `src/main/java/com/moonsworth/lunar/client/replay/`, and `NOTICE.md`.

This is a feature comparison, not a source-code import plan. The feature conversion file contains IDs for both user-facing modules and child settings, while many Lunar implementations are only present in bundled binaries or are tied to Lunar's 1.8.9 services. Its `NOTICE.md` identifies Lunar code, art, and textures as Moonsworth property. TGG Client should implement independent, compatible behavior and use only redistributable/original assets.

## Already represented in TGG Client's Right Shift module catalog

The main cross-client categories are substantially covered: HUD counters and readouts; CPS, keystrokes, crosshair and combat feedback; movement toggles, zoom and camera settings; chat, scoreboard, titles, tab and name/privacy controls; waypoint, minimap and world-map tools; time/weather/fog, particles, item and skin visuals; inventory, tooltips, sound controls, screenshots and replay/Recap. TGG Client has additional modules beyond these, including a full HUD editor, profiles, cosmetics, friends, server discovery, and a local clips library.

Lunar's Quick Play feature existed in TGG Client at the title screen, but it was not reachable from Right Shift. This pass adds a Right Shift **Quick Play** tab backed by the same saved pins, so it does not create a second server list.

TGG Client's screenshot system is local-first: F2 captures stay in the Minecraft screenshots folder, the gallery is reachable from the title and pause screens, and screenshots can be previewed, opened, or revealed in the file browser. The gallery now refreshes on demand, includes the mod's optional JPEG captures as well as PNGs, ignores symlinked files, and rejects invalid or oversized images before native decoding. This is an independent TGG Client UI, not a copy of Lunar's artwork or implementation. Panorama Maker remains a separate feature gap.

## Confirmed candidate gaps for independent follow-up

| Lunar catalog capability | TGG Client status | Notes |
|---|---|---|
| WorldEdit CUI | Missing | A useful build-mode selection overlay; needs a clean plugin-message parser and geometry renderer before it belongs in the menu. |
| Mumble Link | Missing | External positional-voice integration; requires a platform-safe implementation and opt-in settings. |
| Panorama Maker | Missing | A separate six-view capture/stitch workflow, not the same as ordinary screenshots. |
| Hypixel SkyBlock fishing, tracker, dungeon helpers | Partial / server-specific | TGG Client has general Hypixel helpers and inventory tools; each helper needs a protocol/data compatibility check and an explicit setting rather than importing Lunar-only backend assumptions. |

## Not a direct port target

- Staff Xray is an anti-cheat evasion feature and will not be added.
- Spark / FPS debug hooks are developer diagnostics, not a player-facing Right Shift feature.
- ReplayMod is a third-party project in Lunar's bundle. TGG Client already has its own Recap clip recorder/player and POV reconstruction; integrating another replay engine is a separate compatibility decision, not a wholesale source copy.
- Lunar launcher/backend features and proprietary assets are not client-side mod features that can simply be surfaced in Right Shift.

## Cosmetics inventory (source and assets)

The cosmetics-specific part of the deobfuscated source contains rendering/model support, category/settings compatibility, cosmetic emote/morph code, GeckoLib-style animation utilities, skin overlays, and related rendering context. The visible metadata catalog `libs/lunar-assets/textures/assets/lunar/cosmetics.json` has 5,582 entries in this checkout; the separate definition indexes have 170 hat entries, 104 bodywear entries, 5 morph mappings, and 10 shader-texture references. These are reference data, not 5,582 redistributable models: catalog entries point at `lunar:cosmetics/...` resources which are not included as a complete cosmetic asset pack here.

The checked `libs/lunar-assets/textures/assets/lunar/cosmetics/` resource subtree contains only compatibility/Molang/index metadata (8 files total), not the model and texture collection needed to render those cosmetics. The broader tree includes Lunar-owned textures and other third-party material, so absence from that one subtree is not permission to reuse similar assets elsewhere. `NOTICE.md` explicitly says Lunar code, assets, textures and language files remain Moonsworth property and are not covered by the repository GPL. Do not copy the cosmetic catalog wholesale into TGG Client or imply its entries are free to redistribute.

TGG Client's existing wardrobe/model stack independently supports capes (including animated), wings, hats/headwear, auras, pets, shields, gloves, emotes, outfits, skins and badges. It already has geometry/texture/animation loading, verified file hashes and size limits, a shared cache, an emote wheel, previews, pet previews, cape animation, and a developer local-model loader. This is useful infrastructure, but it does **not** establish that an ordinary TGG Client player has a ready-to-wear free cosmetic collection: current owned/equip paths are largely launcher/account-backed, and the local model loader is gated by `-Dtggclient.cosmetics.dev=FOLDER`. `CosmeticShelf.storeCosmeticsEnabled()` also returns `false`; don't re-enable a retired remote Store just to manufacture a free catalog.

This pass adds a TGG Client-owned, offline starter collection and local equip persistence for the 3D model kinds: original Wings, Hats, Auras, Pets, Shields, Gloves and Bodywear assets appear as free owned items. User packs can be added under the game directory's `tggclient/cosmetics/`; local model files are confined to that folder, and local loadouts are not sent to the Store. See `docs/FREE_COSMETICS.md`.

This is a practical first collection, not all 5,582 Lunar catalog entries or complete parity. The reference tree lacks a redistributable complete model/texture pack, so TGG Client must not copy those entries/assets wholesale. Local capes and emote-wheel equipment, additional original assets, compatibility rules, and morph-like effects remain follow-ups; the existing TGG Client account-backed cosmetics still work separately.

This audit is a working parity list, not a claim that every implementation detail in the deobfuscated tree has been inspected or ported. Add a row only after matching the catalog item to a working TGG Client capability or a concrete implementation plan.
