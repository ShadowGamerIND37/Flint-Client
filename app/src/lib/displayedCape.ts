/**
 * The cape a launcher preview shows for an account. Offline-first: it uses only the Minecraft cape already present in the
 * local account skin profile; no Store inventory, asset fetch, poll, or sign-in is involved.
 */
import { useLayoutEffect, useRef } from "react";
import { NO_CAPE, sameCape, settleCape, type DisplayedCape, type Settled } from "./capeDisplay";
import { useStoreSelect } from "./store";

export type { DisplayedCape } from "./capeDisplay";

/**
 * Read the currently cached Minecraft cape. An explicit `minecraftCape` lets the skins page use the profile it just loaded;
 * `undefined` means that profile is still loading, while `null` means it has no cape.
 */
export function useDisplayedCape(uuid: string | null | undefined, options: { minecraftCape?: string | null } = {}): DisplayedCape {
  const minecraft = useStoreSelect((s) => {
    const account = uuid ? s.accounts.find((a) => a.uuid.toLowerCase().replace(/-/g, "") === uuid.toLowerCase().replace(/-/g, "")) : undefined;
    const skin = account ? s.skins[account.uuid] : undefined;
    return skin?.dataUrl ? (skin.capeUrl ?? null) : undefined;
  });
  const source = options.minecraftCape !== undefined ? options.minecraftCape : minecraft;
  const id = uuid?.toLowerCase().replace(/-/g, "") ?? "";
  const previous = useRef<Settled<ImageBitmap> | null>(null);
  const next = source === undefined
    ? settleCape(previous.current, id, null)
    : settleCape(previous.current, id, source ? { source: "minecraft", url: source } : NO_CAPE);
  const value = useRef<DisplayedCape>(next);
  if (!sameCape(value.current, next) || value.current.pending !== next.pending) value.current = next;
  useLayoutEffect(() => {
    if (!value.current.pending && id) previous.current = { uuid: id, cape: value.current };
  }, [id, value.current]);
  return value.current;
}
