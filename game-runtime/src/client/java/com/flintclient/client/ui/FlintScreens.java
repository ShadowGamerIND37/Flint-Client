package com.flintclient.client.ui;

import com.flintclient.client.control.rshift.FlintCosmeticsScreen;
import com.flintclient.client.platform.MenuHost;
import org.jspecify.annotations.Nullable;

/** A single entry point for the in-game Cosmetics screen. */
public final class FlintScreens {
	private FlintScreens() {
	}

	/** Opens Cosmetics over {@code parent}; closing returns to that screen (or to the game when null). */
	public static void openCosmetics(@Nullable Object parent) {
		MenuHost.show(new FlintCosmeticsScreen(parent));
	}

	/** Opens local cosmetics over the game. */
	public static void openCosmetics() {
		openCosmetics(null);
	}
}
