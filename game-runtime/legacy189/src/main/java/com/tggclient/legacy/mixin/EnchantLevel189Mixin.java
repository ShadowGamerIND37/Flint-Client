package com.tggclient.legacy.mixin;

import com.tggclient.client.control.feature.EnchantLevels;
import com.tggclient.legacy.TGGClient;
import com.tggclient.legacy.mods.Glint;
import net.minecraft.enchantment.Enchantment;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** Glint's numbers for enchantment levels on 1.8.9: "Sharpness 5" for "Sharpness V" in tooltips when it is on. */
@Mixin(Enchantment.class)
abstract class EnchantLevel189Mixin {
	@Inject(method = "getName(I)Ljava/lang/String;", at = @At("RETURN"), cancellable = true, require = 0)
	private void tgg$numericLevel(int level, CallbackInfoReturnable<String> cir) {
		if (!TGGClient.ready()) {
			return;
		}
		Glint glint = TGGClient.modules().glint;
		try {
			if (glint.enabled() && glint.numericLevels.on() && cir.getReturnValue() != null) {
				cir.setReturnValue(EnchantLevels.numericName(cir.getReturnValue(), level));
			}
		} catch (RuntimeException e) {
			TGGClient.fault(glint, e);
		}
	}
}
