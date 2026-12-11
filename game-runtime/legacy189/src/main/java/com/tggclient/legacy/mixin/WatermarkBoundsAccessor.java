package com.tggclient.legacy.mixin;

import net.minecraft.client.gui.screen.game.inventory.InventoryMenuScreen;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

/** A 1.8.9 container screen's place and size, for the TGGClient watermark to keep clear of it ({@code Watermark189}). */
@Mixin(InventoryMenuScreen.class)
public interface WatermarkBoundsAccessor {
	@Accessor("x")
	int tgg$x();

	@Accessor("y")
	int tgg$y();

	@Accessor("backgroundWidth")
	int tgg$backgroundWidth();

	@Accessor("backgroundHeight")
	int tgg$backgroundHeight();
}
