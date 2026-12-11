package com.tggclient.legacy.mixin;

import com.tggclient.legacy.TGGClient;
import net.minecraft.client.entity.living.player.LocalClientPlayerEntity;
import net.minecraft.entity.ItemEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** Drop Prevention: the drop key does nothing while the held item is protected (nothing is sent to the server). */
@Mixin(LocalClientPlayerEntity.class)
public abstract class DropPreventionMixin {
	@Inject(method = "dropItem(Z)Lnet/minecraft/entity/ItemEntity;", at = @At("HEAD"), cancellable = true)
	private void tgg$protect(boolean all, CallbackInfoReturnable<ItemEntity> cir) {
		if (!TGGClient.ready()) {
			return;
		}
		try {
			LocalClientPlayerEntity self = (LocalClientPlayerEntity) (Object) this;
			if (TGGClient.modules().dropPrevention.blockDrop(self.inventory.getSelectedItem())) {
				cir.setReturnValue(null);
			}
		} catch (RuntimeException | LinkageError e) {
			TGGClient.fault(TGGClient.modules().dropPrevention, e);
		}
	}
}
