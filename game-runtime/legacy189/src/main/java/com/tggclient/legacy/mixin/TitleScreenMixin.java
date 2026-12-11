package com.tggclient.legacy.mixin;

import com.tggclient.client.mc.GuiGraphicsExtractor;
import com.tggclient.client.mc.MouseButtonEvent;
import com.tggclient.client.ui.screen.TGGTitleScreen;
import com.tggclient.client.ui.screen.MenuBlend;
import com.tggclient.client.ui.screen.VanillaTitleExtras;
import com.tggclient.client.ui.widget.MenuScaled;
import java.util.List;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.gui.screen.menu.TitleScreen;
import org.apache.logging.log4j.LogManager;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * Minecraft 1.8.9's own title screen, when the player chose it over TGGClient's main menu (the menu switch, or General › Vanilla
 * Main Menu), as on every line: TGGClient's menu switch in its top-left corner, to come back, and the "What's new" and "Daily
 * rewards" cards at the bottom right ({@link VanillaTitleExtras}), each exactly as on TGGClient's menu; and while the player changes
 * menus, TGGClient's menu dissolving over it ({@link MenuBlend}). Only the exact vanilla class gets them, and only while TGGClient's menu
 * can run.
 */
@Mixin(TitleScreen.class)
public abstract class TitleScreenMixin extends Screen {
	@Unique
	private List<MenuScaled> tgg$extras = List.of();

	@Inject(method = "init", at = @At("TAIL"))
	private void tgg$addExtras(CallbackInfo ci) {
		tgg$extras = List.of();
		if (((Object) this).getClass() != TitleScreen.class || !TGGTitleScreen.fits() || com.tggclient.client.mc.Screen.titleBroken()
			|| com.tggclient.client.ui.screen.ExternalButtons.probing()) {
			return;
		}
		int font = com.tggclient.client.mc.Screen.minecraftFont();
		try {
			tgg$extras = VanillaTitleExtras.build(this, width);
		} catch (RuntimeException | LinkageError e) {
			LogManager.getLogger("TGGClient").warn("TGGClient: couldn't add TGGClient's menu switch and cards to Minecraft's title screen", e);
		} finally {
			com.tggclient.client.render.PixelFace.end(font);
		}
	}

	@Inject(method = "render", at = @At("TAIL"))
	private void tgg$paintExtras(int mouseX, int mouseY, float tickDelta, CallbackInfo ci) {
		if (tgg$extras.isEmpty()) {
			return;
		}
		int font = com.tggclient.client.mc.Screen.minecraftFont();
		try {
			GuiGraphicsExtractor graphics = GuiGraphicsExtractor.get();
			MenuBlend.paintOverVanilla(graphics, tgg$extras, mouseX, mouseY, tickDelta);
			if (!MenuBlend.drawingGhost()) {
				VanillaTitleExtras.paintTooltip(graphics);
			}
		} catch (RuntimeException | LinkageError e) {
			tgg$extras = List.of();
			LogManager.getLogger("TGGClient").warn("TGGClient: the main menu blend stopped", e);
		} finally {
			com.tggclient.client.render.PixelFace.end(font);
		}
	}

	/** A click on the switch or a card is theirs (they lie clear of Minecraft's buttons). */
	@Inject(method = "mouseClicked", at = @At("HEAD"), cancellable = true)
	private void tgg$clickExtras(int mouseX, int mouseY, int button, CallbackInfo ci) {
		try {
			for (MenuScaled extra : tgg$extras) {
				if (extra.visible && extra.mouseClicked(new MouseButtonEvent(mouseX + 0.5, mouseY + 0.5, button), false)) {
					ci.cancel();
					return;
				}
			}
		} catch (RuntimeException | LinkageError e) {
			tgg$extras = List.of();
			LogManager.getLogger("TGGClient").warn("TGGClient: the main menu switch stopped", e);
		}
	}
}
