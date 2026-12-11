package com.tggclient.client.mixin.fx;

import net.minecraft.client.renderer.GameRenderer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Visual Polish's Clarity ({@code control.fx.ClarityGl}): the finished world (and hand) sharpened, before the HUD is drawn. */
@Mixin(GameRenderer.class)
abstract class ClarityMixin {
	/** Render quality: the world into the larger target ({@code control.fx.SuperSample}). */
	@Inject(method = "render", at = @At(value = "INVOKE", target = "Lnet/minecraft/client/renderer/GameRenderer;renderLevel(Lnet/minecraft/client/DeltaTracker;)V"))
	private void tgg$renderQuality(CallbackInfo ci) {
		com.tggclient.client.control.fx.SuperSample.begin();
	}

	@Inject(method = "render", at = @At(value = "INVOKE", target = "Lnet/minecraft/client/renderer/GameRenderer;renderLevel(Lnet/minecraft/client/DeltaTracker;)V", shift = At.Shift.AFTER))
	private void tgg$clarity(CallbackInfo ci) {
		// Render quality: the larger world shrunk into the frame first (the outlines, effects and HUD then draw at its size).
		com.tggclient.client.control.fx.SuperSample.end();
		if (com.tggclient.client.control.fx.VisualPolish.clarity() <= 0 && !com.tggclient.client.control.fx.VisualPolish.antiAliasing()) {
			return;
		}
		var main = com.tggclient.client.compat.McCompat.mainRenderTarget();
		if (main != null) {
			com.tggclient.client.control.fx.ClarityGl.apply(main.getColorTexture() instanceof com.mojang.blaze3d.opengl.GlTexture gl ? gl.glId() : 0, main.width, main.height);
		}
	}
}
