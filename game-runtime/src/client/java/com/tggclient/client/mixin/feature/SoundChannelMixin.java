package com.tggclient.client.mixin.feature;

import com.tggclient.client.control.platform.Mc263SoundFilters;
import com.tggclient.client.control.platform.sound.SoundPhysics;
import com.tggclient.client.control.platform.sound.SoundStart;
import com.tggclient.client.control.platform.sound.TaggedChannel;
import com.mojang.blaze3d.audio.Channel;
import net.minecraft.resources.Identifier;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.ModifyVariable;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * A sound channel as TGGClient's sound mods see it: its place and whether it's relative to you, which sound it plays (tagged
 * by {@code SoundEngineTagMixin}), and, just before it plays, Sound Physics' echo and muffling (or Sound Filters', while
 * Sound Physics is off) and Ambient Sounds' random start. Sound Physics also stretches its fade-out distance.
 */
@Mixin(Channel.class)
abstract class SoundChannelMixin implements TaggedChannel {
	@Shadow
	@Final
	private int source;
	@Unique
	private double tgg$x;
	@Unique
	private double tgg$y;
	@Unique
	private double tgg$z;
	@Unique
	private boolean tgg$relative;
	@Unique
	private @Nullable Identifier tgg$sound;
	@Unique
	private @Nullable SoundSource tgg$category;
	@Unique
	private boolean tgg$randomOffset;

	@Inject(method = "setSelfPosition", at = @At("HEAD"))
	private void tgg$where(Vec3 position, CallbackInfo callback) {
		tgg$x = position.x;
		tgg$y = position.y;
		tgg$z = position.z;
	}

	@Inject(method = "setRelative", at = @At("HEAD"))
	private void tgg$relative(boolean relative, CallbackInfo callback) {
		tgg$relative = relative;
	}

	@Inject(method = "play", at = @At("HEAD"))
	private void tgg$filters(CallbackInfo callback) {
		if (tgg$randomOffset) {
			SoundStart.randomOffset(source);
		}
		if (!SoundPhysics.play(this, tgg$x, tgg$y, tgg$z)) {
			Mc263SoundFilters.play(source, tgg$x, tgg$y, tgg$z, tgg$relative);
		}
	}

	@ModifyVariable(method = "linearAttenuation", at = @At("HEAD"), ordinal = 0, argsOnly = true)
	private float tgg$attenuation(float distance) {
		return SoundPhysics.attenuation(distance);
	}

	@Inject(method = "linearAttenuation", at = @At("RETURN"))
	private void tgg$referenceDistance(float distance, CallbackInfo callback) {
		SoundPhysics.afterAttenuation(source, distance);
	}

	@Override
	public int tgg$source() {
		return source;
	}

	@Override
	public void tgg$tag(Identifier sound, SoundSource category, boolean randomOffset) {
		tgg$sound = sound;
		tgg$category = category;
		tgg$randomOffset = randomOffset;
	}

	@Override
	public @Nullable Identifier tgg$sound() {
		return tgg$sound;
	}

	@Override
	public @Nullable SoundSource tgg$category() {
		return tgg$category;
	}

	@Override
	public boolean tgg$randomOffset() {
		return tgg$randomOffset;
	}
}
