package com.tggclient.client.mixin.pov;

import net.minecraft.client.renderer.ItemInHandRenderer;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

/** POV: the first-person hand shows the watched player's held items, raised (Minecraft fills these from its own player each tick). */
@Mixin(ItemInHandRenderer.class)
public interface PovHandStateAccessor {
	@Accessor("mainHandItem")
	void tgg$setMainHandItem(ItemStack stack);

	@Accessor("offHandItem")
	void tgg$setOffHandItem(ItemStack stack);

	@Accessor("mainHandHeight")
	void tgg$setMainHandHeight(float height);

	@Accessor("oMainHandHeight")
	void tgg$setOMainHandHeight(float height);

	@Accessor("offHandHeight")
	void tgg$setOffHandHeight(float height);

	@Accessor("oOffHandHeight")
	void tgg$setOOffHandHeight(float height);
}
