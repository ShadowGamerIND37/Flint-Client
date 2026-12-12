package com.tggclient.client.mixin.fx;

import com.tggclient.client.control.fx.VisualPolish;
import com.mojang.blaze3d.opengl.GlStateManager;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.LevelRenderer;
import com.mojang.blaze3d.opengl.GlTexture;
import com.mojang.blaze3d.textures.GpuTexture;
import net.minecraft.client.renderer.texture.AbstractTexture;
import net.minecraft.client.renderer.texture.TextureAtlas;
import org.lwjgl.opengl.GL11;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * Visual Polish's sharp textures ({@link VisualPolish}) on Minecraft 1.21.10 (no samplers yet): the block atlas texture's own
 * anisotropy (OpenGL's GL_TEXTURE_MAX_ANISOTROPY, as OptiFine sets it), set before a frame when it changed or the atlas is a
 * new texture; Minecraft's filter calls never touch it. Sodium draws the terrain with the same texture. Off, it goes back to 1
 * (none). Nothing per frame but a lookup and two compares.
 */
@Mixin(LevelRenderer.class)
abstract class TerrainSamplerMixin {
	@Unique
	private static final int TGGCLIENT_MAX_ANISOTROPY = 0x84FE;
	@Unique
	private static final int TGGCLIENT_MAX_ANISOTROPY_LIMIT = 0x84FF;
	/** The graphics card's limit (0: not asked yet, 1: no anisotropic filtering). */
	@Unique
	private static float tgg$limit;
	/** The atlas texture set last (-1: none) and the anisotropy set on it. */
	@Unique
	private int tgg$atlas = -1;
	@Unique
	private int tgg$applied = 1;
	/** The mipmap bias set on it (Crisper distance). */
	@Unique
	private float tgg$bias;

	@Unique
	private static boolean tgg$hooked;

	@Inject(method = "renderLevel", at = @At("HEAD"), require = 0)
	private void tgg$terrainAnisotropy(CallbackInfo ci) {
		if (!tgg$hooked) {
			tgg$hooked = true;
			com.tggclient.client.TGGLog.LOGGER.info("TGGClient Visual Polish: terrain hook on");
		}
		int wanted = VisualPolish.anisotropy();
		AbstractTexture atlas = Minecraft.getInstance().getTextureManager().getTexture(TextureAtlas.LOCATION_BLOCKS);
		GpuTexture texture = atlas.getTexture();
		if (!(texture instanceof GlTexture gl)) {
			return;
		}
		int id = gl.glId();
		if (id == tgg$atlas && wanted == tgg$applied && tgg$bias == VisualPolish.lodBias()) {
			return;
		}
		if (tgg$limit == 0) {
			var caps = org.lwjgl.opengl.GL.getCapabilities();
			tgg$limit = caps.GL_EXT_texture_filter_anisotropic || caps.GL_ARB_texture_filter_anisotropic || caps.OpenGL46
				? Math.max(1, GL11.glGetFloat(TGGCLIENT_MAX_ANISOTROPY_LIMIT)) : 1;
		}
		tgg$atlas = id;
		tgg$applied = wanted;
		if (tgg$limit >= 2) {
			GlStateManager._bindTexture(id);
			GL11.glTexParameterf(GL11.GL_TEXTURE_2D, TGGCLIENT_MAX_ANISOTROPY, VisualPolish.clamp(wanted, tgg$limit));
			com.tggclient.client.TGGLog.LOGGER.info("TGGClient Visual Polish: block atlas {} anisotropy {} (card limit {})", id, VisualPolish.clamp(wanted, tgg$limit), tgg$limit);
		}
		// Crisper distance: the atlas's mipmap bias (a sharper texture level a little sooner; 0 puts Minecraft's back).
		float bias = VisualPolish.lodBias();
		if (bias != tgg$bias) {
			tgg$bias = bias;
			GlStateManager._bindTexture(id);
			GL11.glTexParameterf(GL11.GL_TEXTURE_2D, org.lwjgl.opengl.GL14.GL_TEXTURE_LOD_BIAS, bias);
			com.tggclient.client.TGGLog.LOGGER.info("TGGClient Visual Polish: block atlas {} mipmap bias {}", id, bias);
		}
	}
}
