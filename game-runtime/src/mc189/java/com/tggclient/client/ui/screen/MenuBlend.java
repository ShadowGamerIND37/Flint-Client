package com.tggclient.client.ui.screen;

import com.tggclient.client.TGGClient;
import com.tggclient.client.mc.GuiGraphicsExtractor;
import com.tggclient.client.mc.TitleScreen;
import com.tggclient.client.ui.Motion;
import com.tggclient.client.ui.widget.MenuScaled;
import java.util.List;
import org.jspecify.annotations.Nullable;

/**
 * The blend between TGGClient's main menu and Minecraft's title screen, both ways, on Minecraft 1.8.9: the same blend as on every
 * line (the menu picked is shown at once and the one left behind is drawn with it for a moment, fading away; the switch and
 * the cards both menus have stay put and sharp), where Minecraft's title screen is 1.8.9's own (drawn through its own
 * {@code render}) instead of newer Minecraft's. Render thread.
 */
public final class MenuBlend {
	/** How long the blend takes. */
	static final long MILLIS = 520;
	/** The share of it TGGClient's controls take to go (at its start) or come (at its end). */
	static final float CONTROLS = 0.55F;
	/** How far TGGClient's menu drifts towards you as it dissolves (and settles from as it comes in). */
	static final float DRIFT = 0.035F;

	/** Going to Vanilla: TGGClient's menu, drawn over Minecraft's title screen while it fades. */
	private static @Nullable TGGTitleScreen leavingTGGClient;
	/** Coming back to TGGClient: Minecraft's title screen, drawn under TGGClient's menu while it fades in. */
	private static net.minecraft.client.gui.screen.@Nullable Screen leavingVanilla;
	private static long start;
	private static boolean drawingGhost;

	private MenuBlend() {
	}

	private static long now() {
		return System.nanoTime() / 1_000_000L;
	}

	/** TGGClient's switch picked Vanilla: Minecraft's title screen is shown at once and TGGClient's menu dissolves over it. */
	static void toVanilla(TGGTitleScreen from) {
		finish();
		com.tggclient.client.ui.widget.MenuToggle.slideTo(true);
		TGGTitleScreen.remember(true);
		if (!Motion.reduced()) {
			leavingTGGClient = from;
			start = now();
		}
		com.tggclient.client.mc.Minecraft.getInstance().gui.setScreen(new TitleScreen());
	}

	/** The switch on Minecraft's title screen picked TGGClient: TGGClient's menu is shown at once and fades in over it. */
	public static void toTGGClient(net.minecraft.client.gui.screen.Screen from) {
		finish();
		com.tggclient.client.ui.widget.MenuToggle.slideTo(false);
		TGGTitleScreen.remember(false);
		if (!Motion.reduced()) {
			leavingVanilla = from;
			start = now();
		}
		// Minecraft's title screen asked for again: the 1.8.9 MinecraftMixin shows TGGClient's menu in its place now.
		com.tggclient.client.mc.Minecraft.getInstance().gui.setScreen(new TitleScreen());
	}

	public static boolean drawingGhost() {
		return drawingGhost;
	}

	static boolean leaving(TGGTitleScreen screen) {
		return leavingTGGClient == screen;
	}

	public static boolean coveringVanilla() {
		return leavingTGGClient != null;
	}

	private static float raw() {
		return Math.min(1.0F, Math.max(0.0F, (now() - start) / (float) MILLIS));
	}

	private static boolean done() {
		return now() - start >= MILLIS;
	}

	static void finish() {
		TGGTitleScreen tggclient = leavingTGGClient;
		leavingTGGClient = null;
		leavingVanilla = null;
		if (tggclient != null) {
			tggclient.ghostDone();
		}
	}

	/**
	 * From the end of Minecraft's title screen's drawing: TGGClient's menu dissolving over it while the blend runs, then the
	 * screen's TGGClient parts ({@code extras}: the switch and the cards), which stay sharp on top. The pointer is in GUI units.
	 */
	public static void paintOverVanilla(GuiGraphicsExtractor graphics, List<MenuScaled> extras, int mouseX, int mouseY, float partialTick) {
		TGGTitleScreen ghost = leavingTGGClient;
		if (drawingGhost) {
			return;
		}
		float t = ghost == null ? 1.0F : raw();
		if (ghost != null && t < 1.0F) {
			graphics.nextStratum();
			drawingGhost = true;
			try {
				float controls = Motion.smooth(Math.min(1.0F, t / CONTROLS));
				ghost.paintGhost(graphics, 1.0F - Motion.smooth(t), 1.0F - controls, 1.0F + DRIFT * controls);
			} catch (RuntimeException | LinkageError e) {
				TGGClient.LOGGER.warn("TGGClient: the main menu blend stopped", e);
				t = 1.0F;
			} finally {
				drawingGhost = false;
			}
		}
		graphics.nextStratum();
		for (MenuScaled extra : extras) {
			if (extra.visible) {
				extra.paintInner(graphics, mouseX, mouseY, partialTick);
			}
		}
		if (ghost != null && (t >= 1.0F || done())) {
			finish();
		}
	}

	/** From the start of TGGClient's menu's background: Minecraft's title screen as it was, under TGGClient's menu fading in. */
	static boolean paintVanillaUnder(GuiGraphicsExtractor graphics, float partialTick) {
		net.minecraft.client.gui.screen.Screen ghost = leavingVanilla;
		if (ghost == null || drawingGhost) {
			return false;
		}
		if (done()) {
			finish();
			return false;
		}
		drawingGhost = true;
		try {
			ghost.render(-1, -1, partialTick);
		} catch (RuntimeException | LinkageError e) {
			TGGClient.LOGGER.warn("TGGClient: the main menu blend stopped", e);
			finish();
			return false;
		} finally {
			drawingGhost = false;
		}
		graphics.nextStratum();
		return true;
	}

	static float tggclientShown() {
		return leavingVanilla == null ? 1.0F : Motion.smooth(raw());
	}

	static float tggclientControlsShown() {
		return leavingVanilla == null ? 1.0F : Motion.smooth(Math.max(0.0F, (raw() - (1.0F - CONTROLS)) / CONTROLS));
	}
}
