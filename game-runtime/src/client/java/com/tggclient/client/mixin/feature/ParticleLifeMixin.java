package com.tggclient.client.mixin.feature;

import com.tggclient.client.control.platform.ParticleLife;
import net.minecraft.client.particle.Particle;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;

/** Particle Changer's Fade out: a particle remembers whether its kind fades, and tells how much of its life is left. */
@Mixin(Particle.class)
abstract class ParticleLifeMixin implements ParticleLife {
	@Shadow
	protected int age;
	@Shadow
	protected int lifetime;
	@Unique
	private boolean tgg$fades;

	@Override
	public boolean tgg$fades() {
		return tgg$fades;
	}

	@Override
	public void tgg$setFades(boolean fades) {
		tgg$fades = fades;
	}

	@Override
	public float tgg$lifeLeft() {
		return lifetime <= 0 ? 1 : Math.max(0, Math.min(1, 1 - age / (float) lifetime));
	}
}
