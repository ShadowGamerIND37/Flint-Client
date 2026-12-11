package com.tggclient.client.control.platform;

/** What TGGClient keeps on each particle (mixin.feature.ParticleLifeMixin): whether its kind fades out, and how much life it has left. */
public interface ParticleLife {
	boolean tgg$fades();

	void tgg$setFades(boolean fades);

	/** The share of its life left (1 just made, 0 gone). */
	float tgg$lifeLeft();
}
