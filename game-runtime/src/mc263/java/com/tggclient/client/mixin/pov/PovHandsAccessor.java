package com.tggclient.client.mixin.pov;

import net.minecraft.client.player.FirstPersonHandsAndItems;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

/** POV on 26.3: the hand player's first-person items and hand heights, set each frame at the replay's moment (PovHand). */
@Mixin(FirstPersonHandsAndItems.class)
public interface PovHandsAccessor {
	@Accessor("mainHandItem")
	void tgg$setMainHandItem(ItemStack stack);

	@Accessor("offHandItem")
	void tgg$setOffHandItem(ItemStack stack);

	@Accessor("mainHandHeight")
	void tgg$setMainHandHeight(float v);

	@Accessor("oMainHandHeight")
	void tgg$setOMainHandHeight(float v);

	@Accessor("offHandHeight")
	void tgg$setOffHandHeight(float v);

	@Accessor("oOffHandHeight")
	void tgg$setOOffHandHeight(float v);
}
