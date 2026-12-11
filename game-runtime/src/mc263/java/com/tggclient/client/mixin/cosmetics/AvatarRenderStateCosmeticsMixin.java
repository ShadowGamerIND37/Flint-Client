package com.tggclient.client.mixin.cosmetics;

import com.tggclient.client.cosmetics.platform.CosmeticsState;
import com.tggclient.client.cosmetics.platform.Worn;
import net.minecraft.client.renderer.entity.state.AvatarRenderState;
import org.jspecify.annotations.Nullable;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;

/** A player's render state carries what they wear for the 3D cosmetics ({@link CosmeticsState}). */
@Mixin(AvatarRenderState.class)
abstract class AvatarRenderStateCosmeticsMixin implements CosmeticsState {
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
