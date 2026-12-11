package com.tggclient.client.thirdparty.mixin;

import com.tggclient.client.perf.DynamicFpsVisible;
import com.llamalad7.mixinextras.injector.ModifyReturnValue;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;

/**
 * Dynamic FPS, when installed: an unfocused or hovered game set to "no limit" keeps the player's own Max Framerate
 * ({@link DynamicFpsVisible}). Dynamic FPS asks {@code targetFrameRate()} only while the game isn't focused.
 */
@Pseudo
@Mixin(targets = "dynamic_fps.impl.DynamicFPSMod", remap = false)
abstract class DynamicFpsTargetMixin {
	@ModifyReturnValue(method = "targetFrameRate()I", at = @At("RETURN"), require = 0, remap = false)
	private static int tgg$visibleTarget(int target) {
		return DynamicFpsVisible.frameRate(target);
	}
}
