package com.tggclient.client.mixin.servers;

import com.tggclient.client.ui.screen.QuickPlayMultiplayer;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.multiplayer.JoinMultiplayerScreen;
import net.minecraft.client.gui.screens.multiplayer.ServerSelectionList;
import net.minecraft.client.multiplayer.ServerData;
import net.minecraft.network.chat.Component;
import org.jspecify.annotations.Nullable;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * Quick Play in Minecraft's Multiplayer screen: one button in the header's right corner, "Add to Quick Play" or "Remove
 * from Quick Play" for the selected saved server (inactive for LAN games and with nothing selected). Editing a pinned
 * server moves its pin with it; deleting one unpins it. The rest of the screen is Minecraft's own, unchanged.
 */
@Mixin(JoinMultiplayerScreen.class)
public abstract class JoinMultiplayerScreenMixin extends Screen {
	@Shadow
	protected ServerSelectionList serverSelectionList;

	@Shadow
	private ServerData editingServer;

	@Unique
	private @Nullable Button tgg$quickPlay;

	/** The address of the server being edited, from before the edit (null when none). */
	@Unique
	private @Nullable String tgg$editedFrom;

	protected JoinMultiplayerScreenMixin(Component title) {
		super(title);
	}

	@Inject(method = "init", at = @At("TAIL"))
	private void tgg$addQuickPlay(CallbackInfo ci) {
		int w = QuickPlayMultiplayer.width(width, font.width(title));
		tgg$quickPlay = addRenderableWidget(Button.builder(QuickPlayMultiplayer.label(null, false), button -> {
			QuickPlayMultiplayer.toggle(serverSelectionList.getSelected());
			tgg$sync();
		}).bounds(QuickPlayMultiplayer.x(width, w), QuickPlayMultiplayer.Y, w, QuickPlayMultiplayer.HEIGHT).build());
		tgg$sync();
	}

	@Inject(method = "repositionElements", at = @At("TAIL"))
	private void tgg$placeQuickPlay(CallbackInfo ci) {
		if (tgg$quickPlay != null) {
			int w = QuickPlayMultiplayer.width(width, font.width(title));
			tgg$quickPlay.setWidth(w);
			tgg$quickPlay.setX(QuickPlayMultiplayer.x(width, w));
			tgg$sync();
		}
	}

	@Inject(method = "onSelectedChange", at = @At("TAIL"))
	private void tgg$selectionChanged(CallbackInfo ci) {
		tgg$sync();
	}

	@Unique
	private void tgg$sync() {
		if (tgg$quickPlay != null && serverSelectionList != null) {
			QuickPlayMultiplayer.sync(tgg$quickPlay, serverSelectionList.getSelected());
		}
	}

	@Inject(method = "editServerCallback", at = @At("HEAD"))
	private void tgg$beforeEdit(boolean result, CallbackInfo ci) {
		tgg$editedFrom = result && serverSelectionList.getSelected() instanceof ServerSelectionList.OnlineServerEntry entry
			? entry.getServerData().ip : null;
	}

	@Inject(method = "editServerCallback", at = @At("TAIL"))
	private void tgg$afterEdit(boolean result, CallbackInfo ci) {
		String from = tgg$editedFrom;
		tgg$editedFrom = null;
		if (from != null && editingServer != null) {
			QuickPlayMultiplayer.edited(from, editingServer.name, editingServer.ip);
		}
	}

	@Inject(method = "deleteCallback", at = @At("HEAD"))
	private void tgg$beforeDelete(boolean result, CallbackInfo ci) {
		if (result && serverSelectionList.getSelected() instanceof ServerSelectionList.OnlineServerEntry entry) {
			QuickPlayMultiplayer.deleted(entry.getServerData().ip);
		}
	}
}
