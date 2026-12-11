package com.tggclient.legacy.mixin.cosmetics;

import com.tggclient.legacy.cosmetics.Cosmetics189;
import net.minecraft.client.Minecraft;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** After each frame: the 3D cosmetics' per-frame budgets start again. */
@Mixin(Minecraft.class)
abstract class MinecraftCosmeticsMixin {
	@Inject(method = "runGame", at = @At("TAIL"))
	private void tgg$frame(CallbackInfo ci) {
		Cosmetics189.frame();
		com.tggclient.legacy.ui.MenuBlur189.endFrame();
	}
}
