package com.tggclient.client.mixin.cosmetics;

import com.tggclient.client.cosmetics.platform.Mc263Shields;
import com.llamalad7.mixinextras.injector.wrapmethod.WrapMethod;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.renderer.FirstPersonHandsAndItemsRenderer;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.state.level.PlayerRenderState;
import net.minecraft.client.renderer.state.level.FirstPersonHandsAndItemsRenderState;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;

/** Your shield in first person is your TGGClient shield too. */
@Mixin(FirstPersonHandsAndItemsRenderer.class)
abstract class FirstPersonShieldCosmeticsMixin {
	@WrapMethod(method = "submitArmWithItem")
	private void tgg$ownShield(PlayerRenderState player, FirstPersonHandsAndItemsRenderState state, float a, float b, InteractionHand hand, float c,
		ItemStack stack, float d, PoseStack pose, SubmitNodeCollector collector, int light, Operation<Void> original) {
		Mc263Shields.beginSelf();
		try {
			original.call(player, state, a, b, hand, c, stack, d, pose, collector, light);
		} finally {
			Mc263Shields.end();
		}
	}
}
