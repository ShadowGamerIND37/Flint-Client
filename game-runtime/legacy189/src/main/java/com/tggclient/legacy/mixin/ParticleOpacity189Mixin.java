package com.tggclient.legacy.mixin;

import com.tggclient.legacy.TGGClient;
import com.tggclient.legacy.mods.ParticleChanger;
import net.minecraft.client.entity.particle.Particle;
import net.minecraft.client.render.vertex.BufferBuilder;
import net.minecraft.entity.Entity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * Particle Changer while a particle is drawn: see-through near your eyes in first person (its alpha), and a fading kind shrunk by
 * the life it has left (its size); both only while drawn.
 */
@Mixin(Particle.class)
public abstract class ParticleOpacity189Mixin implements ParticleChanger.Fading {
	@Shadow
	protected float alpha;
	@Shadow
	protected float size;
	@Shadow
	protected int age;
	@Shadow
	protected int lifetime;
	@Unique
	private float tgg$alpha = Float.NaN;
	@Unique
	private float tgg$size = Float.NaN;
	@Unique
	private boolean tgg$fades;

	@Override
	public void tgg$setFades(boolean fades) {
		tgg$fades = fades;
	}

	@Inject(method = "render(Lnet/minecraft/client/render/vertex/BufferBuilder;Lnet/minecraft/entity/Entity;FFFFFF)V", at = @At("HEAD"))
	private void tgg$seeThrough(BufferBuilder buffer, Entity camera, float tickDelta, float a, float b, float c, float d, float e,
		CallbackInfo ci) {
		tgg$alpha = Float.NaN;
		tgg$size = Float.NaN;
		if (!TGGClient.ready()) {
			return;
		}
		Entity self = (Entity) (Object) this;
		float shown = TGGClient.modules().particleChanger.alpha(self.x - Particle.cameraX, self.y - Particle.cameraY, self.z - Particle.cameraZ, alpha);
		if (shown != alpha) {
			tgg$alpha = alpha;
			alpha = shown;
		}
		if (tgg$fades && lifetime > 0) {
			tgg$size = size;
			size *= Math.max(0, Math.min(1, 1 - (age + tickDelta) / lifetime));
		}
	}

	@Inject(method = "render(Lnet/minecraft/client/render/vertex/BufferBuilder;Lnet/minecraft/entity/Entity;FFFFFF)V", at = @At("RETURN"))
	private void tgg$restore(BufferBuilder buffer, Entity camera, float tickDelta, float a, float b, float c, float d, float e,
		CallbackInfo ci) {
		if (!Float.isNaN(tgg$alpha)) {
			alpha = tgg$alpha;
			tgg$alpha = Float.NaN;
		}
		if (!Float.isNaN(tgg$size)) {
			size = tgg$size;
			tgg$size = Float.NaN;
		}
	}
}
