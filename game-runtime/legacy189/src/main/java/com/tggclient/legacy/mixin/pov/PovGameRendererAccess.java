package com.tggclient.legacy.mixin.pov;

import net.minecraft.client.render.GameRenderer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

/** POV on 1.8.9: the camera state the renderer keeps between frames (fog brightness, FOV, the light map), set for a POV frame. */
@Mixin(GameRenderer.class)
public interface PovGameRendererAccess {
	@Accessor("lightMapDirty")
	void tgg$povLightMapDirty(boolean dirty);

	@Accessor("fogBrightness")
	float tgg$povFogBrightness();

	@Accessor("fogBrightness")
	void tgg$povSetFogBrightness(float v);

	@Accessor("lastFogBrightness")
	float tgg$povLastFogBrightness();

	@Accessor("lastFogBrightness")
	void tgg$povSetLastFogBrightness(float v);

	@Accessor("fov")
	float tgg$povFov();

	@Accessor("fov")
	void tgg$povSetFov(float v);

	@Accessor("lastFov")
	float tgg$povLastFov();

	@Accessor("lastFov")
	void tgg$povSetLastFov(float v);
}
