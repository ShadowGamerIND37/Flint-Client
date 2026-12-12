package com.tggclient.qa.legacy.mixin;

import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.gui.screen.menu.GameMenuScreen;
import net.minecraft.client.gui.widget.ButtonWidget;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * With {@code -Dtggclientqa.pauseButton=true}: a stand-in for another mod's pause button (as Flashback and Replay Mod add theirs): a
 * 20 x 20 icon button right of Minecraft's column, on its second row, answered in the pause menu's own {@code buttonClicked}. Each
 * press flips its icon and is logged ("QA pause button pressed N"), so a tour sees the real button work from TGGClient's pause screen.
 */
@Mixin(GameMenuScreen.class)
abstract class QaPauseButtonMixin extends Screen {
	private static final int ID = 9417;
	private static int presses;

	@Inject(method = "init", at = @At("TAIL"))
	private void tggclientqa$addButton(CallbackInfo callback) {
		if (Boolean.getBoolean("tggclientqa.pauseButton")) {
			this.buttons.add(new ButtonWidget(ID, this.width / 2 + 104, this.height / 4 + 48 - 16, 20, 20, presses % 2 == 0 ? "\u25CF" : "\u25A0"));
		}
	}

	@Inject(method = "buttonClicked", at = @At("HEAD"), cancellable = true)
	private void tggclientqa$pressed(ButtonWidget button, CallbackInfo callback) {
		if (button.id == ID) {
			presses++;
			button.message = presses % 2 == 0 ? "\u25CF" : "\u25A0";
			System.out.println("QA pause button pressed " + presses);
			callback.cancel();
		}
	}
}
