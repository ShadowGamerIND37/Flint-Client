package com.tggclient.client.mixin.pov;

import net.minecraft.world.entity.LivingEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

/** POV: the watched copy's attack cooldown, so the HUD's attack indicator refills after each recorded click. */
@Mixin(LivingEntity.class)
public interface PovAttackAccessor {
	@Accessor("attackStrengthTicker")
	void tgg$setAttackStrengthTicker(int ticks);
}
