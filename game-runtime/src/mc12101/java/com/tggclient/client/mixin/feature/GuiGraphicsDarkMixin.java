package com.tggclient.client.mixin.feature;

import com.tggclient.client.control.platform.Mc263DarkMode;
import com.mojang.blaze3d.systems.RenderSystem;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.resources.ResourceLocation;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.ModifyVariable;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * Dark Mode on Minecraft 1.21.1: Minecraft's GUI sprites and textures drawn in its shade, and its dark grey menu text
 * (inventory titles and labels) in light grey so it reads on them. 1.21.1 has no colour on a sprite or texture draw: the
 * shade goes on the shader colour for the length of the draw (on top of any tint already set) and is put back after.
 */
@Mixin(GuiGraphics.class)
abstract class GuiGraphicsDarkMixin {
	@Unique
	private final float[] tgg$saved = new float[4];
	@Unique
	private int tgg$depth;
	@Unique
	private boolean tgg$shaded;

	@Unique
	private void tgg$shade(int argb) {
		if (tgg$depth++ > 0 || argb == -1) {
			return;
		}
		float[] now = RenderSystem.getShaderColor();
		System.arraycopy(now, 0, tgg$saved, 0, 4);
		RenderSystem.setShaderColor(now[0] * (argb >> 16 & 0xFF) / 255.0F, now[1] * (argb >> 8 & 0xFF) / 255.0F, now[2] * (argb & 0xFF) / 255.0F,
			now[3] * (argb >>> 24) / 255.0F);
		tgg$shaded = true;
	}

	@Unique
	private void tgg$unshade() {
		if (--tgg$depth > 0) {
			return;
		}
		tgg$depth = 0;
		if (tgg$shaded) {
			tgg$shaded = false;
			RenderSystem.setShaderColor(tgg$saved[0], tgg$saved[1], tgg$saved[2], tgg$saved[3]);
		}
	}

	@Inject(method = "blitSprite(Lnet/minecraft/resources/ResourceLocation;IIIII)V", at = @At("HEAD"))
	private void tgg$sprite(ResourceLocation sprite, int x, int y, int z, int w, int h, CallbackInfo callback) {
		tgg$shade(Mc263DarkMode.sprite(sprite, -1));
	}

	@Inject(method = "blitSprite(Lnet/minecraft/resources/ResourceLocation;IIIII)V", at = @At("RETURN"))
	private void tgg$spriteEnd(ResourceLocation sprite, int x, int y, int z, int w, int h, CallbackInfo callback) {
		tgg$unshade();
	}

	@Inject(method = "blitSprite(Lnet/minecraft/resources/ResourceLocation;IIIIIIIII)V", at = @At("HEAD"))
	private void tgg$spritePart(ResourceLocation sprite, int tw, int th, int u, int v, int x, int y, int z, int w, int h, CallbackInfo callback) {
		tgg$shade(Mc263DarkMode.sprite(sprite, -1));
	}

	@Inject(method = "blitSprite(Lnet/minecraft/resources/ResourceLocation;IIIIIIIII)V", at = @At("RETURN"))
	private void tgg$spritePartEnd(ResourceLocation sprite, int tw, int th, int u, int v, int x, int y, int z, int w, int h,
		CallbackInfo callback) {
		tgg$unshade();
	}

	@Inject(method = "blit(Lnet/minecraft/resources/ResourceLocation;IIIIIIIFFII)V", at = @At("HEAD"))
	private void tgg$texture(ResourceLocation texture, int x0, int x1, int y0, int y1, int z, int w, int h, float u, float v, int tw, int th,
		CallbackInfo callback) {
		tgg$shade(Mc263DarkMode.texture(texture, -1));
	}

	@Inject(method = "blit(Lnet/minecraft/resources/ResourceLocation;IIIIIIIFFII)V", at = @At("RETURN"))
	private void tgg$textureEnd(ResourceLocation texture, int x0, int x1, int y0, int y1, int z, int w, int h, float u, float v, int tw, int th,
		CallbackInfo callback) {
		tgg$unshade();
	}

	@ModifyVariable(method = "drawString(Lnet/minecraft/client/gui/Font;Ljava/lang/String;IIIZ)I", at = @At("HEAD"), argsOnly = true, ordinal = 2)
	private int tgg$string(int color) {
		return Mc263DarkMode.label(color);
	}

	@ModifyVariable(method = "drawString(Lnet/minecraft/client/gui/Font;Lnet/minecraft/util/FormattedCharSequence;IIIZ)I", at = @At("HEAD"),
		argsOnly = true, ordinal = 2)
	private int tgg$sequence(int color) {
		return Mc263DarkMode.label(color);
	}

	@ModifyVariable(method = "drawString(Lnet/minecraft/client/gui/Font;Lnet/minecraft/network/chat/Component;IIIZ)I", at = @At("HEAD"),
		argsOnly = true, ordinal = 2)
	private int tgg$component(int color) {
		return Mc263DarkMode.label(color);
	}
}
