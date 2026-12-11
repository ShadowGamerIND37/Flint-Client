package com.tggclient.legacy.mixin;

import com.tggclient.legacy.TGGClient;
import net.minecraft.entity.living.LivingEntity;
import net.minecraft.entity.particle.ParticleType;
import net.minecraft.world.World;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;

/**
 * Animations' Disable Camera Potion Particles: your own effect swirls aren't made while you're in first person. Item Customizer's
 * swing speed, Haste and Mining Fatigue: how long your own swing takes. Jump Reset: your jumps.
 */
@Mixin(LivingEntity.class)
public abstract class LivingEntityMixin {
	@Redirect(method = "tickStatusEffects", at = @At(value = "INVOKE",
		target = "Lnet/minecraft/world/World;addParticle(Lnet/minecraft/entity/particle/ParticleType;DDDDDD[I)V"))
	private void tgg$potionParticles(World world, ParticleType type, double x, double y, double z, double dx, double dy, double dz,
		int[] data) {
		if (!TGGClient.ready() || TGGClient.modules().hitColor.potionParticles((LivingEntity) (Object) this)) {
			world.addParticle(type, x, y, z, dx, dy, dz, data);
		}
	}

	@com.llamalad7.mixinextras.injector.ModifyReturnValue(method = "getArmSwingDuration", at = @At("RETURN"))
	private int tgg$swing(int ticks) {
		if (!TGGClient.ready()) {
			return ticks;
		}
		try {
			return TGGClient.modules().itemCustomizer.swingTicks((LivingEntity) (Object) this, ticks);
		} catch (RuntimeException | LinkageError e) {
			TGGClient.fault(TGGClient.modules().itemCustomizer, e);
			return ticks;
		}
	}

	/** Jump Reset: you jumped. */
	@org.spongepowered.asm.mixin.injection.Inject(method = "jump", at = @At("HEAD"))
	private void tgg$jumped(org.spongepowered.asm.mixin.injection.callback.CallbackInfo ci) {
		try {
			com.tggclient.legacy.mods.JumpReset.jumped((LivingEntity) (Object) this);
		} catch (RuntimeException | LinkageError e) {
			// Jump Reset only misses this jump.
		}
	}
}
