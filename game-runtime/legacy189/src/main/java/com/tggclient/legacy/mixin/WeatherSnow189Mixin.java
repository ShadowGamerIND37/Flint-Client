package com.tggclient.legacy.mixin;

import com.tggclient.legacy.TGGClient;
import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import net.minecraft.client.render.GameRenderer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

/**
 * Weather Changer's Snow mode on 1.8.9: the columns are drawn as snow in every biome (a dry one included: it "can snow", and
 * every spot is cold enough), and no rain splashes or rain sounds play.
 */
@Mixin(GameRenderer.class)
abstract class WeatherSnow189Mixin {
	private static boolean tgg$snowing() {
		return TGGClient.ready() && TGGClient.modules().weatherChanger.snowing();
	}

	@ModifyExpressionValue(method = "renderSnowAndRain(F)V", at = @At(value = "INVOKE", target = "Lnet/minecraft/world/biome/Biome;isSnowy()Z"))
	private boolean tgg$anyBiome(boolean vanilla) {
		return vanilla || tgg$snowing();
	}

	@ModifyExpressionValue(method = "renderSnowAndRain(F)V", at = @At(value = "INVOKE",
		target = "Lnet/minecraft/world/biome/source/BiomeSource;adjustTemperatureForHeight(FI)F"))
	private float tgg$cold(float vanilla) {
		return tgg$snowing() ? 0.0F : vanilla;
	}

	@ModifyExpressionValue(method = "tickRain()V", at = @At(value = "INVOKE", target = "Lnet/minecraft/world/biome/Biome;isRainy()Z"))
	private boolean tgg$noRainSplashes(boolean vanilla) {
		return vanilla && !tgg$snowing();
	}
}
