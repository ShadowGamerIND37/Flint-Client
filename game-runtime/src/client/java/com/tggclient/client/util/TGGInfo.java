package com.tggclient.client.util;

import com.tggclient.client.TGGClient;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.SharedConstants;

/** Versions as the running game reports them, never hard-coded. */
public final class TGGInfo {
	private static String flintVersion;

	private TGGInfo() {
	}

	/** The installed TGGClient version (this runtime is versioned with the TGGClient app). */
	public static String flintVersion() {
		if (flintVersion == null) {
			flintVersion = FabricLoader.getInstance()
				.getModContainer(TGGClient.MOD_ID)
				.map(mod -> mod.getMetadata().getVersion().getFriendlyString())
				.orElse("unknown");
		}
		return flintVersion;
	}

	public static String minecraftVersion() {
		return SharedConstants.getCurrentVersion().name();
	}

	/** This runtime only loads under Fabric. */
	public static String loader() {
		return "Fabric";
	}
}
