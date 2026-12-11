package com.tggclient.legacy.mixin;

import com.tggclient.legacy.TGGClient;
import net.minecraft.client.gui.GameGui;
import net.minecraft.client.render.TextRenderer;
import net.minecraft.text.Text;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.Redirect;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * Titles: 1.8.9 draws the title and then the subtitle with the two {@code draw(String, float, float, int, boolean)} calls in
 * {@code GameGui.render}; each goes through the mod (unchanged while it is off). New titles and action bar messages (the server's,
 * which arrive as text; TGGClient's own notices use the plain-string call) are offered to the mod for printing.
 */
@Mixin(GameGui.class)
public abstract class TitlesMixin {
	/** The action bar: 1.8.9's first {@code draw(String, int, int, int)} in render, on a pose at the bar's centre. */
	@Redirect(method = "render", at = @At(value = "INVOKE",
		target = "Lnet/minecraft/client/render/TextRenderer;draw(Ljava/lang/String;III)I", ordinal = 0))
	private int tgg$actionBar(TextRenderer font, String text, int x, int y, int color) {
		return TGGClient.ready() ? TGGClient.modules().titles.drawActionBar(font, text, x, y, color) : font.draw(text, x, y, color);
	}

	@Redirect(method = "render", at = @At(value = "INVOKE",
		target = "Lnet/minecraft/client/render/TextRenderer;draw(Ljava/lang/String;FFIZ)I", ordinal = 0))
	private int tgg$title(TextRenderer font, String text, float x, float y, int color, boolean shadow) {
		return TGGClient.ready() ? TGGClient.modules().titles.draw(font, text, x, y, color, shadow, false) : font.draw(text, x, y, color, shadow);
	}

	@Redirect(method = "render", at = @At(value = "INVOKE",
		target = "Lnet/minecraft/client/render/TextRenderer;draw(Ljava/lang/String;FFIZ)I", ordinal = 1))
	private int tgg$subtitle(TextRenderer font, String text, float x, float y, int color, boolean shadow) {
		return TGGClient.ready() ? TGGClient.modules().titles.draw(font, text, x, y, color, shadow, true) : font.draw(text, x, y, color, shadow);
	}

	@Inject(method = "setTitles(Ljava/lang/String;Ljava/lang/String;III)V", at = @At("HEAD"))
	private void tgg$printTitles(String title, String subtitle, int fadeIn, int stay, int fadeOut, CallbackInfo ci) {
		if (TGGClient.ready() && TGGClient.modules().titles.enabled()) {
			if (title != null) {
				TGGClient.modules().titles.title(title, false);
			}
			if (subtitle != null) {
				TGGClient.modules().titles.title(subtitle, true);
			}
		}
	}

	@Inject(method = "setOverlayMessage(Lnet/minecraft/text/Text;Z)V", at = @At("HEAD"))
	private void tgg$printActionbar(Text message, boolean tinted, CallbackInfo ci) {
		if (TGGClient.ready() && TGGClient.modules().titles.enabled() && message != null) {
			TGGClient.modules().titles.actionbar(message.getString());
		}
	}
}
