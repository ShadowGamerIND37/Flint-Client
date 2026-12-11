package com.tggclient.legacy.mixin;

import com.tggclient.legacy.TGGClient;
import net.minecraft.client.ParticleManager;
import net.minecraft.client.entity.particle.Particle;
import net.minecraft.entity.Entity;
import net.minecraft.entity.particle.ParticleType;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * Particle Changer: each critical or enchanted hit emitter Minecraft makes, made as many times as the multiplier says; each
 * particle the first-person filter or its kind's amount leaves out never made, a kind shown more often copied, and each one made
 * given its kind's size and tint.
 */
@Mixin(ParticleManager.class)
public abstract class ParticleEmitterMixin {
	@Unique
	private boolean tgg$adding;

	@Inject(method = "addEmitter(Lnet/minecraft/entity/Entity;Lnet/minecraft/entity/particle/ParticleType;)V", at = @At("HEAD"))
	private void tgg$more(Entity entity, ParticleType type, CallbackInfo ci) {
		if (tgg$adding || !TGGClient.ready() || !TGGClient.modules().particleChanger.enabled()) {
			return;
		}
		int extra = TGGClient.modules().particleChanger.emitters(type) - 1;
		if (extra <= 0) {
			return;
		}
		tgg$adding = true;
		try {
			for (int i = 0; i < extra; i++) {
				((ParticleManager) (Object) this).addEmitter(entity, type);
			}
		} finally {
			tgg$adding = false;
		}
	}

	@Inject(method = "addParticle(IDDDDDD[I)Lnet/minecraft/client/entity/particle/Particle;", at = @At("HEAD"), cancellable = true)
	private void tgg$filter(int type, double x, double y, double z, double xd, double yd, double zd, int[] params,
		CallbackInfoReturnable<Particle> cir) {
		if (TGGClient.ready() && !TGGClient.modules().particleChanger.create((ParticleManager) (Object) this, type, x, y, z, xd, yd, zd, params)) {
			cir.setReturnValue(null);
		}
	}

	@Inject(method = "addParticle(IDDDDDD[I)Lnet/minecraft/client/entity/particle/Particle;", at = @At("RETURN"))
	private void tgg$made(int type, double x, double y, double z, double xd, double yd, double zd, int[] params,
		CallbackInfoReturnable<Particle> cir) {
		if (TGGClient.ready()) {
			TGGClient.modules().particleChanger.made(type, cir.getReturnValue());
		}
	}
}
