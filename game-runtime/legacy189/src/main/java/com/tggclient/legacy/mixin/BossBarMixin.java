package com.tggclient.legacy.mixin;

import com.tggclient.legacy.TGGClient;
import net.minecraft.client.gui.BossBar;
import net.minecraft.client.gui.GameGui;
import net.minecraft.client.render.TextRenderer;
import net.minecraft.client.render.platform.GlStateManager;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.Redirect;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Boss Bar: 1.8.9's {@code renderBossBars} hidden, or drawn at the module's placed spot, its name in the mod's style. */
@Mixin(GameGui.class)
public abstract class BossBarMixin {
	@Unique
	private boolean tgg$bossMoved;

	@Inject(method = "renderBossBars()V", at = @At("HEAD"), cancellable = true)
	private void tgg$bossStart(CallbackInfo ci) {
		if (!TGGClient.ready() || !TGGClient.modules().bossBar.enabled()) {
			return;
		}
		if (TGGClient.modules().bossBar.hide.on()) {
			// Minecraft counts the bar down as it draws it: keep that, so it still goes away when the boss does.
			if (BossBar.name != null && BossBar.timer > 0) {
				BossBar.timer--;
			}
			ci.cancel();
			return;
		}
		if (BossBar.name != null && BossBar.timer > 0) {
			tgg$bossMoved = TGGClient.modules().bossBar.begin();
		}
	}

	@Inject(method = "renderBossBars()V", at = @At("RETURN"))
	private void tgg$bossEnd(CallbackInfo ci) {
		if (tgg$bossMoved) {
			tgg$bossMoved = false;
			GlStateManager.popMatrix();
		}
	}

	@Redirect(method = "renderBossBars()V", at = @At(value = "INVOKE",
		target = "Lnet/minecraft/client/render/TextRenderer;drawWithShadow(Ljava/lang/String;FFI)I"))
	private int tgg$bossName(TextRenderer font, String text, float x, float y, int color) {
		if (TGGClient.ready() && TGGClient.modules().bossBar.enabled()) {
			return TGGClient.modules().bossBar.name(font, text, x, y, color);
		}
		return font.drawWithShadow(text, x, y, color);
	}
}
