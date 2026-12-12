package com.tggclient.qa.legacy.mixin;

import com.tggclient.qa.legacy.TGGQa;
import net.minecraft.client.Minecraft;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** One QA step per client tick, before Minecraft handles input. */
@Mixin(Minecraft.class)
public abstract class MinecraftMixin {
	@Inject(method = "tick", at = @At("HEAD"))
	private void tggclientqa$tick(CallbackInfo ci) {
		if (TGGQa.ENABLED) {
			TGGQa.tick((Minecraft) (Object) this);
		}
	}
}
