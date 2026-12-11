package com.tggclient.legacy.mixin;

import com.tggclient.legacy.TGGClient;
import com.tggclient.legacy.mods.Chat;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.gui.screen.game.ChatScreen;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Custom Chat's Copy on click in 1.8.9's open chat: right click (or Ctrl + right click) copies the message under the pointer. */
@Mixin(ChatScreen.class)
public abstract class CustomChatScreen189Mixin {
	@Inject(method = "mouseClicked", at = @At("HEAD"), cancellable = true)
	private void tgg$copy(int mouseX, int mouseY, int button, CallbackInfo ci) {
		if (!TGGClient.ready() || button != 1) {
			return;
		}
		Chat chat = TGGClient.modules().chat;
		try {
			Chat.Lines lines = (Chat.Lines) Minecraft.getInstance().gui.getChat();
			if (chat.click(button, Screen.isControlDown(), lines.tgg$lineAt(mouseX, mouseY))) {
				ci.cancel();
			}
		} catch (RuntimeException e) {
			TGGClient.fault(chat, e);
		}
	}
}
