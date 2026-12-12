package com.tggclient.legacy;

import com.tggclient.legacy.ui.Glyph;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.loader.api.FabricLoader;

/** Fabric's entry point: loads TGGClient's mods and settings, and starts reading the icon font and the main menu's artwork in the background. */
public final class TGGLegacy implements ClientModInitializer {
	@Override
	public void onInitializeClient() {
		// Launch attestation (anti-tamper): report-only until a release turns enforcement on (Integrity.ENFORCE); with it on,
		// a launch that wasn't started by the TGGClient launcher stops here with TGGClient's features off.
		if (!com.tggclient.client.integrity.Integrity.active()) {
			org.apache.logging.log4j.LogManager.getLogger("TGGClient").warn("TGGClient: this launch was not verified; TGGClient's features are off for it.");
			return;
		}
		// The Store handoff is watched off the game thread (a blocked file stat there was a 255 ms frame on 1.21.11).
		com.tggclient.client.control.store.StoreHandoff.statInBackground();
		// A standby game of Instant Swap steps back in the system before it loads anything.
		com.tggclient.client.module.social.InstantSwap.standbyStarting();
		TGGClient.init(FabricLoader.getInstance().getConfigDir());
		// Recap (instant replay clips): the shared engine, as on every line; its encoder loads only when the buffer first starts.
		if (com.tggclient.client.TGGFeatures.RECAP) {
			com.tggclient.legacy.recap.Recap189.install(FabricLoader.getInstance().getGameDir(), FabricLoader.getInstance().getConfigDir().resolve("tgglauncher"));
		}
		Glyph.preload();
		// The menu shape atlas finds shapes without allocating and adds new ones into free space, uploaded once per frame part
		// (Frame.flush), as on the other lines (their atlasBatching module; 1.8.9 has no Performance Core): without it every new
		// shape rebuilt and re-uploaded the whole atlas, and each lookup allocated (the Right Shift menu opened in 233 ms).
		com.tggclient.client.render.MaskAtlas.useBatching(true);
		// POV of saved clips (Recap): 1.8.9's viewer.
		if (com.tggclient.client.TGGFeatures.RECAP) {
			com.tggclient.legacy.pov.PovViewer189.install();
		}
		// The main menu's artwork, decoded while the game starts.
		com.tggclient.client.ui.Backdrop.preload();
		GameFolders.start(FabricLoader.getInstance().getGameDir());
		try {
			// The main menu's partner listings and showcase, asked of the TGGClient app now, so the menu opens with them.
			com.tggclient.client.module.social.MenuFeeds feeds = com.tggclient.client.module.social.MenuFeeds.get();
			feeds.version("1.8.9");
			long now = System.currentTimeMillis();
			feeds.want(com.tggclient.client.module.social.MenuFeeds.Feed.PARTNERS, null, now);
			feeds.want(com.tggclient.client.module.social.MenuFeeds.Feed.SHOWCASE, null, now);
		} catch (RuntimeException | LinkageError e) {
			org.apache.logging.log4j.LogManager.getLogger("TGGClient").warn("TGGClient: couldn't ask the TGGClient app for the main menu's listings", e);
		}
	}
}
