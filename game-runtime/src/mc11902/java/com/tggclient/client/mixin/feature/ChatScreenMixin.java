package com.tggclient.client.mixin.feature;

import com.tggclient.client.compat.GuiGraphics;
import com.tggclient.client.compat.input.CharacterEvent;
import com.tggclient.client.compat.input.Events;
import com.tggclient.client.compat.input.KeyEvent;
import com.tggclient.client.control.hud.render.HudRenderer;
import com.tggclient.client.control.platform.Mc263ChatScreen;
import com.llamalad7.mixinextras.injector.v2.WrapWithCondition;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.screens.ChatScreen;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * Chat's screen on Minecraft 1.19.2: its tabs and search box, the input bar sliding up into place, keys and clicks for them,
 * and messages TGGClient answers itself; the HUD's own buttons (Music Player's) under the pointer. 1.19.2 hands input over as raw
 * values, draws the screen in render (with the chat preview in place of the command suggestions while one shows), keeps a
 * widget's place in public fields, and answers whether a sent message closes the screen.
 */
@Mixin(ChatScreen.class)
abstract class ChatScreenMixin extends Screen {
	@Shadow
	protected EditBox input;
	@Unique
	private long tgg$openedAt;
	@Unique
	private int tgg$inputY;
	@Unique
	private int tgg$slide;
	/** Whether Chat's search box has the keys (TGGClient took them from the input box: it is unfocused after TGGClient's key or click). */
	@Unique
	private boolean tgg$searching;

	protected ChatScreenMixin(Component title) {
		super(title);
	}

	@Inject(method = "init", at = @At("TAIL"))
	private void tgg$opened(CallbackInfo callback) {
		if (tgg$openedAt == 0) {
			tgg$openedAt = net.minecraft.Util.getMillis();
		}
		tgg$inputY = input.y;
		tgg$searching = false;
		Mc263ChatScreen.opened(input, width, height);
	}

	@Inject(method = "removed", at = @At("HEAD"))
	private void tgg$closed(CallbackInfo callback) {
		Mc263ChatScreen.closed();
	}

	@Inject(method = "onEdited", at = @At("TAIL"))
	private void tgg$edited(String value, CallbackInfo callback) {
		Mc263ChatScreen.edited(input, value);
	}

	@Inject(method = "keyPressed", at = @At("HEAD"), cancellable = true)
	private void tgg$key(int key, int scancode, int modifiers, CallbackInfoReturnable<Boolean> callback) {
		if (Mc263ChatScreen.key(input, new KeyEvent(key, scancode, modifiers))) {
			tgg$searching = !input.isFocused();
			callback.setReturnValue(true);
		}
	}

	@Inject(method = "mouseClicked", at = @At("HEAD"), cancellable = true)
	private void tgg$click(double x, double y, int button, CallbackInfoReturnable<Boolean> callback) {
		// The HUD's own buttons first (Music Player's), then Chat's tabs, search and copying.
		if (HudRenderer.chatClick(x, y, button)) {
			callback.setReturnValue(true);
			return;
		}
		boolean used = Mc263ChatScreen.click(input, Events.mouse(x, y, button));
		tgg$searching = !input.isFocused();
		if (used) {
			callback.setReturnValue(true);
		}
	}

	@Override
	public boolean charTyped(char c, int modifiers) {
		return Mc263ChatScreen.typed(new CharacterEvent(c, modifiers)) || super.charTyped(c, modifiers);
	}

	/** Chat Shortcuts: the typed shortcuts grown into their text before anything else sees the message. */
	@org.spongepowered.asm.mixin.injection.ModifyVariable(method = "handleChatInput", at = @At("HEAD"), argsOnly = true, ordinal = 0)
	private String tgg$shortcuts(String message) {
		return Mc263ChatScreen.shortcuts(message);
	}

	/** A message TGGClient answers itself is used up: true, so the screen closes as after any sent message. */
	@Inject(method = "handleChatInput", at = @At("HEAD"), cancellable = true)
	private void tgg$submit(String message, boolean addToHistory, CallbackInfoReturnable<Boolean> callback) {
		if (Mc263ChatScreen.submit(message, addToHistory)) {
			callback.setReturnValue(true);
		}
	}

	/** Chat's message screenshot: the pointer is kept off chat while a picture is taken, so no tooltip covers the message. */
	@org.spongepowered.asm.mixin.injection.ModifyVariable(method = "render", at = @At("HEAD"), argsOnly = true, ordinal = 0)
	private int tgg$pointerX(int x) {
		return Mc263ChatScreen.pointer(x);
	}

	@org.spongepowered.asm.mixin.injection.ModifyVariable(method = "render", at = @At("HEAD"), argsOnly = true, ordinal = 1)
	private int tgg$pointerY(int y) {
		return Mc263ChatScreen.pointer(y);
	}

	/** The input bar slides up into place as chat opens: the box itself... */
	@Inject(method = "render", at = @At("HEAD"))
	private void tgg$slide(PoseStack pose, int mouseX, int mouseY, float delta, CallbackInfo callback) {
		HudRenderer.chatPointer(mouseX, mouseY);
		tgg$slide = Mc263ChatScreen.inputOffset(tgg$openedAt);
		input.y = tgg$inputY + tgg$slide;
	}

	/**
	 * 1.19.2 gives the input box the keys again every frame (a click elsewhere takes them from it): not while Chat's search box
	 * has them, so only one of the two shows a cursor.
	 */
	@WrapWithCondition(method = "render", at = @At(value = "INVOKE", target = "Lnet/minecraft/client/gui/components/EditBox;setFocus(Z)V"))
	private boolean tgg$inputKeys(EditBox box, boolean focused) {
		return !tgg$searching || box != input;
	}

	/** ...and its background. */
	@WrapOperation(method = "render", at = @At(value = "INVOKE", ordinal = 0,
		target = "Lnet/minecraft/client/gui/screens/ChatScreen;fill(Lcom/mojang/blaze3d/vertex/PoseStack;IIIII)V"))
	private void tgg$inputBackground(PoseStack pose, int x0, int y0, int x1, int y1, int color, Operation<Void> original) {
		original.call(pose, x0, y0 + tgg$slide, x1, y1 + tgg$slide, color);
	}

	/** The tabs and search box, under the command suggestions (which open upwards over them)... */
	@Inject(method = "render", at = @At(value = "INVOKE",
		target = "Lnet/minecraft/client/gui/components/CommandSuggestions;render(Lcom/mojang/blaze3d/vertex/PoseStack;II)V"))
	private void tgg$tabs(PoseStack pose, int mouseX, int mouseY, float delta, CallbackInfo callback) {
		Mc263ChatScreen.render(GuiGraphics.of(pose), width, height, mouseX, mouseY, delta);
	}

	/** ...or under the suggestions over a chat preview (1.19.2's preview of a signed message, when the server asks for one). */
	@Inject(method = "render", at = @At(value = "INVOKE",
		target = "Lnet/minecraft/client/gui/components/CommandSuggestions;renderSuggestions(Lcom/mojang/blaze3d/vertex/PoseStack;II)Z"))
	private void tgg$tabsOverPreview(PoseStack pose, int mouseX, int mouseY, float delta, CallbackInfo callback) {
		Mc263ChatScreen.render(GuiGraphics.of(pose), width, height, mouseX, mouseY, delta);
	}
}
