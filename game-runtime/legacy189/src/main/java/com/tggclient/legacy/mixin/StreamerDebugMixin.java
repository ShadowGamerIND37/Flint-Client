package com.tggclient.legacy.mixin;

import com.tggclient.legacy.TGGClient;
import com.llamalad7.mixinextras.injector.ModifyReturnValue;
import net.minecraft.client.gui.overlay.DebugOverlay;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

/**
 * Streamer Mode's "Hide coordinates" on 1.8.9: F3 as Minecraft's own "Reduced Debug Info" shows it (no position, block, chunk
 * or facing lines). The option itself is never written.
 */
@Mixin(DebugOverlay.class)
public abstract class StreamerDebugMixin {
	@ModifyReturnValue(method = "showReducedInfo", at = @At("RETURN"))
	private boolean tgg$streamer(boolean reduced) {
		return reduced || TGGClient.ready() && TGGClient.modules().streamerMode.enabled() && TGGClient.modules().streamerMode.hideCoordinates.on();
	}
}
