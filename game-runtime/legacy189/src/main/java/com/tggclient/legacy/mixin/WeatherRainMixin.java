package com.tggclient.legacy.mixin;

import com.tggclient.legacy.TGGClient;
import com.tggclient.legacy.mods.WeatherChanger;
import net.minecraft.client.render.GameRenderer;
import net.minecraft.client.render.vertex.BufferBuilder;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;

/** Weather Changer: the rain and snow columns in its colour (white is Minecraft's own). */
@Mixin(GameRenderer.class)
public abstract class WeatherRainMixin {
	@Redirect(method = "renderSnowAndRain(F)V", at = @At(value = "INVOKE",
		target = "Lnet/minecraft/client/render/vertex/BufferBuilder;color(FFFF)Lnet/minecraft/client/render/vertex/BufferBuilder;"))
	private BufferBuilder tgg$rainColor(BufferBuilder buffer, float r, float g, float b, float a) {
		if (TGGClient.ready() && TGGClient.modules().weatherChanger.enabled()) {
			WeatherChanger w = TGGClient.modules().weatherChanger;
			return buffer.color(w.tint(0, r), w.tint(1, g), w.tint(2, b), a);
		}
		return buffer.color(r, g, b, a);
	}
}
