package com.tggclient.client.mixin.feature;

import com.tggclient.client.cosmetics.platform.TGGFirst;
import com.llamalad7.mixinextras.injector.wrapmethod.WrapMethod;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import net.minecraft.client.multiplayer.PlayerInfo;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.world.entity.player.PlayerSkin;
import org.jspecify.annotations.Nullable;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;

/**
 * A player's skin as everything that draws them asks for it ({@code AbstractClientPlayer.getSkin}: the renderer, the cape and
 * elytra layers, Wavy Capes, the inventory doll), with the TGGClient Store cape kept on a player TGGClient shows one on. Mods that change
 * the cape here, after the player info answered (Essential: its own cape, a Minecraft cape picked in it, or none for its "cape
 * off"), are wrapped whole ({@code @WrapMethod} goes around every other mod's injections into the method), so for a TGGClient cape's
 * wearer the skin TGGClient chose at the player info ({@code PlayerInfoMixin}) is the answer ({@link TGGFirst#storeCapeSkin}).
 * Anyone else gets exactly what the method and the mods answered.
 */
@Mixin(value = AbstractClientPlayer.class, priority = 1100)
abstract class PlayerSkinTGGFirstMixin {
	@Shadow
	protected abstract @Nullable PlayerInfo getPlayerInfo();

	@WrapMethod(method = "getSkin")
	private PlayerSkin tgg$tggclientCapeFirst(Operation<PlayerSkin> original) {
		PlayerSkin given = original.call();
		PlayerSkin tggclient = TGGFirst.storeCapeSkin((AbstractClientPlayer) (Object) this, getPlayerInfo(), given);
		return tggclient == null ? given : tggclient;
	}
}
