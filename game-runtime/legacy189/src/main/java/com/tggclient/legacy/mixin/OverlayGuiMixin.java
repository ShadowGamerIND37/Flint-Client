package com.tggclient.legacy.mixin;

import com.tggclient.legacy.TGGClient;
import net.minecraft.client.gui.GameGui;
import net.minecraft.client.render.Window;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Overlay: the pumpkin blur and the portal swirl skipped when the mod hides them. */
@Mixin(GameGui.class)
public abstract class OverlayGuiMixin {
	@Inject(method = "renderPumpkinOverlay(Lnet/minecraft/client/render/Window;)V", at = @At("HEAD"), cancellable = true)
	private void tgg$pumpkin(Window window, CallbackInfo ci) {
		if (TGGClient.ready() && TGGClient.modules().overlay.hidePumpkin()) {
			ci.cancel();
		}
	}

	@Inject(method = "renderNauseaOverlay(FLnet/minecraft/client/render/Window;)V", at = @At("HEAD"), cancellable = true)
	private void tgg$portal(float amount, Window window, CallbackInfo ci) {
		if (TGGClient.ready() && TGGClient.modules().overlay.hidePortal()) {
			ci.cancel();
		}
	}
}
