package com.tggclient.legacy.mixin.pov;

import net.minecraft.client.render.ItemInHandRenderer;
import net.minecraft.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

/** POV on 1.8.9: the first-person hand's item and its raise, set to the recorded player's for a POV frame. */
@Mixin(ItemInHandRenderer.class)
public interface PovItemInHandAccess {
	@Accessor("itemInHand")
	ItemStack tgg$povItem();

	@Accessor("itemInHand")
	void tgg$povSetItem(ItemStack item);

	@Accessor("handHeight")
	float tgg$povHeight();

	@Accessor("handHeight")
	void tgg$povSetHeight(float v);

	@Accessor("lastHandHeight")
	float tgg$povLastHeight();

	@Accessor("lastHandHeight")
	void tgg$povSetLastHeight(float v);
}
