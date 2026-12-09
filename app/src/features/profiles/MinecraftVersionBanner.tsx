import minecraftMark from "../../assets/launchers/minecraft.png";

/** Minecraft's game mark and this instance's exact version, displayed as a banner over its version artwork. */
export function MinecraftVersionBanner({ version, update }: { version: string; update?: string }) {
  return (
    <span className="minecraft-version-banner" aria-hidden="true">
      <img src={minecraftMark} alt="" width={28} height={28} />
      <span className="minecraft-version-banner-copy">
        <strong>Minecraft {version}</strong>
        <small>{update ? `${update} · Java Edition` : "Java Edition"}</small>
      </span>
    </span>
  );
}
