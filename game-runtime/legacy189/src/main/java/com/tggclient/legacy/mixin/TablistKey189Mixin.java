package com.tggclient.legacy.mixin;

import com.tggclient.legacy.TGGClient;
import net.minecraft.client.gui.GameGui;
import net.minecraft.client.options.KeyBinding;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;

/** Tablist's Toggle tablist on 1.8.9: a tap of the player list key keeps the list open until the next tap. */
@Mixin(GameGui.class)
public abstract class TablistKey189Mixin {
	@Redirect(method = "render", at = @At(value = "INVOKE", target = "Lnet/minecraft/client/options/KeyBinding;isPressed()Z"))
	private boolean tgg$tabKey(KeyBinding key) {
		boolean held = key.isPressed();
		return TGGClient.ready() ? TGGClient.modules().tablist.shown(held) : held;
	}
}
