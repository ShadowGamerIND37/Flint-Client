package com.tggclient.client.compat.render;

import net.minecraft.resources.ResourceLocation;

/**
 * Minecraft 1.19.2's FontManager as its reload listener (an anonymous class, mixin.FontManagerReloadMixin) asks it; added by
 * mixin.FontManagerMixin.
 */
public interface FontManagerBridge {
	/** Whether a font set by that name exists now. */
	boolean tgg$hasFontSet(ResourceLocation id);

	/**
	 * After a reload dropped every font set: closes the glyph providers TGGClient's sets were made with (those a set still held
	 * were closed with it) and forgets which TGGClient fonts failed to load.
	 */
	void tgg$reloaded();
}
