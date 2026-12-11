package com.tggclient.legacy.mixin;

import com.tggclient.legacy.mods.Skins3dRender;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.llamalad7.mixinextras.sugar.Local;
import net.minecraft.client.render.model.ModelPart;
import net.minecraft.client.render.platform.GlStateManager;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;

/**
 * 3D Skins: an outer-layer part given a voxel mesh (Skins3dRender) calls that display list in place of its own flat box, under
 * its own pose, so it moves, hides and lights as Minecraft's box does. Only at the player model's own scale (a sixteenth), which
 * the mesh is built for; a part without one draws as always (one field read).
 */
@Mixin(ModelPart.class)
abstract class Skins3dModelPart189Mixin implements Skins3dRender.Part {
	@Unique
	private int tgg$voxels;

	@Override
	public int tgg$voxels() {
		return tgg$voxels;
	}

	@Override
	public void tgg$voxels(int list) {
		tgg$voxels = list;
	}

	@WrapOperation(method = "render(F)V", at = @At(value = "INVOKE", target = "Lnet/minecraft/client/render/platform/GlStateManager;callList(I)V"))
	private void tgg$voxelList(int list, Operation<Void> original, @Local(argsOnly = true) float scale) {
		int own = tgg$voxels;
		original.call(own != 0 && scale == 0.0625F ? own : list);
	}
}
