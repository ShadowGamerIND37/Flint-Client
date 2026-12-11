package com.tggclient.client.mixin.pov;

import com.tggclient.client.clips.pov.platform.Mc263PovViewer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** POV: the live game's chat, titles, action bar and boss bars stay out of a recorded POV (they come back when it closes). */
@Mixin(net.minecraft.client.gui.Gui.class)
abstract class PovLiveHudMixin {
	@Inject(method = "renderChat", at = @At("HEAD"), cancellable = true)
	private void tgg$povrenderChat(CallbackInfo ci) {
		if (Mc263PovViewer.viewerOpen()) {
			ci.cancel();
		}
	}

	@Inject(method = "renderTitle", at = @At("HEAD"), cancellable = true)
	private void tgg$povrenderTitle(CallbackInfo ci) {
		if (Mc263PovViewer.viewerOpen()) {
			ci.cancel();
		}
	}

	@Inject(method = "renderOverlayMessage", at = @At("HEAD"), cancellable = true)
	private void tgg$povrenderOverlayMessage(CallbackInfo ci) {
		if (Mc263PovViewer.viewerOpen()) {
			ci.cancel();
		}
	}

	@Inject(method = "renderBossOverlay", at = @At("HEAD"), cancellable = true)
	private void tgg$povrenderBossOverlay(CallbackInfo ci) {
		if (Mc263PovViewer.viewerOpen()) {
			ci.cancel();
		}
	}
}
