package com.tggclient.client.mixin;

import com.tggclient.client.TGGClient;
import com.tggclient.client.platform.PauseHost;
import com.tggclient.client.ui.screen.VanillaPauseExtras;
import net.minecraft.client.gui.screens.PauseScreen;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * Minecraft's own pause menu, when the player chose it over TGGClient's pause screen: the TGGClient | Vanilla switch at its top right
 * ({@link VanillaPauseExtras}) to go back to TGGClient's. Not while TGGClient lays the menu out out of sight to press its buttons, and
 * not on the pause without a menu (F3 + Esc: no buttons).
 */
@Mixin(PauseScreen.class)
abstract class PauseScreenTGGSwitchMixin extends Screen {
	protected PauseScreenTGGSwitchMixin(Component title) {
		super(title);
	}

	@Inject(method = "init", at = @At("TAIL"))
	private void tgg$addSwitch(CallbackInfo callback) {
		if (PauseHost.probing() || ((Object) this).getClass() != PauseScreen.class || children().isEmpty()) {
			return;
		}
		try {
			addRenderableWidget(VanillaPauseExtras.build(this));
		} catch (RuntimeException | LinkageError e) {
			TGGClient.LOGGER.warn("TGGClient: couldn't add TGGClient's pause screen switch to Minecraft's pause menu", e);
		}
	}
}
