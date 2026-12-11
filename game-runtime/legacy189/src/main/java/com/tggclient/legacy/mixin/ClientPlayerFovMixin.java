package com.tggclient.legacy.mixin;

import com.tggclient.legacy.TGGClient;
import net.minecraft.client.entity.living.player.ClientPlayerEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** FOV Changer: the player's FOV modifier with each of Minecraft's parts scaled (vanilla's whenever the mod is off). */
@Mixin(ClientPlayerEntity.class)
public abstract class ClientPlayerFovMixin {
	@Inject(method = "getFovModifier()F", at = @At("HEAD"), cancellable = true)
	private void tgg$fovChanger(CallbackInfoReturnable<Float> cir) {
		if (TGGClient.ready() && TGGClient.modules().fovChanger.enabled()) {
			try {
				cir.setReturnValue(TGGClient.modules().fovChanger.modifier((ClientPlayerEntity) (Object) this));
			} catch (RuntimeException e) {
				TGGClient.fault(TGGClient.modules().fovChanger, e);
			}
		}
	}
}
