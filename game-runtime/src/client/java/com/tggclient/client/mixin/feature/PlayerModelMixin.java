package com.tggclient.client.mixin.feature;

import com.tggclient.client.control.platform.Mc263Skins;
import net.minecraft.client.model.player.PlayerModel;
import net.minecraft.client.renderer.entity.state.AvatarRenderState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * 3D Skins: right before a player is drawn, its outer layers get that skin's voxels (or Minecraft's flat boxes back).
 * Animations: Not Enough Animations' poses go on after Minecraft's own.
 */
@Mixin(PlayerModel.class)
abstract class PlayerModelMixin {
	@Inject(method = "setupAnim(Lnet/minecraft/client/renderer/entity/state/AvatarRenderState;)V", at = @At("HEAD"))
	private void tgg$animationsBefore(AvatarRenderState state, CallbackInfo callback) {
		com.tggclient.client.control.platform.Mc263Animations.before(state);
	}

	@Inject(method = "setupAnim(Lnet/minecraft/client/renderer/entity/state/AvatarRenderState;)V", at = @At("TAIL"))
	private void tgg$voxels(AvatarRenderState state, CallbackInfo callback) {
		com.tggclient.client.control.platform.Mc263Animations.after(state, (PlayerModel) (Object) this);
		Mc263Skins.apply((PlayerModel) (Object) this, state);
	}
}
