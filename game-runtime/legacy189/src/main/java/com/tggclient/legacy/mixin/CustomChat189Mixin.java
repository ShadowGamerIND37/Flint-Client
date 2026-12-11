package com.tggclient.legacy.mixin;

import com.tggclient.legacy.TGGClient;
import com.tggclient.legacy.mods.Chat;
import java.util.List;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.ChatMessage;
import net.minecraft.client.gui.chat.ChatGui;
import net.minecraft.client.render.TextRenderer;
import net.minecraft.client.render.Window;
import net.minecraft.text.Text;
import net.minecraft.util.math.MathHelper;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Constant;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.ModifyArg;
import org.spongepowered.asm.mixin.injection.ModifyConstant;
import org.spongepowered.asm.mixin.injection.ModifyVariable;
import org.spongepowered.asm.mixin.injection.Redirect;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * Custom Chat in 1.8.9's chat window ({@link Chat}): messages decorated on their way in and their wrapped lines noted, the
 * scrollback kept, the window moved, hidden, slid and coloured, its lines drawn with their timestamp and mention colours, and the
 * open chat's pointer and clicks following the window where it was moved. With the mod off every hook hands back what it got.
 */
@Mixin(ChatGui.class)
public abstract class CustomChat189Mixin implements Chat.Lines {
	@Shadow
	@Final
	private List<ChatMessage> messages;
	@Shadow
	@Final
	private List<ChatMessage> trimmedMessages;
	@Shadow
	private int scroll;

	@Shadow
	public abstract boolean isChatFocused();

	@Shadow
	public abstract float getChatScale();

	@Shadow
	public abstract int getWidth();

	@Shadow
	public abstract int getVisibleLineCount();

	private static Chat tgg$chat() {
		return TGGClient.ready() ? TGGClient.modules().chat : null;
	}

	@ModifyVariable(method = "addMessage(Lnet/minecraft/text/Text;I)V", at = @At("HEAD"), argsOnly = true)
	private Text tgg$incoming(Text message) {
		Chat chat = tgg$chat();
		if (chat == null) {
			return message;
		}
		try {
			return chat.incoming(message, messages, trimmedMessages);
		} catch (RuntimeException e) {
			TGGClient.fault(chat, e);
			return message;
		}
	}

	@Inject(method = "addMessage(Lnet/minecraft/text/Text;IIZ)V", at = @At("RETURN"))
	private void tgg$wrapped(Text text, int id, int ticks, boolean refresh, CallbackInfo ci) {
		Chat chat = tgg$chat();
		if (chat == null) {
			return;
		}
		try {
			chat.wrapped(text, refresh, trimmedMessages, messages, scroll);
		} catch (RuntimeException e) {
			TGGClient.fault(chat, e);
		}
	}

	@ModifyConstant(method = "addMessage(Lnet/minecraft/text/Text;IIZ)V", constant = @Constant(intValue = 100))
	private int tgg$history(int vanilla) {
		Chat chat = tgg$chat();
		return chat == null ? vanilla : chat.historyLimit(vanilla);
	}

	@Inject(method = "render", at = @At("HEAD"), cancellable = true)
	private void tgg$hidden(int ticks, CallbackInfo ci) {
		Chat chat = tgg$chat();
		if (chat != null && chat.hideOnHud(isChatFocused())) {
			ci.cancel();
		}
	}

	@Inject(method = "render", at = @At(value = "INVOKE", target = "Lnet/minecraft/client/render/platform/GlStateManager;scalef(FFF)V", ordinal = 0))
	private void tgg$begin(int ticks, CallbackInfo ci) {
		Chat chat = tgg$chat();
		if (chat != null) {
			chat.beginDraw();
		}
	}

	@Inject(method = "render", at = @At(value = "INVOKE", target = "Lnet/minecraft/client/render/platform/GlStateManager;popMatrix()V"))
	private void tgg$end(int ticks, CallbackInfo ci) {
		Chat chat = tgg$chat();
		if (chat != null) {
			chat.endDraw();
		}
	}

	@Redirect(method = "render", at = @At(value = "INVOKE", target = "Ljava/util/List;get(I)Ljava/lang/Object;"))
	private Object tgg$line(List<?> list, int index) {
		Object line = list.get(index);
		Chat chat = tgg$chat();
		if (chat != null && line instanceof ChatMessage) {
			chat.line((ChatMessage) line);
		}
		return line;
	}

	@ModifyArg(method = "render", at = @At(value = "INVOKE", target = "Lnet/minecraft/client/gui/chat/ChatGui;fill(IIIII)V", ordinal = 0), index = 4)
	private int tgg$background(int color) {
		Chat chat = tgg$chat();
		return chat == null ? color : chat.background(color);
	}

	@Redirect(method = "render", at = @At(value = "INVOKE", target = "Lnet/minecraft/client/render/TextRenderer;drawWithShadow(Ljava/lang/String;FFI)I"))
	private int tgg$draw(TextRenderer font, String text, float x, float y, int color) {
		Chat chat = tgg$chat();
		return chat == null ? font.drawWithShadow(text, x, y, color) : chat.draw(font, text, x, y, color);
	}

	/** The pointer's x and y from the chat's corner (GUI pixels), with the chat moved. */
	@ModifyVariable(method = "getMessageAt", at = @At(value = "STORE", ordinal = 0), index = 6)
	private int tgg$pointerX(int x) {
		Chat chat = tgg$chat();
		return chat == null ? x : chat.mouseX(x);
	}

	@ModifyVariable(method = "getMessageAt", at = @At(value = "STORE", ordinal = 0), index = 7)
	private int tgg$pointerY(int y) {
		Chat chat = tgg$chat();
		return chat == null ? y : chat.mouseY(y);
	}

	/** The chat line under the GUI point ({@code mouseX}, {@code mouseY}: from the top left, as screens get it), or null. */
	@Override
	public ChatMessage tgg$lineAt(int mouseX, int mouseY) {
		if (!isChatFocused()) {
			return null;
		}
		Minecraft mc = Minecraft.getInstance();
		int scaledHeight = new Window(mc).getHeight();
		float chatScale = getChatScale();
		Chat chat = tgg$chat();
		int x = mouseX - 3;
		int y = scaledHeight - mouseY - 1 - 27;
		if (chat != null) {
			x = chat.mouseX(x);
			y = chat.mouseY(y);
		}
		x = MathHelper.floor(x / chatScale);
		y = MathHelper.floor(y / chatScale);
		if (x < 0 || y < 0) {
			return null;
		}
		int visible = Math.min(getVisibleLineCount(), trimmedMessages.size());
		int height = mc.textRenderer.fontHeight;
		if (x > MathHelper.floor(getWidth() / chatScale) || y >= height * visible + visible) {
			return null;
		}
		int index = y / height + scroll;
		return index >= 0 && index < trimmedMessages.size() ? trimmedMessages.get(index) : null;
	}
}
