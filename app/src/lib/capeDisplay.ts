import type { CapeAnimation } from "./capeAnimation";

export type PlayableAnimation<S> = { manifest: CapeAnimation; strips: S[] };
export type ShownCape<S> =
  | { source: "none" }
  | { source: "minecraft"; url: string }
  | { source: "local"; url: string; animation: PlayableAnimation<S> | null };
export type DisplayedCape<S = ImageBitmap> = ShownCape<S> & { pending: boolean };
export type Settled<S> = { uuid: string; cape: ShownCape<S> };

export const NO_CAPE: ShownCape<never> = Object.freeze({ source: "none" });

export function sameCape<S>(a: ShownCape<S> | null | undefined, b: ShownCape<S> | null | undefined): boolean {
  if (!a || !b || a.source !== b.source) return false;
  if (a.source === "none") return true;
  if (a.source === "minecraft") return a.url === (b as typeof a).url;
  const other = b as typeof a;
  return a.url === other.url && a.animation === other.animation;
}

export function settleCape<S>(previous: Settled<S> | null, uuid: string, choice: ShownCape<S> | null): DisplayedCape<S> {
  if (choice) return { ...choice, pending: false };
  const kept = previous && previous.uuid === uuid ? previous.cape : NO_CAPE;
  return { ...kept, pending: true };
}
