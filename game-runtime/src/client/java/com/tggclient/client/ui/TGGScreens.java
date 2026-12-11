package com.tggclient.client.ui;

import com.tggclient.client.control.rshift.TGGCosmeticsScreen;
import com.tggclient.client.platform.MenuHost;
import org.jspecify.annotations.Nullable;

/** A single entry point for the in-game Cosmetics screen. */
public final class TGGScreens {
	private TGGScreens() {
	}

	/** Opens Cosmetics over {@code parent}; closing returns to that screen (or to the game when null). */
	public static void openCosmetics(@Nullable Object parent) {
		MenuHost.show(new TGGCosmeticsScreen(parent));
	}

	/** Opens local cosmetics over the game. */
	public static void openCosmetics() {
		openCosmetics(null);
	}
}
