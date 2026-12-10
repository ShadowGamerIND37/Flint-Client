// Mojang/Minecraft.net release and update artwork used for the Home background.
import official1_8_9 from "../assets/wallpapers/official/1_8_9.jpg";
import official1_19 from "../assets/wallpapers/official/1_19_wild_update.jpg";
import official1_21_1 from "../assets/wallpapers/official/1_21_1.jpg";
import official1_21_10 from "../assets/wallpapers/official/1_21_10.jpg";
import official1_21_11 from "../assets/wallpapers/official/1_21_11.jpg";
import official26_1 from "../assets/wallpapers/official/26_1.jpg";
import official26_2 from "../assets/wallpapers/official/26_2.jpg";
import official26_3 from "../assets/wallpapers/official/26_3.jpg";
import custom26_4 from "../assets/wallpapers/custom/26_4.jpg";
import t1_8_9 from "../assets/wallpapers/thumbs/1_8_9.jpg";
import t1_21_1 from "../assets/wallpapers/thumbs/1_21_1.jpg";
import t1_21_10 from "../assets/wallpapers/thumbs/1_21_10.jpg";
import t1_21_11 from "../assets/wallpapers/thumbs/1_21_11.jpg";
import t26_1_1 from "../assets/wallpapers/thumbs/26_1_1.jpg";
import t26_2 from "../assets/wallpapers/thumbs/26_2.jpg";
import t26_3 from "../assets/wallpapers/thumbs/26_3.jpg";
import custom26_4Thumb from "../assets/wallpapers/thumbs/26_4.jpg";
// Portrait crops for the Profiles carousel, sized for its largest card (300×420 CSS px) at 2× density.
import c1_8_9 from "../assets/wallpapers/cards/1_8_9.jpg";
import c1_19 from "../assets/wallpapers/cards/1_19.jpg";
import c1_21_1 from "../assets/wallpapers/cards/1_21_1.jpg";
import c1_21_10 from "../assets/wallpapers/cards/1_21_10.jpg";
import c1_21_11 from "../assets/wallpapers/cards/1_21_11.jpg";
import c26_1_1 from "../assets/wallpapers/cards/26_1_1.jpg";
import c26_2 from "../assets/wallpapers/cards/26_2.jpg";
import c26_3 from "../assets/wallpapers/cards/26_3.jpg";
import custom26_4Card from "../assets/wallpapers/cards/26_4.jpg";
import { t } from "./i18n";

export type VersionMeta = {
  id: string;
  drop?: string;
  java: number;
  wallpaper: string;
  thumb: string;
  /** Portrait card art (600×840) for the Profiles carousel. */
  card: string;
  fabric: boolean;
  note?: string;
};

export const VERSIONS: VersionMeta[] = [
  // User-supplied 26.4 banner, used as the release art across Home, version thumbnails, and profile cards.
  { id: "26.4", java: 25, wallpaper: custom26_4, thumb: custom26_4Thumb, card: custom26_4Card, fabric: true },
  { id: "26.3", java: 25, wallpaper: official26_3, thumb: t26_3, card: c26_3, fabric: true },
  { id: "26.2", java: 25, wallpaper: official26_2, thumb: t26_2, card: c26_2, fabric: true },
  { id: "26.1.2", java: 25, wallpaper: official26_1, thumb: t26_2, card: c26_2, fabric: true },
  { id: "26.1.1", java: 25, wallpaper: official26_1, thumb: t26_1_1, card: c26_1_1, fabric: true },
  { id: "26.1", java: 25, wallpaper: official26_1, thumb: t26_2, card: c26_2, fabric: true },
  { id: "1.21.11", drop: "Mounts of Mayhem", java: 21, wallpaper: official1_21_11, thumb: t1_21_11, card: c1_21_11, fabric: true },
  { id: "1.21.10", drop: "The Copper Age", java: 21, wallpaper: official1_21_10, thumb: t1_21_10, card: c1_21_10, fabric: true },
  { id: "1.21.1", drop: "Tricky Trials", java: 21, wallpaper: official1_21_1, thumb: t1_21_1, card: c1_21_1, fabric: true },
  { id: "1.19.2", drop: "The Wild Update", java: 17, wallpaper: official1_19, thumb: t26_1_1, card: c1_19, fabric: true },
  { id: "1.19", drop: "The Wild Update", java: 17, wallpaper: official1_19, thumb: t26_1_1, card: c1_19, fabric: true },
  {
    id: "1.8.9",
    drop: "Bountiful Update",
    java: 8,
    wallpaper: official1_8_9,
    thumb: t1_8_9,
    card: c1_8_9,
    fabric: true,
    // Read when shown, so it's in the interface language of that moment.
    get note() {
      return t("versions.notes.ornitheFabric");
    },
  },
];

function javaFor(id: string): number {
  const [major, minor = 0, patch = 0] = id.split(".").map((n) => parseInt(n, 10) || 0);
  if (major >= 26) return 25;
  if (major !== 1) return 21;
  if (minor > 20 || (minor === 20 && patch >= 5)) return 21;
  if (minor >= 18) return 17;
  if (minor === 17) return 16;
  return 8;
}

/** Wallpapers come only from the explicit mapping; anything else (and Home with no profile) uses the newest version art. */
export const versionMeta = (id: string): VersionMeta =>
  VERSIONS.find((v) => v.id === id) ?? { id, java: javaFor(id), wallpaper: official26_3, thumb: t26_3, card: c26_3, fabric: true };

export const loaderLabel = (loader: string) => (loader === "fabric" ? "Fabric" : "Vanilla");

/**
 * Java 8 versions use Mojang's Intel-only runtime and LWJGL 2 natives, so they can't run natively on
 * Apple silicon. The backend refuses them too; this is only for explaining it up front.
 */
export function platformBlock(id: string, info: { platform: string; arch: string }): string | null {
  if (info.platform === "macos" && info.arch === "aarch64" && versionMeta(id).java === 8) {
    return t("versions.appleSilicon", { version: id });
  }
  return null;
}

export const defaultProfileName = (id: string) => versionMeta(id).drop ?? `Minecraft ${id}`;
