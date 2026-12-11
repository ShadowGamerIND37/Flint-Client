package com.tggclient.legacy.mixin.pov;

import java.util.Set;
import net.minecraft.client.render.world.ChunkRenderDispatcher;
import net.minecraft.client.render.world.RenderChunk;
import net.minecraft.client.render.world.WorldRenderer;
import net.minecraft.client.world.ClientWorld;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

/** POV on 1.8.9: which world the renderer draws, and its chunk meshes still to build (an export builds them before a frame). */
@Mixin(WorldRenderer.class)
public interface PovWorldRendererAccess {
	@Accessor("world")
	ClientWorld tgg$povWorld();

	@Accessor("dirtyChunks")
	Set<RenderChunk> tgg$povDirty();

	@Accessor("chunkRenderDispatcher")
	ChunkRenderDispatcher tgg$povDispatcher();
}
