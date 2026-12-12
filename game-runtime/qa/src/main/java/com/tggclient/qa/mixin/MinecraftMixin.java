package com.tggclient.qa.mixin;

import com.tggclient.qa.TGGQa;
import net.minecraft.client.Minecraft;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** After each client tick, the tour's next step (client thread, 20 times a second). */
@Mixin(Minecraft.class)
abstract class MinecraftMixin {
	@Inject(method = "tick()V", at = @At("TAIL"), require = 1)
	private void tggclientqa$tick(CallbackInfo ci) {
		if (TGGQa.ENABLED) {
			TGGQa.tick((Minecraft) (Object) this);
		}
	}

	/** Each rendered frame, for the "frames" step (QaFrames). */
	@Inject(method = "runTick", at = @At("HEAD"), require = 0)
	private void tggclientqa$frame(CallbackInfo ci) {
		if (TGGQa.ENABLED) {
			com.tggclient.qa.QaFrames.frame((Minecraft) (Object) this);
		}
	}
}
