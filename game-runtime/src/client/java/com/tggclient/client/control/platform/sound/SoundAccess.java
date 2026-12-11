package com.tggclient.client.control.platform.sound;

import com.tggclient.client.mixin.feature.SoundEngineAccessor;
import com.tggclient.client.mixin.feature.SoundManagerAccessor;
import java.util.Map;
import net.minecraft.client.Minecraft;
import net.minecraft.client.resources.sounds.SoundInstance;
import net.minecraft.client.sounds.ChannelAccess;
import org.jspecify.annotations.Nullable;

/** The sounds Minecraft is playing now and their channels (game thread). */
final class SoundAccess {
	private SoundAccess() {
	}

	static @Nullable Map<SoundInstance, ChannelAccess.ChannelHandle> playing(Minecraft mc) {
		Object engine = ((SoundManagerAccessor) mc.getSoundManager()).tgg$soundEngine();
		return engine == null ? null : ((SoundEngineAccessor) engine).tgg$instanceToChannel();
	}
}
