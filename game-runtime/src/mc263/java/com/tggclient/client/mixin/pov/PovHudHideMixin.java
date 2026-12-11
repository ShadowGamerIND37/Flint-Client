package com.tggclient.client.mixin.pov;

import com.tggclient.client.clips.pov.platform.Mc263PovViewer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** POV: an opponent's food bar isn't drawn (a server never sends another player's food). */
@Mixin(net.minecraft.client.gui.Hud.class)
abstract class PovHudHideMixin {
	@Inject(method = "extractFood", at = @At("HEAD"), cancellable = true)
	private void tgg$povNoFood(CallbackInfo ci) {
		if (Mc263PovViewer.hidesFoodXp()) {
			ci.cancel();
		}
	}
}
