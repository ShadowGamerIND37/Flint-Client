package com.tggclient.client.mixin.ncr;

import com.tggclient.client.control.platform.Mc263ChatSafety;
import com.google.common.collect.ImmutableList;
import com.mojang.serialization.Codec;
import net.minecraft.client.OptionInstance;
import net.minecraft.client.Options;
import net.minecraft.network.chat.CommonComponents;
import net.minecraft.network.chat.Component;
import org.jspecify.annotations.Nullable;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * No Chat Reports: "Only Show Secure Chat" held off (unsigned messages would all be hidden), with No Chat Reports' explanation
 * as its tooltip. Minecraft 1.19.2's options name their values themselves (On/Off for a boolean, as createBoolean does).
 *
 * <p>Adapted from No Chat Reports (Aizistral, WTFPL; META-INF/licenses/WTFPL-NoChatReports.txt).
 */
@Mixin(Options.class)
abstract class NcrOptionsMixin {
	@Unique
	private @Nullable OptionInstance<Boolean> tgg$secureChat;

	@Inject(method = "onlyShowSecureChat", at = @At("RETURN"), cancellable = true)
	private void tgg$secureChat(CallbackInfoReturnable<OptionInstance<Boolean>> callback) {
		if (!Mc263ChatSafety.enabled()) {
			return;
		}
		if (tgg$secureChat == null) {
			tgg$secureChat = new OptionInstance<>("options.onlyShowSecureChat",
				OptionInstance.cachedConstantTooltip(Component.translatable("tgglauncher.ncr.gui.secure_chat")),
				(caption, value) -> value ? CommonComponents.OPTION_ON : CommonComponents.OPTION_OFF,
				new OptionInstance.Enum<>(ImmutableList.of(Boolean.FALSE), Codec.BOOL), false, value -> {
				});
		}
		callback.setReturnValue(tgg$secureChat);
	}
}
