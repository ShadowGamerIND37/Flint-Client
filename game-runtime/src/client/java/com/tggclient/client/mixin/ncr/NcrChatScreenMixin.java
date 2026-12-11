package com.tggclient.client.mixin.ncr;

import com.tggclient.client.control.model.mods.ServerMods.NoChatReports;
import com.tggclient.client.control.platform.Mc263ChatSafety;
import com.tggclient.client.ui.screen.ChatSafetyScreens;
import com.tggclient.client.ui.widget.SpriteButton;
import net.minecraft.client.gui.ComponentPath;
import net.minecraft.client.gui.components.events.GuiEventListener;
import net.minecraft.client.gui.screens.ChatScreen;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import org.jspecify.annotations.Nullable;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * No Chat Reports in the chat screen: the safety status button (bottom right; it never takes the focus from the input), the
 * first message held back in Always mode until signing starts, and the last message kept to send again once signing does.
 *
 * <p>Adapted from No Chat Reports (Aizistral, WTFPL; META-INF/licenses/WTFPL-NoChatReports.txt).
 */
@Mixin(ChatScreen.class)
abstract class NcrChatScreenMixin extends Screen {
	@Unique
	private @Nullable SpriteButton tgg$safety;

	protected NcrChatScreenMixin(Component title) {
		super(title);
	}

	@Inject(method = "init", at = @At("HEAD"))
	private void tgg$safetyButton(CallbackInfo callback) {
		tgg$safety = null;
		if (Mc263ChatSafety.enabled() && Mc263ChatSafety.bool(NoChatReports.SHOW_SAFETY)) {
			tgg$safety = addRenderableWidget(ChatSafetyScreens.safetyButton(width, height));
		}
	}

	@Inject(method = "handleChatInput", at = @At("HEAD"), cancellable = true)
	private void tgg$holdForSigning(String message, boolean addToHistory, CallbackInfo callback) {
		if (Mc263ChatSafety.chatInput(((ChatScreen) (Object) this).normalizeChatMessage(message))) {
			callback.cancel();
		}
	}

	@Inject(method = "normalizeChatMessage", at = @At("RETURN"))
	private void tgg$lastMessage(String message, CallbackInfoReturnable<String> callback) {
		Mc263ChatSafety.lastMessage(callback.getReturnValue());
	}

	@Override
	protected void changeFocus(ComponentPath path) {
		ComponentPath leaf = path;
		while (leaf instanceof ComponentPath.Path node && leaf != node.childPath()) {
			leaf = node.childPath();
		}
		if (tgg$safety == null || leaf.component() != tgg$safety) {
			super.changeFocus(path);
		}
	}

	@Override
	public void setFocused(@Nullable GuiEventListener listener) {
		if (tgg$safety == null || listener != tgg$safety) {
			super.setFocused(listener);
		}
	}
}
