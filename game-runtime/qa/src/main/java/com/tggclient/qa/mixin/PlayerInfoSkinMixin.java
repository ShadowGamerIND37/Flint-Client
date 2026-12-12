package com.tggclient.qa.mixin;

import com.tggclient.qa.QaSkin;
import com.llamalad7.mixinextras.injector.ModifyReturnValue;
import net.minecraft.client.multiplayer.PlayerInfo;
import net.minecraft.world.entity.player.PlayerSkin;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;

/**
 * The QA player's Minecraft cape stand-in ({@link QaSkin#minecraftCape}), as if Mojang had given it: applied first (priority
 * 500), so TGGClient's own hook on the same method (Store capes, priority 1000) sees it as Minecraft's cape and decides over it.
 */
@Mixin(value = PlayerInfo.class, priority = 500)
abstract class PlayerInfoSkinMixin {
	@Unique
	private static boolean tggclientqa$broken;

	@ModifyReturnValue(method = "getSkin", at = @At("RETURN"))
	private PlayerSkin tggclientqa$minecraftCape(PlayerSkin skin) {
		if (tggclientqa$broken) {
			return skin;
		}
		try {
			return QaSkin.minecraft((PlayerInfo) (Object) this, skin);
		} catch (LinkageError e) {
			// A newer Minecraft than this QA build (a forward-compatibility run): as Minecraft gave it.
			tggclientqa$broken = true;
			return skin;
		}
	}
}
