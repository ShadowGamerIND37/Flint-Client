package com.tggclient.legacy.mixin;

import com.tggclient.legacy.TGGClient;
import com.tggclient.legacy.Marks;
import net.minecraft.client.render.TextRenderer;
import net.minecraft.client.render.entity.EntityRenderer;
import net.minecraft.entity.Entity;
import net.minecraft.entity.living.player.PlayerEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyArg;
import org.spongepowered.asm.mixin.injection.ModifyVariable;
import org.spongepowered.asm.mixin.injection.Redirect;

/** Nametags: the plate's darkness (or none), a shadow under the name, and the TGGClient mark before a TGGClient player's name. */
@Mixin(EntityRenderer.class)
public abstract class EntityRendererMixin {
	private static final String TAG = "renderNameTag(Lnet/minecraft/entity/Entity;Ljava/lang/String;DDDI)V";

	/** A TGGClient player's name gets the mark's room (Marks): the plate is measured with it. */
	@ModifyVariable(method = TAG, at = @At("HEAD"), argsOnly = true)
	private String tgg$markName(String name, Entity entity, String sameName, double dx, double dy, double dz, int maxDistance) {
		if (TGGClient.ready() && entity == net.minecraft.client.Minecraft.getInstance().player) {
			// Streamer Mode: your own nametag (third person) with the name you show.
			name = TGGClient.modules().streamerMode.ownName(name);
		}
		return TGGClient.ready() && entity instanceof PlayerEntity
			? TGGClient.modules().hypixel.statsPrefix(entity.getUuid(), false) + Marks.mark(entity.getUuid(), name) : name;
	}

	@ModifyArg(method = TAG, at = @At(value = "INVOKE", target = "Lnet/minecraft/client/render/vertex/BufferBuilder;color(FFFF)Lnet/minecraft/client/render/vertex/BufferBuilder;"), index = 3)
	private float tgg$plate(float alpha) {
		return TGGClient.ready() ? TGGClient.modules().nametags.plateAlpha(alpha) : alpha;
	}

	/** The faint name seen through walls (drawn first): its mark as faint. */
	@Redirect(method = TAG, at = @At(value = "INVOKE", target = "Lnet/minecraft/client/render/TextRenderer;draw(Ljava/lang/String;III)I", ordinal = 0))
	private int tgg$seeThrough(TextRenderer font, String text, int x, int y, int color) {
		return Marks.draw(font, text, x, y, color, false);
	}

	/** The name drawn last (in front of everything, after the see-through pass), with its mark. */
	@Redirect(method = TAG, at = @At(value = "INVOKE", target = "Lnet/minecraft/client/render/TextRenderer;draw(Ljava/lang/String;III)I", ordinal = 1))
	private int tgg$name(TextRenderer font, String text, int x, int y, int color) {
		boolean shadow = TGGClient.ready() && TGGClient.modules().nametags.enabled() && TGGClient.modules().nametags.shadow.on();
		return Marks.draw(font, text, x, y, color, shadow);
	}
}
