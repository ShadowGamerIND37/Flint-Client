package com.tggclient.legacy.mixin;

import com.tggclient.client.platform.HudData;
import com.tggclient.legacy.TGGClient;
import net.minecraft.client.gui.GameGui;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Damage Tint: the screen's edges, under the rest of the HUD (after Minecraft's vignette, before the pumpkin blur). */
@Mixin(GameGui.class)
public abstract class DamageTintGuiMixin {
	@Inject(method = "render", at = @At(value = "INVOKE", target = "Lnet/minecraft/entity/living/player/PlayerInventory;getArmor(I)Lnet/minecraft/item/ItemStack;"))
	private void tgg$damageTint(float tickDelta, CallbackInfo ci) {
		if (TGGClient.ready() && TGGClient.modules().damageTint.enabled()) {
			try {
				TGGClient.modules().damageTint.draw(HudData.guiWidth(), HudData.guiHeight(), tickDelta);
			} catch (RuntimeException e) {
				TGGClient.fault(TGGClient.modules().damageTint, e);
			}
		}
	}
}
