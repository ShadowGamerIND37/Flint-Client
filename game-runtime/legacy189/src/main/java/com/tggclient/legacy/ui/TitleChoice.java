package com.tggclient.legacy.ui;

import com.tggclient.client.ui.screen.TGGTitleScreen;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.gui.screen.menu.TitleScreen;
import org.apache.logging.log4j.LogManager;
import org.jspecify.annotations.Nullable;

/**
 * Which title screen Minecraft 1.8.9 shows: the one the player chose, TGGClient's main menu (the shared {@link TGGTitleScreen}, as
 * on every line) or Minecraft's own. Called for every screen shown ({@code MinecraftMixin}). Render thread.
 */
public final class TitleChoice {
	private static boolean warned;

	private TitleChoice() {
	}

	/**
	 * The screen to show in place of {@code screen}: Minecraft's title screen ({@code TitleScreen} itself, or nothing while no
	 * world is open, which Minecraft turns into it) becomes TGGClient's main menu when the player chose it and it runs here; TGGClient's
	 * menu becomes Minecraft's when the player chose that. Any other screen is shown as it is.
	 */
	public static @Nullable Screen screenFor(@Nullable Screen screen, boolean noWorld) {
		boolean minecrafts = screen == null ? noWorld : screen.getClass() == TitleScreen.class;
		if (minecrafts) {
			if (com.tggclient.client.mc.Screen.titleBroken()) {
				return screen;
			}
			try {
				Screen chosen = TGGTitleScreen.titleFor(new com.tggclient.client.mc.TitleScreen());
				return chosen instanceof TGGTitleScreen ? chosen : screen;
			} catch (RuntimeException | LinkageError e) {
				if (!warned) {
					warned = true;
					LogManager.getLogger("TGGClient").error("TGGClient: its main menu couldn't start; showing Minecraft's title screen", e);
				}
				return screen;
			}
		}
		// Minecraft's pause menu becomes TGGClient's pause screen while the player keeps it (platform.PauseHost), as on every line.
		if (screen != null && screen.getClass() == net.minecraft.client.gui.screen.menu.GameMenuScreen.class) {
			return (Screen) com.tggclient.client.platform.PauseHost.swap(screen);
		}
		if (screen instanceof TGGTitleScreen && (TGGTitleScreen.vanillaChosen() || !TGGTitleScreen.fits() || com.tggclient.client.mc.Screen.titleBroken())) {
			return new TitleScreen();
		}
		return screen;
	}
}
