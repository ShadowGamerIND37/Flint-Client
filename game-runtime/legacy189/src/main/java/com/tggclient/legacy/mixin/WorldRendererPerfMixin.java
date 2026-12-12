package com.tggclient.legacy.mixin;

import com.tggclient.legacy.perf.EntitySections189;
import com.tggclient.legacy.perf.OpenFaces189;
import java.util.Set;
import net.minecraft.client.render.Culler;
import net.minecraft.client.render.world.WorldRenderer;
import net.minecraft.client.world.ClientWorld;
import net.minecraft.entity.Entity;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Direction;
import net.minecraft.world.chunk.WorldChunk;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.Redirect;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * Three measured wins in 1.8.9's world renderer (R20-PERF189), both drawing exactly what vanilla draws: the entity pass skips the
 * chunk lookup for sections without entities ({@link EntitySections189}), and the visibility walk run every frame while the
 * camera turns reuses one array of the six directions instead of a fresh copy per chunk section visited, and that walk's first step (the faces the camera's own section can be seen
 * out of) is kept while nothing it depends on changes ({@link OpenFaces189}).
 */
@Mixin(WorldRenderer.class)
public abstract class WorldRendererPerfMixin {
	@Unique
	private static final Direction[] TGGCLIENT$DIRECTIONS = Direction.values();

	@Shadow
	private ClientWorld world;

	@Inject(method = "renderEntities", at = @At("HEAD"))
	private void tgg$entitySections(Entity camera, Culler culler, float tickDelta, CallbackInfo ci) {
		EntitySections189.begin(world);
	}

	@Inject(method = "renderEntities", at = @At("RETURN"))
	private void tgg$entitySectionsDone(Entity camera, Culler culler, float tickDelta, CallbackInfo ci) {
		EntitySections189.end();
	}

	@Redirect(method = "renderEntities", at = @At(value = "INVOKE",
		target = "Lnet/minecraft/client/world/ClientWorld;getChunk(Lnet/minecraft/util/math/BlockPos;)Lnet/minecraft/world/chunk/WorldChunk;"))
	private WorldChunk tgg$sectionChunk(ClientWorld clientWorld, BlockPos origin) {
		return EntitySections189.chunk(clientWorld, origin);
	}

	@Inject(method = "getOpenChunkFaces", at = @At("HEAD"), cancellable = true)
	private void tgg$knownFaces(BlockPos pos, CallbackInfoReturnable<Set<Direction>> cir) {
		Set<Direction> known = OpenFaces189.cached(world, pos.getX(), pos.getY(), pos.getZ());
		if (known != null) {
			cir.setReturnValue(known);
		}
	}

	@Inject(method = "getOpenChunkFaces", at = @At("RETURN"))
	private void tgg$rememberFaces(BlockPos pos, CallbackInfoReturnable<Set<Direction>> cir) {
		Set<Direction> found = cir.getReturnValue();
		if (found != null) {
			OpenFaces189.remember(world, pos.getX(), pos.getY(), pos.getZ(), found);
		}
	}

	@Inject(method = "markDirty", at = @At("HEAD"))
	private void tgg$blocksChanged(int minX, int minY, int minZ, int maxX, int maxY, int maxZ, CallbackInfo ci) {
		OpenFaces189.changed(minX, minY, minZ, maxX, maxY, maxZ);
	}

	@Inject(method = "setWorld", at = @At("HEAD"))
	private void tgg$newWorld(ClientWorld newWorld, CallbackInfo ci) {
		OpenFaces189.forget();
	}

	@Inject(method = "reload()V", at = @At("HEAD"))
	private void tgg$reloaded(CallbackInfo ci) {
		OpenFaces189.forget();
	}

	@Redirect(method = "setupRender", at = @At(value = "INVOKE", target = "Lnet/minecraft/util/math/Direction;values()[Lnet/minecraft/util/math/Direction;"))
	private Direction[] tgg$directions() {
		return TGGCLIENT$DIRECTIONS;
	}
}
