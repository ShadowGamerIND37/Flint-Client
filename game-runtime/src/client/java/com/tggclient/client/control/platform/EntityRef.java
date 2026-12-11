package com.tggclient.client.control.platform;

import net.minecraft.world.entity.LivingEntity;
import org.jspecify.annotations.Nullable;

/** Room on a living thing's render state for the entity it was filled from (Animations works on the player itself). */
public interface EntityRef {
	@Nullable
	LivingEntity tgg$entity();

	void tgg$entity(@Nullable LivingEntity entity);
}
