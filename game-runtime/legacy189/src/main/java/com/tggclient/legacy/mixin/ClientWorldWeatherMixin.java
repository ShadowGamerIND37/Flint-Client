package com.tggclient.legacy.mixin;

import com.tggclient.legacy.TGGClient;
import net.minecraft.client.world.ClientWorld;
import net.minecraft.world.World;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** Weather Changer: the client world's rain and thunder as the sky, rain and snow read them; the server's worlds keep their own. */
@Mixin(World.class)
public abstract class ClientWorldWeatherMixin {
	@Inject(method = "getRain(F)F", at = @At("RETURN"), cancellable = true)
	private void tgg$rain(float tickDelta, CallbackInfoReturnable<Float> cir) {
		if ((Object) this instanceof ClientWorld && TGGClient.ready() && TGGClient.modules().weatherChanger.enabled()) {
			cir.setReturnValue(TGGClient.modules().weatherChanger.rain(cir.getReturnValueF()));
		}
	}

	@Inject(method = "getThunder(F)F", at = @At("RETURN"), cancellable = true)
	private void tgg$thunder(float tickDelta, CallbackInfoReturnable<Float> cir) {
		if ((Object) this instanceof ClientWorld && TGGClient.ready() && TGGClient.modules().weatherChanger.enabled()) {
			cir.setReturnValue(TGGClient.modules().weatherChanger.thunder(cir.getReturnValueF()));
		}
	}
}
