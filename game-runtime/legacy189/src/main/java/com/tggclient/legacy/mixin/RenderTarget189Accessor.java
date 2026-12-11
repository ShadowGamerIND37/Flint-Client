package com.tggclient.legacy.mixin;

import net.minecraft.client.Minecraft;
import net.minecraft.client.render.pipeline.RenderTarget;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

/**
 * Minecraft's main render target, swapped by Visual Polish's Render quality (SuperSample189) for its larger one while the world
 * is drawn. Its own accessor, not POV's: a release built without Recap merges none of the pov mixins (TGGFeatures.recapMixin).
 */
@Mixin(Minecraft.class)
public interface RenderTarget189Accessor {
	@Accessor("renderTarget")
	RenderTarget tgg$renderTarget();

	@Accessor("renderTarget")
	void tgg$setRenderTarget(RenderTarget target);
}
