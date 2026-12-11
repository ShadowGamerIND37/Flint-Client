package com.tggclient.legacy.mixin;

import com.tggclient.legacy.TGGClient;
import com.tggclient.client.control.hud.render.HudRenderer;
import com.tggclient.client.platform.Frame;
import com.tggclient.client.platform.HudData;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GameGui;
import net.minecraft.client.gui.GuiElement;
import net.minecraft.client.render.Window;
import net.minecraft.client.render.platform.GlStateManager;
import net.minecraft.scoreboard.ScoreboardObjective;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.Redirect;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * TGGClient's HUD in Minecraft's: the shared HUD (every line's) is drawn just before chat (so F1 hides it with the rest, and chat
 * and the player list draw over it); Custom Crosshair takes the crosshair's place, Scoreboard the sidebar's (where the HUD
 * editor puts it), Armor draws right after the hotbar and Saturation over the hunger bar right after it.
 */
@Mixin(GameGui.class)
public abstract class GameGuiMixin extends GuiElement {
	@Shadow
	@Final
	private Minecraft minecraft;

	@Shadow
	private int ticks;

	@Shadow
	protected abstract boolean hasCrosshair();

	@Shadow
	private void renderScoreboardObjective(ScoreboardObjective objective, Window window) {
	}

	/** Waypoint labels, under everything else on the HUD (after Minecraft's GUI projection and vignette, as wWaypoints draws them). */
	@Inject(method = "render", at = @At(value = "INVOKE", target = "Lnet/minecraft/entity/living/player/PlayerInventory;getArmor(I)Lnet/minecraft/item/ItemStack;"))
	private void tgg$waypointLabels(float tickDelta, CallbackInfo ci) {
		if (TGGClient.ready() && TGGClient.modules().waypoints.enabled()) {
			try {
				com.tggclient.legacy.waypoints.WaypointRenderer.labels(tickDelta);
			} catch (RuntimeException e) {
				TGGClient.fault(TGGClient.modules().waypoints, e);
			}
		}
	}

	@Inject(method = "render", at = @At(value = "INVOKE", target = "Lnet/minecraft/client/gui/chat/ChatGui;render(I)V"))
	private void tgg$hud(float tickDelta, CallbackInfo ci) {
		if (!TGGClient.ready() || !TGGClient.hudOn() || com.tggclient.legacy.pov.PovSession189.open()) {
			return;
		}
		// The shared HUD sets up its own projection (window pixels), so where Minecraft has moved to for chat doesn't matter.
		long start = com.tggclient.legacy.HudTiming.ON ? com.tggclient.legacy.HudTiming.start() : 0;
		try {
			HudRenderer.render(Frame.get());
		} catch (RuntimeException | LinkageError e) {
			TGGClient.hudFailed(e);
		} finally {
			GlStateManager.disableAlphaTest();
			TGGClient.modules().scoreboard.frameEnd();
			if (com.tggclient.legacy.HudTiming.ON) {
				com.tggclient.legacy.HudTiming.add(start);
			}
		}
	}

	/** Drop Prevention's highlight on the hotbar slots holding protected items, right after the hotbar. */
	@Inject(method = "render", at = @At(value = "INVOKE", target = "Lnet/minecraft/client/gui/GameGui;renderHotbar(Lnet/minecraft/client/render/Window;F)V",
		shift = At.Shift.AFTER))
	private void tgg$dropPrevention(float tickDelta, CallbackInfo ci) {
		if (TGGClient.ready() && TGGClient.modules().dropPrevention.enabled()) {
			try {
				TGGClient.modules().dropPrevention.hotbar(HudData.guiWidth(), HudData.guiHeight());
			} catch (RuntimeException e) {
				TGGClient.fault(TGGClient.modules().dropPrevention, e);
			}
			GlStateManager.color4f(1, 1, 1, 1);
			minecraft.getTextureManager().bind(ICONS_LOCATION);
		}
	}

	/** Armor, right after the hotbar (so F1 and the spectator menu hide it as they hide the hotbar). */
	@Inject(method = "render", at = @At(value = "INVOKE", target = "Lnet/minecraft/client/gui/GameGui;renderHotbar(Lnet/minecraft/client/render/Window;F)V",
		shift = At.Shift.AFTER))
	private void tgg$armor(float tickDelta, CallbackInfo ci) {
		if (TGGClient.ready() && TGGClient.modules().armorStatus.enabled()) {
			long start = com.tggclient.legacy.HudTiming.ON ? com.tggclient.legacy.HudTiming.start() : 0;
			try {
				TGGClient.modules().armorStatus.draw(HudData.guiWidth(), HudData.guiHeight());
			} catch (RuntimeException e) {
				TGGClient.fault(TGGClient.modules().armorStatus, e);
			}
			if (com.tggclient.legacy.HudTiming.ON) {
				com.tggclient.legacy.HudTiming.add(start);
			}
			minecraft.getTextureManager().bind(ICONS_LOCATION);
		}
	}

	/**
	 * The crosshair: TGGClient's in Minecraft's place while Custom Crosshair is on, and none while one of TGGClient's screens is open
	 * (they are see-through over the game and the rest of the HUD stays live under them, but the crosshair would show through
	 * between their buttons).
	 */
	@Redirect(method = "render", at = @At(value = "INVOKE", target = "Lnet/minecraft/client/gui/GameGui;hasCrosshair()Z"))
	private boolean tgg$crosshair(GameGui gui) {
		if (minecraft.screen != null && minecraft.screen.getClass().getName().startsWith("com.tggclient.")
			&& !com.tggclient.legacy.pov.PovSession189.inHudPass()) {
			return false;
		}
		boolean shown = hasCrosshair();
		com.tggclient.legacy.ui.QaCrosshair.Listener qa = com.tggclient.legacy.ui.QaCrosshair.listener;
		if (qa != null) {
			qa.beforeDraw(shown);
		}
		if (!TGGClient.ready() || !TGGClient.modules().crosshair.replaces()) {
			return shown;
		}
		if (shown || minecraft.screen == null && TGGClient.modules().crosshair.overDebug()) {
			try {
				TGGClient.modules().crosshair.draw();
			} catch (RuntimeException e) {
				TGGClient.fault(TGGClient.modules().crosshair, e);
			}
			minecraft.getTextureManager().bind(ICONS_LOCATION);
			GlStateManager.enableBlend();
		}
		return false;
	}

	/** QA (the QA mod's listener, QaCrosshair): right after Minecraft's crosshair is drawn (the blend set back after it), and at the end of the HUD. */
	@Inject(method = "render", at = @At(value = "INVOKE", target = "Lnet/minecraft/client/render/platform/GlStateManager;blendFuncSeparate(IIII)V", ordinal = 2))
	private void tgg$qaCrosshairDrawn(float tickDelta, CallbackInfo ci) {
		com.tggclient.legacy.ui.QaCrosshair.Listener qa = com.tggclient.legacy.ui.QaCrosshair.listener;
		if (qa != null) {
			qa.afterDraw(false);
		}
	}

	@Inject(method = "render", at = @At("TAIL"))
	private void tgg$qaHudDone(float tickDelta, CallbackInfo ci) {
		com.tggclient.legacy.ui.QaCrosshair.Listener qa = com.tggclient.legacy.ui.QaCrosshair.listener;
		if (qa != null) {
			qa.afterDraw(true);
		}
	}

	@Redirect(method = "render", at = @At(value = "INVOKE",
		target = "Lnet/minecraft/client/gui/GameGui;renderScoreboardObjective(Lnet/minecraft/scoreboard/ScoreboardObjective;Lnet/minecraft/client/render/Window;)V"))
	private void tgg$scoreboard(GameGui gui, ScoreboardObjective objective, Window window) {
		if (TGGClient.ready() && TGGClient.modules().scoreboard.enabled()) {
			long start = com.tggclient.legacy.HudTiming.ON ? com.tggclient.legacy.HudTiming.start() : 0;
			TGGClient.modules().scoreboard.draw(objective, ticks);
			if (com.tggclient.legacy.HudTiming.ON) {
				com.tggclient.legacy.HudTiming.add(start);
			}
		} else {
			renderScoreboardObjective(objective, window);
		}
	}

	/** Streamer Mode on Minecraft's own sidebar (Scoreboard off): its title and lines with your name and the server's address hidden. */
	@Redirect(method = "renderScoreboardObjective", at = @At(value = "INVOKE", target = "Lnet/minecraft/client/render/TextRenderer;draw(Ljava/lang/String;III)I"))
	private int tgg$sidebarText(net.minecraft.client.render.TextRenderer font, String text, int x, int y, int color) {
		return font.draw(TGGClient.ready() ? TGGClient.modules().streamerMode.screen(text) : text, x, y, color);
	}

	@Inject(method = "render", at = @At(value = "INVOKE", target = "Lnet/minecraft/client/gui/GameGui;renderStatusBars(Lnet/minecraft/client/render/Window;)V",
		shift = At.Shift.AFTER))
	private void tgg$saturation(float tickDelta, CallbackInfo ci) {
		if (TGGClient.ready() && TGGClient.modules().saturation.enabled()) {
			TGGClient.modules().saturation.drawOverlay(HudData.guiWidth(), HudData.guiHeight());
			minecraft.getTextureManager().bind(ICONS_LOCATION);
		}
	}

	/** Item Info takes the place of Minecraft's item name over the hotbar while it is on, as on every line. */
	@Inject(method = "renderSelectedItemName", at = @At("HEAD"), cancellable = true)
	private void tgg$itemInfo(Window window, CallbackInfo ci) {
		if (TGGClient.ready() && TGGClient.modules().itemInfo.enabled()) {
			ci.cancel();
		}
	}
}
