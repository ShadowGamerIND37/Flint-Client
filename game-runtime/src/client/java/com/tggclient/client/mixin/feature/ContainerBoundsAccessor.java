package com.tggclient.client.mixin.feature;

import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

/** A container screen's place and size, for the TGGClient watermark to keep clear of it ({@code control.platform.Mc263Watermark}). */
@Mixin(AbstractContainerScreen.class)
public interface ContainerBoundsAccessor {
	@Accessor("leftPos")
	int tgg$leftPos();

	@Accessor("topPos")
	int tgg$topPos();

	@Accessor("imageWidth")
	int tgg$imageWidth();

	@Accessor("imageHeight")
	int tgg$imageHeight();
}
