package com.tggclient.legacy.mixin;

import com.tggclient.legacy.TGGClient;
import net.minecraft.entity.living.LivingEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Damage Tint and Particle Changer: the server's entity events (2: a hurt) note when each entity was hurt. */
@Mixin(LivingEntity.class)
public abstract class DamageTintEventMixin {
	@Inject(method = "doEvent", at = @At("HEAD"))
	private void tgg$hurt(byte id, CallbackInfo ci) {
		if (TGGClient.ready()) {
			TGGClient.modules().damageTint.event((LivingEntity) (Object) this, id);
			TGGClient.modules().particleChanger.event((LivingEntity) (Object) this, id);
		}
	}
}
