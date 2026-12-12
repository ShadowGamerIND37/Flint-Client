package com.tggclient.client.mixin.feature;

import com.tggclient.client.compat.PlayerSkin;
import com.tggclient.client.cosmetics.platform.TGGFirst;
import com.llamalad7.mixinextras.injector.wrapmethod.WrapMethod;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import net.minecraft.client.multiplayer.PlayerInfo;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.resources.ResourceLocation;
import org.jspecify.annotations.Nullable;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;

/**
 * Minecraft 1.19.x: the cape texture everything that draws a player asks for ({@code AbstractClientPlayer.getCloakTextureLocation}:
 * the cape layer, the elytra layer), with the TGGClient Store cape kept on a player TGGClient shows one on. Essential answers this method
 * itself (a cancellable injection at its head) whenever its outfit for that player names a cape: its own, a Minecraft cape picked
 * in it, or none for its "cape off". The method is wrapped whole ({@code @WrapMethod} goes around every other mod's injections),
 * so for a TGGClient cape's wearer the cape of the skin TGGClient chose at the player info ({@code PlayerInfoMixin}) is the answer
 * ({@link TGGFirst#storeCapeSkin}); anyone else gets what the method and the mods answered.
 */
@Mixin(value = AbstractClientPlayer.class, priority = 1100)
abstract class PlayerSkinTGGFirstMixin {
	@Shadow
	protected abstract @Nullable PlayerInfo getPlayerInfo();

	@WrapMethod(method = "getCloakTextureLocation")
	private @Nullable ResourceLocation tgg$tggclientCapeFirst(Operation<ResourceLocation> original) {
		ResourceLocation given = original.call();
		PlayerSkin tggclient = TGGFirst.storeCapeSkin((AbstractClientPlayer) (Object) this, getPlayerInfo(), null);
		return tggclient == null || tggclient.capeTexture() == given ? given : tggclient.capeTexture();
	}
}
