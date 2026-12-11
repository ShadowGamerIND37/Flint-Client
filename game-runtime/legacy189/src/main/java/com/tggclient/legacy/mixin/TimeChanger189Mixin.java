package com.tggclient.legacy.mixin;

import com.tggclient.legacy.TGGClient;
import net.minecraft.client.world.ClientWorld;
import net.minecraft.world.World;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyArg;

/**
 * Time Changer on 1.8.9 ({@code mods.TimeChanger}): the clock the client world's celestial angle is worked out from, which the
 * sky, sun, moon, stars, sky light, fog and cloud colours all read, and the clock its moon phase is worked out from. The
 * integrated server's worlds keep their own.
 */
@Mixin(World.class)
abstract class TimeChanger189Mixin {
	@ModifyArg(method = "getTimeOfDay(F)F", at = @At(value = "INVOKE", target = "Lnet/minecraft/world/dimension/Dimension;getTimeOfDay(JF)F"), index = 0)
	private long tgg$skyTime(long ticks) {
		return tgg$sky(ticks);
	}

	@ModifyArg(method = "getMoonPhase()I", at = @At(value = "INVOKE", target = "Lnet/minecraft/world/dimension/Dimension;getMoonPhase(J)I"), index = 0,
		require = 0)
	private long tgg$moonTime(long ticks) {
		return tgg$sky(ticks);
	}

	private long tgg$sky(long ticks) {
		if (!((Object) this instanceof ClientWorld) || !TGGClient.ready()) {
			return ticks;
		}
		try {
			return TGGClient.modules().timeChanger.skyTicks(ticks);
		} catch (RuntimeException e) {
			TGGClient.fault(TGGClient.modules().timeChanger, e);
			return ticks;
		}
	}
}
