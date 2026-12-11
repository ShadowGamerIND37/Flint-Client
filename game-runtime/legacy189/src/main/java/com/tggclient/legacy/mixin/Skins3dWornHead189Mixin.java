package com.tggclient.legacy.mixin;

import com.tggclient.legacy.mods.Skins3dRender;
import net.minecraft.client.render.entity.layer.WornSkullLayer;
import net.minecraft.entity.living.LivingEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** 3D Skins: a player head worn on a head (a player's, a zombie's) is a head item, whatever its distance. */
@Mixin(WornSkullLayer.class)
abstract class Skins3dWornHead189Mixin {
	@Inject(method = "render(Lnet/minecraft/entity/living/LivingEntity;FFFFFFF)V", at = @At("HEAD"))
	private void tgg$wornStart(LivingEntity entity, float a, float b, float c, float d, float e, float f, float g, CallbackInfo ci) {
		Skins3dRender.headItem(true);
	}

	@Inject(method = "render(Lnet/minecraft/entity/living/LivingEntity;FFFFFFF)V", at = @At("RETURN"))
	private void tgg$wornEnd(LivingEntity entity, float a, float b, float c, float d, float e, float f, float g, CallbackInfo ci) {
		Skins3dRender.headItem(false);
	}
}
