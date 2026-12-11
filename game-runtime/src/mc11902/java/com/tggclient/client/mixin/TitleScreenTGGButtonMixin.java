package com.tggclient.client.mixin;

import com.tggclient.client.TGGClient;
import com.tggclient.client.compat.GuiGraphics;
import com.tggclient.client.ui.screen.TGGTitleScreen;
import com.tggclient.client.ui.screen.MenuBlend;
import com.tggclient.client.ui.screen.VanillaTitleExtras;
import com.tggclient.client.ui.widget.MenuScaled;
import com.mojang.blaze3d.vertex.PoseStack;
import java.util.List;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.TitleScreen;
import net.minecraft.network.chat.Component;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * Minecraft's own title screen, when the player chose it over TGGClient's main menu (the menu switch, or General › Vanilla Main
 * Menu): TGGClient's menu switch in its top-left corner, to come back, and the "What's new" and "Daily rewards" cards at the
 * bottom right ({@link VanillaTitleExtras}), each exactly as on TGGClient's menu; and while the player changes menus, TGGClient's
 * menu dissolving over it ({@link MenuBlend}). Only the exact vanilla class gets them (TGGClient's own main menu extends it but
 * lays itself out), and only while TGGClient's menu can run on this Minecraft. Minecraft 1.19.2 draws the screen on the
 * PoseStack it is handed.
 */
@Mixin(TitleScreen.class)
abstract class TitleScreenTGGButtonMixin extends Screen {
	@Unique
	private List<MenuScaled> tgg$extras = List.of();

	protected TitleScreenTGGButtonMixin(Component title) {
		super(title);
	}

	@Inject(method = "init", at = @At("TAIL"))
	private void tgg$addExtras(CallbackInfo callback) {
		tgg$extras = List.of();
		// Minecraft's title screen, or a plain stand-in another mod shows instead (TGGTitleScreen.minecraftsTitle).
		if (!TGGTitleScreen.minecraftsTitle(((Object) this).getClass()) || !TGGTitleScreen.fits()) {
			return;
		}
		try {
			List<MenuScaled> extras = VanillaTitleExtras.build(this, width);
			for (MenuScaled extra : extras) {
				addRenderableWidget(extra);
			}
			tgg$extras = extras;
		} catch (RuntimeException | LinkageError e) {
			TGGClient.LOGGER.warn("TGGClient: couldn't add TGGClient's menu switch and cards to Minecraft's title screen", e);
		}
	}

	@Inject(method = "render", at = @At("TAIL"))
	private void tgg$blend(PoseStack pose, int mouseX, int mouseY, float partialTick, CallbackInfo callback) {
		if (tgg$extras.isEmpty()) {
			return;
		}
		try {
			GuiGraphics graphics = GuiGraphics.of(pose);
			MenuBlend.paintOverVanilla(graphics, tgg$extras, mouseX, mouseY, partialTick);
			if (!MenuBlend.drawingGhost()) {
				VanillaTitleExtras.paintTooltip(graphics);
			}
		} catch (RuntimeException | LinkageError e) {
			tgg$extras = List.of();
			TGGClient.LOGGER.warn("TGGClient: the main menu blend stopped", e);
		}
	}
}
