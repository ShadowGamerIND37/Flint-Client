package com.tggclient.client.mixin.feature;

import com.tggclient.client.control.platform.Mc263LookMods;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.mojang.blaze3d.pipeline.RenderTarget;
import net.minecraft.client.renderer.LevelRenderer;
import net.minecraft.client.renderer.PostChain;
import net.minecraft.client.renderer.texture.TextureManager;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.packs.resources.ResourceManager;
import org.jspecify.annotations.Nullable;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * Mob Overlay's outline thickness on Minecraft 1.19.2: Minecraft's outline effect blurs its edge by a fixed radius; while Mob
 * Overlay outlines mobs, the same effect with another radius (TGGClient's copies, shaders/post/entity_outline_rN.json, whose blur
 * program reads its radius) is made instead when the level renderer sets the outline up, and set up again once the
 * thickness changes. If TGGClient's can't load, Minecraft's is. 1.19.2 makes the chain from the resource manager itself.
 */
@Mixin(LevelRenderer.class)
abstract class OutlineChainMixin {
	@Unique
	private static final ResourceLocation TGGCLIENT$VANILLA = new ResourceLocation("entity_outline");

	/** The chain TGGClient last set up (Minecraft's own id when none of TGGClient's). */
	@Unique
	private @Nullable ResourceLocation tgg$chain;

	@Shadow
	public abstract void initOutline();

	@Shadow
	private @Nullable PostChain entityEffect;

	@WrapOperation(method = "initOutline", at = @At(value = "NEW", target = "net/minecraft/client/renderer/PostChain"))
	private PostChain tgg$thickness(TextureManager textures, ResourceManager resources, RenderTarget main, ResourceLocation id,
		Operation<PostChain> original) {
		ResourceLocation wanted = Mc263LookMods.outlineChain(TGGCLIENT$VANILLA);
		tgg$chain = wanted;
		if (!wanted.equals(TGGCLIENT$VANILLA)) {
			try {
				return original.call(textures, resources, main, new ResourceLocation(wanted.getNamespace(), "shaders/post/" + wanted.getPath() + ".json"));
			} catch (Exception e) {
				// TGGClient's chain didn't load (a resource pack replaced the program, a driver refused it): Minecraft's own.
				com.tggclient.client.TGGClient.LOGGER.warn("TGGClient: the outline thickness {} didn't load; Minecraft's outline is used", wanted, e);
			}
		}
		return original.call(textures, resources, main, id);
	}

	/** Each client tick: a thickness change sets the outline up again with its chain. */
	@Inject(method = "tick", at = @At("TAIL"))
	private void tgg$thicknessChanged(CallbackInfo callback) {
		if (tgg$chain != null && entityEffect != null && !Mc263LookMods.outlineChain(TGGCLIENT$VANILLA).equals(tgg$chain)) {
			initOutline();
		}
	}
}
