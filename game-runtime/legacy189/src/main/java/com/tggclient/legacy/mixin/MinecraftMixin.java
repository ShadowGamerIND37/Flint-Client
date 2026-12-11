package com.tggclient.legacy.mixin;

import com.tggclient.legacy.TGGClient;
import com.tggclient.legacy.mods.Clicks;
import net.minecraft.client.Minecraft;
import net.minecraft.client.options.KeyBinding;
import net.minecraft.client.world.ClientWorld;
import net.minecraft.entity.living.player.PlayerInventory;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.Redirect;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * The client tick (TGGClient's mods tick before input is handled; the TGGClient menu key is read after), the mouse presses that reach
 * gameplay (CPS: Minecraft passes a mouse button as its number minus 100), the wheel while zoomed, saving on quit, and TGGClient's
 * main menu in place of Minecraft's title screen.
 */
@Mixin(Minecraft.class)
public abstract class MinecraftMixin {
	/** Minecraft's queue of tasks for the client thread (packets the network thread handed over, among others). */
	@org.spongepowered.asm.mixin.Shadow
	@org.spongepowered.asm.mixin.Final
	private java.util.Queue<java.util.concurrent.FutureTask<?>> tasks;

	@org.spongepowered.asm.mixin.Shadow
	public ClientWorld world;

	/**
	 * Every way a screen is shown: Minecraft's title screen (asked for, or shown because nothing is open without a world) becomes
	 * the one the player chose, TGGClient's main menu or Minecraft's own, as {@code Gui.setScreen} does on every line
	 * ({@code TGGTitleScreen.titleFor}); TGGClient's menu asked for after the player chose Minecraft's becomes Minecraft's.
	 */
	@org.spongepowered.asm.mixin.injection.ModifyVariable(method = "openScreen", at = @At("HEAD"), argsOnly = true)
	private net.minecraft.client.gui.screen.Screen tgg$chosenTitle(net.minecraft.client.gui.screen.Screen screen) {
		try {
			return com.tggclient.legacy.ui.TitleChoice.screenFor(screen, world == null);
		} catch (RuntimeException | LinkageError e) {
			return screen;
		}
	}

	/**
	 * A singleplayer world asked for while the last one's integrated server thread is still ending (Save and Quit, then straight into
	 * a world: 1.8.9 doesn't wait; after a far flight that server was still busy minutes later, QA 11-20) starts only once that
	 * thread has ended, behind Minecraft's "Saving world" screen (SavingWorldScreen189), never a frozen window: two integrated
	 * servers at once broke the new one (Ornithe Standard Libraries' per-world config with Enhanced rendering: "tried to set up a
	 * config manager for the world scope while it was already set up"). Every 1.8.9 game, with or without mods.
	 */
	@Inject(method = "startGame", at = @At("HEAD"), cancellable = true)
	private void tgg$afterLastServer(String name, String displayName, net.minecraft.world.WorldSettings settings, CallbackInfo ci) {
		Thread server = com.tggclient.legacy.SavingWorldScreen189.runningServer();
		if (server == null) {
			return;
		}
		ci.cancel();
		Minecraft mc = (Minecraft) (Object) this;
		com.tggclient.legacy.SavingWorldScreen189.open(server, () -> mc.startGame(name, displayName, settings));
	}

	@Inject(method = "tick", at = @At("HEAD"))
	private void tgg$tick(CallbackInfo ci) {
		TGGClient.tick((Minecraft) (Object) this);
	}

	@Inject(method = "tick", at = @At("TAIL"))
	private void tgg$afterInput(CallbackInfo ci) {
		TGGClient.afterInput((Minecraft) (Object) this);
	}

	@Redirect(method = "tick", at = @At(value = "INVOKE", target = "Lnet/minecraft/client/options/KeyBinding;click(I)V"))
	private void tgg$countClick(int code) {
		if (code == -100) {
			Clicks.press(0);
		} else if (code == -99) {
			Clicks.press(1);
		}
		KeyBinding.click(code);
	}

	@Redirect(method = "tick", at = @At(value = "INVOKE", target = "Lnet/minecraft/entity/living/player/PlayerInventory;scrollInHotbar(I)V"))
	private void tgg$scroll(PlayerInventory inventory, int amount) {
		// Zoom takes the wheel while zoomed; Drop Prevention holds on to a protected item for its Scroll resistance notches.
		if (!TGGClient.ready() || !TGGClient.modules().zoom.scrolled(amount) && !TGGClient.modules().dropPrevention.holdScroll()) {
			inventory.scrollInHotbar(amount);
		}
	}

	@Inject(method = "setWorld(Lnet/minecraft/client/world/ClientWorld;Ljava/lang/String;)V", at = @At("HEAD"))
	private void tgg$worldChanged(ClientWorld world, String message, CallbackInfo ci) {
		if (TGGClient.ready()) {
			TGGClient.modules().motionBlur.reset();
			// The shared trackers (combat, toggles, the world's clock) start over with each world, as on every line.
			com.tggclient.client.control.feature.Features.worldChanged(world != null);
			if (world == null) {
				TGGClient.modules().zoom.leaveWorld();
				TGGClient.save();
			}
		}
	}

	/**
	 * After the world is gone (leaving it): the packets the old connection queued before it closed would run against no world
	 * and each fail with a NullPointerException ("Error executing task", dozens per exit on 1.8.9). Only those packet tasks are
	 * dropped (tracked by PacketTasks189Mixin); TGGClient's own queued work still runs.
	 */
	@Inject(method = "setWorld(Lnet/minecraft/client/world/ClientWorld;Ljava/lang/String;)V", at = @At("TAIL"))
	private void tgg$dropStalePackets(ClientWorld world, String message, CallbackInfo ci) {
		if (world == null) {
			synchronized (tasks) {
				tasks.removeIf(com.tggclient.legacy.StalePackets::isPacket); // only packet tasks: TGGClient's own queued work still runs
			}
		}
	}

	@Inject(method = "shutdown", at = @At("HEAD"))
	private void tgg$save(CallbackInfo ci) {
		TGGClient.save();
	}

	@org.spongepowered.asm.mixin.Shadow
	public net.minecraft.client.options.GameOptions options;

	/**
	 * Menus without a world (TGGClient's main menu and wallpaper, the world and server lists, TGGClient's windows) drew at 30 FPS on
	 * 1.8.9 (`getMaxFramerate`'s menu cap; 26.x and 1.21.x menus get 60): they now follow the screen's refresh rate (60 at
	 * least), never above the player's own frame limit. Instant Swap's standby cap still wins (`SwapMinecraftMixin`).
	 */
	@org.spongepowered.asm.mixin.injection.ModifyConstant(method = "getMaxFramerate", constant = @org.spongepowered.asm.mixin.injection.Constant(intValue = 30))
	private int tgg$menuFramerate(int cap) {
		return com.tggclient.legacy.ui.MenuFramerate.cap(options == null ? cap : options.fpsLimit);
	}
}
