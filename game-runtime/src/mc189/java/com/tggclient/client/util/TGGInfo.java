package com.tggclient.client.util;

import com.tggclient.client.TGGClient;
import net.fabricmc.loader.api.FabricLoader;

/** Versions as the running game reports them, on Minecraft 1.8.9 (the main menu's version line, What's new). */
public final class TGGInfo {
	private static String tggclientVersion;
	private static String minecraftVersion;

	private TGGInfo() {
	}

	/** The installed TGGClient version (this runtime is versioned with the TGGClient app, plus "+1.8.9"). */
	public static String tggclientVersion() {
		if (tggclientVersion == null) {
			String full = FabricLoader.getInstance()
				.getModContainer(TGGClient.MOD_ID)
				.map(mod -> mod.getMetadata().getVersion().getFriendlyString())
				.orElse("unknown");
			int plus = full.indexOf('+');
			tggclientVersion = plus > 0 ? full.substring(0, plus) : full;
		}
		return tggclientVersion;
	}

	public static String minecraftVersion() {
		if (minecraftVersion == null) {
			minecraftVersion = FabricLoader.getInstance()
				.getModContainer("minecraft")
				.map(mod -> mod.getMetadata().getVersion().getFriendlyString())
				.orElse("1.8.9");
		}
		return minecraftVersion;
	}

	/** This runtime only loads under Fabric. */
	public static String loader() {
		return "Fabric";
	}
}
