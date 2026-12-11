package com.tggclient.legacy.mixin;

import com.tggclient.legacy.TGGClient;
import com.tggclient.legacy.OwnNametag;
import com.llamalad7.mixinextras.injector.ModifyReturnValue;
import net.minecraft.client.render.entity.LivingEntityRenderer;
import net.minecraft.entity.living.LivingEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.ModifyArg;
import org.spongepowered.asm.mixin.injection.Redirect;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * Damage Tint (and, while it's off, Animations' Damage color): the hurt tint's colour and strength (Minecraft puts red, green, blue and strength into its tint buffer, in that
 * order, before any other colour). Nametags: your own nametag in third person, by Minecraft's own nametag rules (OwnNametag).
 */
@Mixin(LivingEntityRenderer.class)
public abstract class LivingEntityRendererMixin {
	private static final String SETUP = "setupOverlayColor(Lnet/minecraft/entity/living/LivingEntity;FZ)Z";
	private static final String PUT = "Ljava/nio/FloatBuffer;put(F)Ljava/nio/FloatBuffer;";

	@ModifyArg(method = SETUP, at = @At(value = "INVOKE", target = PUT, ordinal = 0, remap = false))
	private float tgg$hurtRed(float v) {
		return TGGClient.ready() ? TGGClient.modules().damageTint.part(0, TGGClient.modules().hitColor.part(0, v)) : v;
	}

	@ModifyArg(method = SETUP, at = @At(value = "INVOKE", target = PUT, ordinal = 1, remap = false))
	private float tgg$hurtGreen(float v) {
		return TGGClient.ready() ? TGGClient.modules().damageTint.part(1, TGGClient.modules().hitColor.part(1, v)) : v;
	}

	@ModifyArg(method = SETUP, at = @At(value = "INVOKE", target = PUT, ordinal = 2, remap = false))
	private float tgg$hurtBlue(float v) {
		return TGGClient.ready() ? TGGClient.modules().damageTint.part(2, TGGClient.modules().hitColor.part(2, v)) : v;
	}

	@ModifyArg(method = SETUP, at = @At(value = "INVOKE", target = PUT, ordinal = 3, remap = false))
	private float tgg$hurtStrength(float v) {
		return TGGClient.ready() ? TGGClient.modules().damageTint.part(3, TGGClient.modules().hitColor.part(3, v)) : v;
	}

	/** Damage Tint: whose hurt tint is set up now (its kind, fade step and colour are worked out once). */
	@Inject(method = SETUP, at = @At("HEAD"))
	private void tgg$tintBegin(LivingEntity entity, float tickDelta, boolean combine, CallbackInfoReturnable<Boolean> cir) {
		if (TGGClient.ready()) {
			TGGClient.modules().damageTint.begin(entity, tickDelta);
		}
	}

	/** Damage Tint: the hurt tint shows for its own time (Minecraft's hurt timer as the tint sees it). */
	@Redirect(method = SETUP, at = @At(value = "FIELD", target = "Lnet/minecraft/entity/living/LivingEntity;damagedTimer:I"))
	private int tgg$tintHurt(LivingEntity entity) {
		return TGGClient.ready() ? TGGClient.modules().damageTint.hurtTimer(entity, entity.damagedTimer, false) : entity.damagedTimer;
	}

	@Redirect(method = SETUP, at = @At(value = "FIELD", target = "Lnet/minecraft/entity/living/LivingEntity;deathTicks:I"))
	private int tgg$tintDeath(LivingEntity entity) {
		return TGGClient.ready() ? TGGClient.modules().damageTint.hurtTimer(entity, entity.deathTicks, true) : entity.deathTicks;
	}

	@ModifyReturnValue(method = "shouldRenderNameTag(Lnet/minecraft/entity/living/LivingEntity;)Z", at = @At("RETURN"))
	private boolean tgg$ownNametag(boolean shown, LivingEntity entity) {
		return OwnNametag.shown(entity, shown);
	}
}
