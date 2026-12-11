package com.tggclient.client.mixin.pov;

import net.minecraft.world.entity.WalkAnimationState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

/** POV: a recorded copy's walk cycle shown at the replay's own moment inside its tick (not the live game's partial tick). */
@Mixin(WalkAnimationState.class)
public interface PovWalkAccessor {
	@Accessor("speedOld")
	float tgg$speedOld();

	@Accessor("speedOld")
	void tgg$setSpeedOld(float v);

	@Accessor("speed")
	float tgg$speed();

	@Accessor("speed")
	void tgg$setSpeed(float v);

	@Accessor("position")
	float tgg$position();

	@Accessor("position")
	void tgg$setPosition(float v);
}
