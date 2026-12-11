package com.tggclient.client.mixin.pov;

import net.minecraft.world.entity.LivingEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

/** A living entity's swing (26.x keeps it in SwingState): read while recording, set each frame on POV copies. */
@Mixin(LivingEntity.SwingState.class)
public interface PovSwingAccessor {
	@Accessor("currentSwing")
	LivingEntity.SwingDescription tgg$swing();

	@Accessor("currentSwing")
	void tgg$setSwing(LivingEntity.SwingDescription swing);

	@Accessor("animation")
	float tgg$animation();

	@Accessor("animation")
	void tgg$setAnimation(float animation);

	@Accessor("oldAnimation")
	void tgg$setOldAnimation(float animation);
}
