package com.tggclient.client.mixin.cosmetics;

import com.tggclient.client.cosmetics.platform.CosmeticsState;
import com.tggclient.client.cosmetics.platform.Worn;
import net.minecraft.client.player.AbstractClientPlayer;
import org.jspecify.annotations.Nullable;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;

/**
 * A player carries what they wear for the 3D cosmetics ({@link CosmeticsState}) on Minecraft 1.19, which has no render
 * states: set as the player starts to be drawn, read by the layers and the model while it is.
 */
@Mixin(AbstractClientPlayer.class)
abstract class AbstractClientPlayerCosmeticsMixin implements CosmeticsState {
	@Unique
	private @Nullable Worn tgg$worn;

	@Override
	public @Nullable Worn tgg$worn() {
		return tgg$worn;
	}

	@Override
	public void tgg$worn(@Nullable Worn worn) {
		tgg$worn = worn;
	}
}
