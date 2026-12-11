package com.tggclient.legacy.mixin;

import com.tggclient.legacy.TGGClient;
import net.minecraft.client.options.GameOptions;
import net.minecraft.client.options.KeyBinding;
import org.apache.commons.lang3.ArrayUtils;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * TGGClient's keys join Minecraft's own before the options are read, so they are saved in options.txt and listed in Controls under
 * "TGGClient". Other mods' keys are kept; running twice adds nothing.
 */
@Mixin(GameOptions.class)
public abstract class GameOptionsMixin {
	@Shadow
	public KeyBinding[] keyBindings;

	@Inject(method = "load", at = @At("HEAD"))
	private void tgg$addKeys(CallbackInfo ci) {
		for (KeyBinding key : TGGClient.keys()) {
			if (!ArrayUtils.contains(keyBindings, key)) {
				keyBindings = ArrayUtils.add(keyBindings, key);
			}
		}
	}
}
