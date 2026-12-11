package com.tggclient.client.mixin.feature;

import com.tggclient.client.control.platform.Mc263MoreMods;
import com.llamalad7.mixinextras.injector.ModifyReturnValue;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.ElytraAnimationState;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.Vec3;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * Elytras: folded wings sway like a cape as their wearer moves: they lift back with forward speed (and a fall) and spread a
 * little, eased so they settle when you stop. The sway is added to the angles as drawn, never to Minecraft's own state.
 * Flying is left to Minecraft.
 */
@Mixin(ElytraAnimationState.class)
abstract class ElytraSwayMixin {
	@Shadow
	@Final
	private LivingEntity entity;
	@Unique
	private float tgg$sway;
	@Unique
	private float tgg$swayOld;

	@Inject(method = "tick", at = @At("TAIL"))
	private void tgg$sway(CallbackInfo callback) {
		tgg$swayOld = tgg$sway;
		if (!Mc263MoreMods.elytraPhysics() || entity.isFallFlying()) {
			tgg$sway = 0;
			return;
		}
		Vec3 move = entity.getDeltaMovement();
		float yaw = entity.yBodyRot * Mth.DEG_TO_RAD;
		double forward = -move.x * Mth.sin(yaw) + move.z * Mth.cos(yaw);
		float target = (float) Mth.clamp(forward * 2.0, 0, 0.5) + (float) Mth.clamp(-move.y * 0.6, 0, 0.2);
		tgg$sway += (target - tgg$sway) * 0.3F;
	}

	@ModifyReturnValue(method = "getRotX", at = @At("RETURN"))
	private float tgg$rotX(float value, float partialTick) {
		return value + Mth.lerp(partialTick, tgg$swayOld, tgg$sway);
	}

	@ModifyReturnValue(method = "getRotZ", at = @At("RETURN"))
	private float tgg$rotZ(float value, float partialTick) {
		return value - 0.35F * Mth.lerp(partialTick, tgg$swayOld, tgg$sway);
	}
}
