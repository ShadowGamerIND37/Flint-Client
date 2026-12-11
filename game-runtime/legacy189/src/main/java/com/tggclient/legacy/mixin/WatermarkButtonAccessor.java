package com.tggclient.legacy.mixin;

import net.minecraft.client.gui.widget.ButtonWidget;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

/** A 1.8.9 button's size, for the TGGClient watermark to keep clear of it ({@code Watermark189}). */
@Mixin(ButtonWidget.class)
public interface WatermarkButtonAccessor {
	@Accessor("width")
	int tgg$width();

	@Accessor("height")
	int tgg$height();
}
