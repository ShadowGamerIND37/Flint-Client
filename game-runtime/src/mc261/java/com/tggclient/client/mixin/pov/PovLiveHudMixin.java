package com.tggclient.client.mixin.pov;

import com.tggclient.client.clips.pov.platform.Mc263PovViewer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** POV: the live game's chat, titles, action bar and boss bars stay out of a recorded POV (they come back when it closes). */
@Mixin(net.minecraft.client.gui.Gui.class)
abstract class PovLiveHudMixin {
	@Inject(method = "extractChat", at = @At("HEAD"), cancellable = true)
	private void tgg$povextractChat(CallbackInfo ci) {
		if (Mc263PovViewer.viewerOpen()) {
			ci.cancel();
		}
	}

	@Inject(method = "extractTitle", at = @At("HEAD"), cancellable = true)
	private void tgg$povextractTitle(CallbackInfo ci) {
		if (Mc263PovViewer.viewerOpen()) {
			ci.cancel();
		}
	}

	@Inject(method = "extractOverlayMessage", at = @At("HEAD"), cancellable = true)
	private void tgg$povextractOverlayMessage(CallbackInfo ci) {
		if (Mc263PovViewer.viewerOpen()) {
			ci.cancel();
		}
	}

	@Inject(method = "extractBossOverlay", at = @At("HEAD"), cancellable = true)
	private void tgg$povextractBossOverlay(CallbackInfo ci) {
		if (Mc263PovViewer.viewerOpen()) {
			ci.cancel();
		}
	}
}
