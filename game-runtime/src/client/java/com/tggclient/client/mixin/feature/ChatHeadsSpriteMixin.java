package com.tggclient.client.mixin.feature;

import com.tggclient.client.compat.McCompat;
import com.tggclient.client.control.platform.Mc263ChatHeads;
import net.minecraft.network.chat.contents.objects.PlayerSprite;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** Chat Heads: a head TGGClient put into a message writes nothing into the chat log ("[Name head]" otherwise). */
@Mixin(PlayerSprite.class)
abstract class ChatHeadsSpriteMixin implements Mc263ChatHeads.HiddenInLog {
	@Unique
	private boolean tgg$hidden;

	@Override
	public void tgg$hideInLog() {
		tgg$hidden = true;
	}

	@Override
	public boolean tgg$hiddenInLog() {
		return tgg$hidden;
	}

	@Inject(method = McCompat.SPRITE_FALLBACK, at = @At("HEAD"), cancellable = true)
	private void tgg$logText(CallbackInfoReturnable<String> callback) {
		if (Mc263ChatHeads.hideInLog(this)) {
			callback.setReturnValue("");
		}
	}
}
