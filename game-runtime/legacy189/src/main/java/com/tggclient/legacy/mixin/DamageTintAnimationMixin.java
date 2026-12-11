package com.tggclient.legacy.mixin;

import com.tggclient.legacy.TGGClient;
import net.minecraft.client.Minecraft;
import net.minecraft.client.network.handler.ClientPlayNetworkHandler;
import net.minecraft.network.packet.s2c.play.EntityAnimationS2CPacket;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * Damage Tint: the server's critical hit particles (animation 4) on an entity mark its hit as a critical one. At the return: the
 * network thread's first call hands the packet to the game thread by throwing before the body.
 */
@Mixin(ClientPlayNetworkHandler.class)
public abstract class DamageTintAnimationMixin {
	@Inject(method = "handleEntityAnimation", at = @At("RETURN"))
	private void tgg$crit(EntityAnimationS2CPacket packet, CallbackInfo ci) {
		Minecraft mc = Minecraft.getInstance();
		if (packet.getAction() == 4 && TGGClient.ready() && mc.world != null) {
			TGGClient.modules().damageTint.crit(mc.world.getEntity(packet.getId()));
		}
	}
}
