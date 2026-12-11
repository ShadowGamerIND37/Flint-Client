package com.tggclient.legacy.mixin;

import com.tggclient.legacy.TGGClient;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screen.game.inventory.InventoryMenuScreen;
import net.minecraft.inventory.slot.InventorySlot;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * Drop Prevention in an open inventory: throwing a protected item out (the drop key over its slot, or a click outside the window
 * with it held) is stopped before the click is sent.
 */
@Mixin(InventoryMenuScreen.class)
public abstract class InventoryDropMixin {
	@Inject(method = "clickSlot", at = @At("HEAD"), cancellable = true)
	private void tgg$protect(InventorySlot slot, int slotId, int button, int action, CallbackInfo ci) {
		if (!TGGClient.ready()) {
			return;
		}
		try {
			Minecraft mc = Minecraft.getInstance();
			if (mc.player != null && TGGClient.modules().dropPrevention.blockThrow(slot == null ? null : slot.getItem(),
				mc.player.inventory.getCursorItem(), slot == null ? slotId : slotId, action)) {
				ci.cancel();
			}
		} catch (RuntimeException | LinkageError e) {
			TGGClient.fault(TGGClient.modules().dropPrevention, e);
		}
	}
}
