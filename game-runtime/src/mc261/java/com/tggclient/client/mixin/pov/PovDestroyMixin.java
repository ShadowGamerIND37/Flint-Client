package com.tggclient.client.mixin.pov;

import com.tggclient.client.clips.pov.platform.PovParticles;
import com.tggclient.client.clips.pov.platform.PovSound;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.block.state.BlockState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** POV: block-break effects are kept for a save; while the viewer is open the live world's are kept out of the clip. */
@Mixin(ClientLevel.class)
abstract class PovDestroyMixin {
	@Inject(method = "addDestroyBlockEffect", at = @At("HEAD"), cancellable = true, require = 0)
	private void tgg$povDestroy(BlockPos pos, BlockState state, CallbackInfo ci) {
		if (PovSound.liveMuted((ClientLevel) (Object) this)) {
			ci.cancel();
			return;
		}
		PovParticles.destroy(pos, state);
	}
}
