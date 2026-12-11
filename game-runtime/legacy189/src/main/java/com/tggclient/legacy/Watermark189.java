package com.tggclient.legacy;

import com.tggclient.client.control.ControlState;
import com.tggclient.client.control.model.GameOptions;
import com.tggclient.client.platform.Frame;
import com.tggclient.client.render.Watermark;
import com.tggclient.legacy.mixin.ScreenButtonsAccessor;
import com.tggclient.legacy.mixin.WatermarkBoundsAccessor;
import com.tggclient.legacy.mixin.WatermarkButtonAccessor;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.gui.screen.game.inventory.InventoryMenuScreen;
import net.minecraft.client.gui.screen.menu.GameMenuScreen;
import net.minecraft.client.gui.screen.menu.multiplayer.ConnectScreen;
import net.minecraft.client.gui.screen.menu.multiplayer.DownloadingTerrainScreen;
import net.minecraft.client.gui.widget.ButtonWidget;

/**
 * The TGGClient watermark ({@code render.Watermark}) on 1.8.9's own screens, as on every line: the pause menu (Minecraft's, when the
 * player picked it over TGGClient's pause screen), the inventory and every container, connecting to a server and downloading terrain.
 * Clear of the buttons, the container (with room for the creative tabs above and below it) and the effects beside it. General ›
 * TGGClient watermark turns it off; a failure turns it off for the session.
 */
public final class Watermark189 {
	private static final int TABS = 30;
	private static boolean broken;

	private Watermark189() {
	}

	/** Called once {@code screen} has drawn. */
	public static void draw(Minecraft mc, Screen screen) {
		if (broken || !(screen instanceof GameMenuScreen || screen instanceof InventoryMenuScreen || screen instanceof ConnectScreen
			|| screen instanceof DownloadingTerrainScreen)) {
			return;
		}
		try {
			if (!ControlState.settings().gameBool(GameOptions.WATERMARK)) {
				return;
			}
			Watermark.clear();
			if (mc.width > 0 && mc.height > 0) {
				Watermark.pointer(org.lwjgl.input.Mouse.getX() * screen.width / mc.width,
					screen.height - org.lwjgl.input.Mouse.getY() * screen.height / mc.height - 1);
			}
			for (ButtonWidget button : ((ScreenButtonsAccessor) screen).tgg$buttons()) {
				if (button.visible) {
					WatermarkButtonAccessor size = (WatermarkButtonAccessor) button;
					Watermark.avoid(button.x, button.y, size.tgg$width(), size.tgg$height());
				}
			}
			if (screen instanceof InventoryMenuScreen) {
				WatermarkBoundsAccessor bounds = (WatermarkBoundsAccessor) screen;
				int left = bounds.tgg$x();
				int top = bounds.tgg$y();
				int w = bounds.tgg$backgroundWidth();
				int h = bounds.tgg$backgroundHeight();
				Watermark.avoid(left, top - TABS, w, h + 2 * TABS);
				if (mc.player != null && !mc.player.getStatusEffects().isEmpty()) {
					// 1.8.9 lists effects to the container's left.
					Watermark.avoid(0, top, left, h);
				}
			}
			Watermark.paint(Frame.get(), screen.width, screen.height);
		} catch (RuntimeException | LinkageError e) {
			broken = true;
			TGGClient.LOG.warn("TGGClient: the watermark failed and is off for this session", e);
		}
	}
}
