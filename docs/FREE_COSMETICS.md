# TGG Client's free local cosmetics

TGG Client includes an original, no-purchase starter set of 3D cosmetics: Aurora Wings, Sky Crown, Mint Aura, Cloud Pet, Prism Shield, Solar Gloves and Traveller Bodywear. These assets were made for TGG Client, are not copied from Lunar Client, and are dedicated under CC0 1.0; see `game-runtime/src/client/resources/META-INF/licenses/CC0-1.0-TGG-Client-Free-Cosmetics.txt`. They are installed on first cosmetics initialization under `<game directory>/tggclient/cosmetics/`; existing files there are never overwritten.

Open the **Cosmetics** window, choose the corresponding category in **Owned cosmetics**, select a starter item and press **Equip**. Local choices work offline, persist in `config/tgglauncher/free-cosmetics.json`, and do not contact the Store or transmit a cosmetic selection to other players. Like TGG Client's other 3D cosmetics, they render locally. Turning off the game's **Show cosmetics** setting hides them.

## Add a local model pack

Each direct child folder of `<game directory>/tggclient/cosmetics/` can be one pack. TGG Client reads this folder when its cosmetics renderer starts; restart the game after adding or editing packs:

```text
my-pack/
  item.json              {"kind":"wings", "texture_frames":1, "frame_ms":100}
  geometry.json          Bedrock geometry, format 1.12+
  texture.png            RGBA texture; animated packs use a vertical strip of frames
  animation.json         optional Bedrock animation data
```

The local wardrobe currently exposes wearable 3D kinds: `wings`, `headwear`, `bodywear`, `aura`, `pet`, `shield` and `gloves`. A wearable needs its geometry and texture; a vertical strip can animate its texture. The low-level pack parser also understands Bedrock emote animation files, but local emote-wheel equip is not wired into the wardrobe yet. The loader enforces the same geometry, texture and frame limits as TGG Client's Store-backed renderer. Local `file:` reads are confined to the cosmetic pack folder. For the exact model format and attachment anchors, see `DevCosmetics.java` and `CosmeticGeometry.java`.

Local packs and local equip choices stay on this computer. They are not synced to friends or multiplayer servers, and this feature does not import Lunar's proprietary models, textures, or code. The current starter pack covers TGG Client's 3D model categories; local cape and emote-wheel equipping are not part of this initial implementation.
