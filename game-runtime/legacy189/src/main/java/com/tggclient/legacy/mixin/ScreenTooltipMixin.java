package com.tggclient.legacy.mixin;

import com.tggclient.legacy.TGGClient;
import java.util.List;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.render.TextRenderer;
import org.lwjgl.input.Mouse;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.Redirect;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * Scrollable Tooltips: every screen tooltip (items' too) drawn moved and scaled, and the mouse wheel offered to the tooltip
 * showing before the screen gets it.
 */
@Mixin(Screen.class)
public abstract class ScreenTooltipMixin {
	@Shadow
	public int width;
	@Shadow
	public int height;
	@Shadow
	protected TextRenderer textRenderer;

	@Unique
	private boolean tgg$tooltipPushed;

	@Inject(method = "renderTooltip(Ljava/util/List;II)V", at = @At("HEAD"))
	private void tgg$placeTooltip(List<String> lines, int x, int y, CallbackInfo ci) {
		tgg$tooltipPushed = false;
		if (!TGGClient.ready()) {
			return;
		}
		try {
			tgg$tooltipPushed = TGGClient.modules().scrollableTooltips.begin(lines, x, y, width, height, textRenderer);
		} catch (RuntimeException | LinkageError e) {
			TGGClient.fault(TGGClient.modules().scrollableTooltips, e);
		}
	}

	@Inject(method = "renderTooltip(Ljava/util/List;II)V", at = @At("RETURN"))
	private void tgg$endTooltip(List<String> lines, int x, int y, CallbackInfo ci) {
		if (tgg$tooltipPushed) {
			tgg$tooltipPushed = false;
			TGGClient.modules().scrollableTooltips.end();
		}
	}

	@Redirect(method = "handleInputs", at = @At(value = "INVOKE", target = "Lnet/minecraft/client/gui/screen/Screen;handleMouse()V"))
	private void tgg$wheel(Screen screen) {
		try {
			int wheel = Mouse.getEventButton() == -1 ? Mouse.getEventDWheel() : 0;
			if (wheel != 0 && TGGClient.ready() && TGGClient.modules().scrollableTooltips.wheel(Integer.signum(wheel))) {
				return;
			}
		} catch (RuntimeException | LinkageError e) {
			if (TGGClient.ready()) {
				TGGClient.fault(TGGClient.modules().scrollableTooltips, e);
			}
		}
		screen.handleMouse();
	}
}
