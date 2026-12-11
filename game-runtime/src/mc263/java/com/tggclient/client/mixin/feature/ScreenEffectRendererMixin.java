package com.tggclient.client.mixin.feature;

import com.tggclient.client.control.platform.Mc263Visuals;
import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.renderer.ScreenEffectRenderer;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.state.level.PlayerRenderState;
import net.minecraft.client.renderer.texture.TextureAtlasSprite;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Overlay: the first-person fire lowered or hidden, and the underwater tint hidden. */
@Mixin(ScreenEffectRenderer.class)
abstract class ScreenEffectRendererMixin {
	@Inject(method = "submitFire", at = @At("HEAD"), cancellable = true)
	private static void tgg$fireStart(PoseStack poseStack, SubmitNodeCollector collector, TextureAtlasSprite sprite, CallbackInfo callback) {
		int fire = Mc263Visuals.fire();
		if (fire == 2) {
			callback.cancel();
		} else if (fire == 1) {
			poseStack.pushPose();
			poseStack.translate(0.0F, -Mc263Visuals.lowFireOffset(), 0.0F);
		}
	}

	@Inject(method = "submitFire", at = @At("RETURN"))
	private static void tgg$fireEnd(PoseStack poseStack, SubmitNodeCollector collector, TextureAtlasSprite sprite, CallbackInfo callback) {
		if (Mc263Visuals.fire() == 1) {
			poseStack.popPose();
		}
	}

	@org.spongepowered.asm.mixin.Unique
	private static boolean tgg$popMoved;

	/** Totem: the big totem on screen at its own size and place. */
	@Inject(method = "renderItemActivationAnimation", at = @At("HEAD"))
	private void tgg$popStart(PlayerRenderState player, PoseStack poseStack, float partialTick, SubmitNodeCollector collector, CallbackInfo callback) {
		tgg$popMoved = com.tggclient.client.control.platform.Mc263MoreMods.popStart(poseStack);
	}

	@Inject(method = "renderItemActivationAnimation", at = @At("RETURN"))
	private void tgg$popEnd(PlayerRenderState player, PoseStack poseStack, float partialTick, SubmitNodeCollector collector, CallbackInfo callback) {
		if (tgg$popMoved) {
			tgg$popMoved = false;
			com.tggclient.client.control.platform.Mc263MoreMods.popEnd(poseStack);
		}
	}

	@Inject(method = "submitWater", at = @At("HEAD"), cancellable = true)
	private static void tgg$water(PlayerRenderState.WaterOverlay overlay, PoseStack poseStack, SubmitNodeCollector collector, CallbackInfo callback) {
		if (Mc263Visuals.hideUnderwater()) {
			callback.cancel();
		}
	}
}
