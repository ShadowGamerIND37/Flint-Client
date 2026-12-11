package com.tggclient.legacy.mixin;

import com.tggclient.legacy.TGGClient;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.gui.screen.menu.GameMenuScreen;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Menu Blur: the world behind a screen blurred just before the screen dims it (only over a world; menus without one draw dirt). */
@Mixin(Screen.class)
public abstract class ScreenBlurMixin {
	@Shadow
	protected Minecraft minecraft;
	@Shadow
	public int width;
	@Shadow
	public int height;

	@Inject(method = "renderBackground(I)V", at = @At("HEAD"))
	private void tgg$blur(int offset, CallbackInfo ci) {
		if (!TGGClient.ready() || minecraft == null || minecraft.world == null) {
			return;
		}
		try {
			boolean inventory = (Object) this instanceof net.minecraft.client.gui.screen.game.inventory.InventoryMenuScreen;
			float amount = TGGClient.modules().menuBlur.behindScreens(this, inventory, (Object) this instanceof GameMenuScreen);
			if (amount > 0) {
				com.tggclient.legacy.ui.MenuBlur189.behindScreen(amount);
			}
		} catch (RuntimeException | LinkageError e) {
			TGGClient.fault(TGGClient.modules().menuBlur, e);
		}
	}

	/** Menu Blur's Gradient: over the blurred, dimmed world, under everything the screen draws next (Minecraft's menus only). */
	@Inject(method = "renderBackground(I)V", at = @At("RETURN"))
	private void tgg$gradient(int offset, CallbackInfo ci) {
		if (!TGGClient.ready() || minecraft == null || minecraft.world == null || getClass().getName().startsWith("com.tggclient.")) {
			return;
		}
		try {
			boolean inventory = (Object) this instanceof net.minecraft.client.gui.screen.game.inventory.InventoryMenuScreen;
			int[] gradient = TGGClient.modules().menuBlur.gradient(this, inventory, (Object) this instanceof GameMenuScreen);
			if (gradient != null) {
				com.tggclient.legacy.ui.MenuBlur189.gradient(width, height, gradient[0], gradient[1]);
			}
		} catch (RuntimeException | LinkageError e) {
			TGGClient.fault(TGGClient.modules().menuBlur, e);
		}
	}
}
