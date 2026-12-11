package com.tggclient.client.mixin.cosmetics;

import com.mojang.blaze3d.vertex.BufferBuilder;
import com.mojang.blaze3d.vertex.ByteBufferBuilder;
import com.mojang.renderpearl.api.pipeline.PrimitiveTopology;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

/**
 * A batched buffer's state, so the 3D cosmetics write a run of vertices in one go ({@code cosmetics/platform/EntityVertices}),
 * as Sodium's vertex writer does: the same bytes {@code addVertex} would write, without a call per vertex.
 */
@Mixin(BufferBuilder.class)
public interface BufferBuilderCosmeticsAccessor {
	@Accessor("buffer")
	ByteBufferBuilder tgg$buffer();

	@Accessor("vertices")
	int tgg$vertices();

	@Accessor("vertices")
	void tgg$setVertices(int vertices);

	@Accessor("vertexPointer")
	void tgg$setVertexPointer(long pointer);

	@Accessor("elementsToFill")
	int tgg$elementsToFill();

	@Accessor("building")
	boolean tgg$building();

	@Accessor("entityFormat")
	boolean tgg$entityFormat();

	@Accessor("primitiveTopology")
	PrimitiveTopology tgg$topology();
}
