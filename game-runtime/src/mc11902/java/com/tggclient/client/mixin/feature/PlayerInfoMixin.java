package com.tggclient.client.mixin.feature;

import com.tggclient.client.compat.PlayerSkin;
import com.tggclient.client.compat.render.SkinBridge;
import com.tggclient.client.control.platform.Mc263Overlay;
import com.tggclient.client.control.platform.Mc263StoreCapes;
import com.llamalad7.mixinextras.injector.wrapmethod.WrapMethod;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.mojang.authlib.GameProfile;
import com.mojang.authlib.minecraft.MinecraftProfileTexture;
import java.util.Map;
import java.util.UUID;
import net.minecraft.client.multiplayer.PlayerInfo;
import net.minecraft.client.resources.DefaultPlayerSkin;
import net.minecraft.resources.ResourceLocation;
import org.jspecify.annotations.Nullable;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;

/**
 * A player's skin on your screen: the cape they equipped in the TGGClient Store, if any (control/platform/Mc263StoreCapes), then
 * Nick Hider (a default skin, on your screen only, for you and/or others; a hidden skin shows no Store cape either).
 *
 * <p>Minecraft 1.19.x has no skin record: a player's skin, cape, elytra and model are four getters here, which everything that
 * draws a player reads (the renderer, the cape and elytra layers, the tab list), and which cape mods hook (the Capes mod puts its
 * OptiFine, LabyMod or MinecraftCapes cape in with a cancellable injection at the end of {@code getCapeLocation}, which returns
 * at once). TGGClient decides last, as on later versions: each getter is wrapped whole ({@code @WrapMethod} goes around every other
 * mod's injections into it, and this mixin's priority puts it outside other wrappers too), so TGGClient sees what the mods answered.
 * Those answers over Minecraft's own skin make the skin the mods made (kept, and remade only when a part changes, so drawing
 * allocates nothing); it goes through the same two steps as on later versions ({@link SkinBridge#getSkin}), and each getter
 * answers from what came out. A player wearing a TGGClient Store cape gets that cape (another mod's cape for them is hidden, and so
 * is any mod's elytra texture: their wings are Minecraft's); a player without one keeps the mods' answers, so the Capes mod's
 * cape shows, and shows again once a Store cape comes off. The elytra layer's own cape-mod switch is WingsLayerMixin's.
 */
@Mixin(value = PlayerInfo.class, priority = 1100)
abstract class PlayerInfoMixin implements SkinBridge {
	@Unique
	private static final int TEXTURE = 1;
	@Unique
	private static final int CAPE = 2;
	@Unique
	private static final int ELYTRA = 4;
	@Unique
	private static final int MODEL = 8;

	@Shadow
	@Final
	private GameProfile profile;
	@Shadow
	@Final
	private Map<MinecraftProfileTexture.Type, ResourceLocation> textureLocations;
	@Shadow
	private @Nullable String skinModel;

	/** Minecraft's skin for this player as its getters would answer without any mod, kept until one of its parts changes. */
	@Unique
	private @Nullable PlayerSkin tgg$vanilla;
	/** Minecraft's skin with the parts the mods answered, kept the same way (Minecraft's own while they changed nothing). */
	@Unique
	private @Nullable PlayerSkin tgg$modded;
	/** What each getter answered with every other mod's hooks, the last time it was asked (the bits: those asked so far). */
	@Unique
	private int tgg$answered;
	@Unique
	private @Nullable ResourceLocation tgg$modTexture;
	@Unique
	private @Nullable ResourceLocation tgg$modCape;
	@Unique
	private @Nullable ResourceLocation tgg$modElytra;
	@Unique
	private PlayerSkin.@Nullable Model tgg$modModel;

	@Shadow
	protected abstract void registerTextures();

	@Unique
	private PlayerSkin tgg$vanilla() {
		registerTextures();
		UUID id = profile.getId();
		ResourceLocation texture = textureLocations.get(MinecraftProfileTexture.Type.SKIN);
		if (texture == null) {
			texture = DefaultPlayerSkin.getDefaultSkin(id);
		}
		ResourceLocation cape = textureLocations.get(MinecraftProfileTexture.Type.CAPE);
		ResourceLocation elytra = textureLocations.get(MinecraftProfileTexture.Type.ELYTRA);
		PlayerSkin.Model model = SkinBridge.model(skinModel == null ? DefaultPlayerSkin.getSkinModelName(id) : skinModel);
		PlayerSkin skin = tgg$vanilla;
		if (skin == null || skin.texture() != texture || skin.capeTexture() != cape || skin.elytraTexture() != elytra || skin.model() != model) {
			skin = new PlayerSkin(texture, null, cape, elytra, model, true);
			tgg$vanilla = skin;
		}
		return skin;
	}

	/** {@code vanilla} with the parts the mods answered (Minecraft's own where a getter wasn't asked yet). */
	@Unique
	private PlayerSkin tgg$modded(PlayerSkin vanilla) {
		int answered = tgg$answered;
		ResourceLocation texture = (answered & TEXTURE) != 0 && tgg$modTexture != null ? tgg$modTexture : vanilla.texture();
		ResourceLocation cape = (answered & CAPE) != 0 ? tgg$modCape : vanilla.capeTexture();
		ResourceLocation elytra = (answered & ELYTRA) != 0 ? tgg$modElytra : vanilla.elytraTexture();
		PlayerSkin.Model model = (answered & MODEL) != 0 && tgg$modModel != null ? tgg$modModel : vanilla.model();
		if (texture == vanilla.texture() && cape == vanilla.capeTexture() && elytra == vanilla.elytraTexture() && model == vanilla.model()) {
			return vanilla;
		}
		PlayerSkin skin = tgg$modded;
		if (skin == null || skin.texture() != texture || skin.capeTexture() != cape || skin.elytraTexture() != elytra || skin.model() != model) {
			skin = new PlayerSkin(texture, null, cape, elytra, model, true);
			tgg$modded = skin;
		}
		return skin;
	}

	@Override
	public PlayerSkin getSkin() {
		PlayerInfo info = (PlayerInfo) (Object) this;
		PlayerSkin vanilla = tgg$vanilla();
		// The skin just applied in the wardrobe first (compat/OwnSkin), then the Store cape and Nick Hider on top, as on 26.3.
		return Mc263Overlay.skin(info, Mc263StoreCapes.skin(info, com.tggclient.client.compat.OwnSkin.apply(info, tgg$modded(vanilla)), vanilla));
	}

	@WrapMethod(method = "getSkinLocation")
	private ResourceLocation tgg$skinTexture(Operation<ResourceLocation> original) {
		tgg$modTexture = original.call();
		tgg$answered |= TEXTURE;
		return getSkin().texture();
	}

	@WrapMethod(method = "getCapeLocation")
	private @Nullable ResourceLocation tgg$capeTexture(Operation<ResourceLocation> original) {
		tgg$modCape = original.call();
		tgg$answered |= CAPE;
		return getSkin().capeTexture();
	}

	@WrapMethod(method = "getElytraLocation")
	private @Nullable ResourceLocation tgg$elytraTexture(Operation<ResourceLocation> original) {
		tgg$modElytra = original.call();
		tgg$answered |= ELYTRA;
		return getSkin().elytraTexture();
	}

	@WrapMethod(method = "getModelName")
	private String tgg$model(Operation<String> original) {
		String model = original.call();
		tgg$modModel = model == null ? null : SkinBridge.model(model);
		tgg$answered |= MODEL;
		return SkinBridge.modelName(getSkin());
	}
}
