package com.tggclient.legacy.mixin;

import com.tggclient.legacy.TGGClient;
import net.minecraft.client.render.entity.EntityRenderDispatcher;
import net.minecraft.entity.Entity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Hitbox: while the mod is on, each F3+B hitbox Minecraft would draw is drawn the mod's way instead. */
@Mixin(EntityRenderDispatcher.class)
public abstract class HitboxMixin {
	@Inject(method = "renderHitbox(Lnet/minecraft/entity/Entity;DDDFF)V", at = @At("HEAD"), cancellable = true)
	private void tgg$hitbox(Entity entity, double x, double y, double z, float yaw, float tickDelta, CallbackInfo ci) {
		if (TGGClient.ready() && TGGClient.modules().hitbox.enabled()) {
			ci.cancel();
			try {
				TGGClient.modules().hitbox.draw(entity, x, y, z, tickDelta);
			} catch (RuntimeException e) {
				TGGClient.fault(TGGClient.modules().hitbox, e);
			}
		}
	}
}
