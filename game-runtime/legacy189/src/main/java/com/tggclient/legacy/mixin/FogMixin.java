package com.tggclient.legacy.mixin;

import com.tggclient.client.control.feature.FogPlan;
import com.tggclient.legacy.TGGClient;
import com.tggclient.legacy.mods.FogCustomizer;
import net.minecraft.block.Block;
import net.minecraft.block.material.Material;
import net.minecraft.client.Minecraft;
import net.minecraft.client.render.GameRenderer;
import net.minecraft.client.render.platform.GlStateManager;
import net.minecraft.entity.Entity;
import net.minecraft.entity.living.LivingEntity;
import net.minecraft.entity.living.effect.StatusEffect;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.ModifyArg;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * Fog Customizer: notes the fog 1.8.9's {@code setupFog} sets (linear start and end, exponential density) and, once it is set
 * up, puts the mod's in its place; the fog colour in the open after {@code setupClearColor}. Off: nothing but the notes.
 */
@Mixin(GameRenderer.class)
public abstract class FogMixin {
	@Shadow
	private Minecraft minecraft;
	@Shadow
	private float fogRed;
	@Shadow
	private float fogGreen;
	@Shadow
	private float fogBlue;
	@Unique
	private float tgg$start;
	@Unique
	private float tgg$end;
	@Unique
	private float tgg$density;

	@ModifyArg(method = "setupFog(IF)V", at = @At(value = "INVOKE", target = "Lnet/minecraft/client/render/platform/GlStateManager;fogStart(F)V"))
	private float tgg$noteStart(float start) {
		tgg$start = start;
		return start;
	}

	@ModifyArg(method = "setupFog(IF)V", at = @At(value = "INVOKE", target = "Lnet/minecraft/client/render/platform/GlStateManager;fogEnd(F)V"))
	private float tgg$noteEnd(float end) {
		tgg$end = end;
		return end;
	}

	@ModifyArg(method = "setupFog(IF)V", at = @At(value = "INVOKE", target = "Lnet/minecraft/client/render/platform/GlStateManager;fogDensity(F)V"))
	private float tgg$noteDensity(float density) {
		tgg$density = density;
		return density;
	}

	@Inject(method = "setupFog(IF)V", at = @At(value = "INVOKE", target = "Lnet/minecraft/client/render/platform/GlStateManager;enableColorMaterial()V"))
	private void tgg$fog(int pass, float tickDelta, CallbackInfo ci) {
		if (pass == -1 || !TGGClient.ready() || !TGGClient.modules().fogCustomizer.enabled() || minecraft.world == null) {
			return;
		}
		FogCustomizer mod = TGGClient.modules().fogCustomizer;
		try {
			Entity camera = minecraft.getCamera();
			boolean blind = camera instanceof LivingEntity && ((LivingEntity) camera).hasStatusEffect(StatusEffect.BLINDNESS);
			float[] fog = mod.plan(tgg$medium(camera, tickDelta), blind, minecraft.world.dimension.getId(), tgg$start, tgg$end,
				tgg$density);
			if (fog != null) {
				GlStateManager.fogMode(9729);
				GlStateManager.fogStart(fog[0]);
				GlStateManager.fogEnd(fog[1]);
			}
		} catch (RuntimeException e) {
			TGGClient.fault(mod, e);
		}
	}

	@Inject(method = "setupClearColor(F)V", at = @At("TAIL"))
	private void tgg$fogColor(float tickDelta, CallbackInfo ci) {
		if (!TGGClient.ready() || !TGGClient.modules().fogCustomizer.enabled() || minecraft.world == null) {
			return;
		}
		FogCustomizer mod = TGGClient.modules().fogCustomizer;
		try {
			if (mod.overridesColor(tgg$medium(minecraft.getCamera(), tickDelta))) {
				int rgb = mod.color.rgb();
				fogRed = ((rgb >> 16) & 255) / 255F;
				fogGreen = ((rgb >> 8) & 255) / 255F;
				fogBlue = (rgb & 255) / 255F;
				GlStateManager.clearColor(fogRed, fogGreen, fogBlue, 0.0F);
			}
		} catch (RuntimeException e) {
			TGGClient.fault(mod, e);
		}
	}

	@Unique
	private FogPlan.Medium tgg$medium(Entity camera, float tickDelta) {
		Block block = net.minecraft.client.render.Camera.getBlockInside(minecraft.world, camera, tickDelta);
		Material material = block.getMaterial();
		return material == Material.WATER ? FogPlan.Medium.WATER : material == Material.LAVA ? FogPlan.Medium.LAVA : FogPlan.Medium.AIR;
	}
}
