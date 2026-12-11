package com.tggclient.client.mixin.feature;

import com.tggclient.client.control.platform.Mc263Inventory;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.mojang.blaze3d.platform.InputConstants;
import com.mojang.blaze3d.platform.Window;
import net.minecraft.client.MouseHandler;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Inventory's "Don't reset cursor": the pointer stays where it was when a screen opens right after one closed. */
@Mixin(MouseHandler.class)
abstract class MouseHandlerCursorMixin {
	@Shadow
	private double xpos;
	@Shadow
	private double ypos;
	@Shadow
	private boolean mouseGrabbed;
	@Unique
	private final double[] tgg$kept = new double[2];

	@Inject(method = "grabMouse", at = @At("HEAD"))
	private void tgg$closing(CallbackInfo callback) {
		if (!mouseGrabbed) {
			Mc263Inventory.screenClosing(xpos, ypos);
		}
	}

	/** Minecraft 1.21.11 (as 26.1) releases the pointer through grabOrReleaseMouse (with the cursor mode). */
	@WrapOperation(method = "releaseMouse", at = @At(value = "INVOKE",
		target = "Lcom/mojang/blaze3d/platform/InputConstants;grabOrReleaseMouse(Lcom/mojang/blaze3d/platform/Window;IDD)V"))
	private void tgg$opening(Window window, int mode, double x, double y, Operation<Void> original) {
		if (Mc263Inventory.keepCursor(tgg$kept)) {
			xpos = tgg$kept[0];
			ypos = tgg$kept[1];
			original.call(window, mode, tgg$kept[0], tgg$kept[1]);
		} else {
			original.call(window, mode, x, y);
		}
	}
}
