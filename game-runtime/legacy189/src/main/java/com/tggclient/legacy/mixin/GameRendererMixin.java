package com.tggclient.legacy.mixin;

import com.tggclient.legacy.TGGClient;
import net.minecraft.client.options.GameOptions;
import net.minecraft.client.render.GameRenderer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.Redirect;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * Zoom narrows the world's field of view (and the hand's, when asked), slows the mouse, calms view bobbing and sets the glide; Brightness builds the light map with its own
 * gamma; Motion Blur blurs the terrain before the entities and the finished world before the hand.
 */
@Mixin(GameRenderer.class)
public abstract class GameRendererMixin {
	@org.spongepowered.asm.mixin.Unique
	private static long lastFrameNanos;

	/** Crosshair: Minecraft's 3D debug axes give way to TGGClient's crosshair while F3 is open, unless it keeps Minecraft's. */
	@Inject(method = "renderAxisIndicators(F)V", at = @At("HEAD"), cancellable = true)
	private void tgg$debugAxes(float tickDelta, CallbackInfo ci) {
		if (TGGClient.ready() && TGGClient.modules().crosshair.overDebug()) {
			ci.cancel();
		}
	}

	@Inject(method = "getFov(FZ)F", at = @At("RETURN"), cancellable = true)
	private void tgg$zoom(float tickDelta, boolean world, CallbackInfoReturnable<Float> cir) {
		if (TGGClient.ready() && TGGClient.modules().zoom.enabled()) {
			float factor = TGGClient.modules().zoom.factor(tickDelta, world);
			if (factor != 1) {
				cir.setReturnValue(cir.getReturnValue() / factor);
			}
		}
	}

	/** Over the screen just drawn: what TGGClient says about the files put into the game's folders ({@code GameFolders}). */
	@Inject(method = "render(FJ)V", at = @At(value = "INVOKE", target = "Lnet/minecraft/client/gui/screen/Screen;render(IIF)V", shift = At.Shift.AFTER))
	private void tgg$folderNotice(float tickDelta, long startTime, CallbackInfo ci) {
		net.minecraft.client.Minecraft mc = net.minecraft.client.Minecraft.getInstance();
		if (mc.screen != null) {
			com.tggclient.legacy.Watermark189.draw(mc, mc.screen);
			com.tggclient.legacy.GameFolders.drawNotice(mc, mc.screen);
		}
	}

	/** The frame is drawn (the world, the HUD, any screen): TGGClient Friends' notices go over all of it ({@code FriendNotices189}). */
	@Inject(method = "render(FJ)V", at = @At("TAIL"))
	private void tgg$friendNotices(float tickDelta, long startTime, CallbackInfo ci) {
		com.tggclient.legacy.FriendNotices189.draw(net.minecraft.client.Minecraft.getInstance());
	}

	/** A new frame: the shared screens' animations and mask atlas count frames from here ({@code ui.TGGFrame}). */
	@Inject(method = "render(FJ)V", at = @At("HEAD"))
	private void tgg$frame(float tickDelta, long startTime, CallbackInfo ci) {
		com.tggclient.client.ui.TGGFrame.advance();
		com.tggclient.legacy.HudTiming.frame++;
		// The frame times the FPS module reads (shared FrameStats, recorded only while something reads them), and how far this frame
		// is between two ticks.
		long now = System.nanoTime();
		if (lastFrameNanos != 0) {
			com.tggclient.client.perf.FrameStats.record(now - lastFrameNanos);
		}
		lastFrameNanos = now;
		com.tggclient.client.platform.HudData.setPartialTick(tickDelta);
		// Visual Polish: the block atlas filtering (nothing to do unless it changed).
		if (TGGClient.ready()) {
			TGGClient.modules().visualPolish.frame(net.minecraft.client.Minecraft.getInstance());
		}
	}

	@Redirect(method = "render(FJ)V", at = @At(value = "FIELD", target = "Lnet/minecraft/client/options/GameOptions;mouseSensitivity:F"))
	private float tgg$sensitivity(GameOptions options) {
		float own = options.mouseSensitivity;
		if (TGGClient.ready() && TGGClient.modules().zoom.enabled()) {
			return TGGClient.modules().zoom.sensitivity(own);
		}
		return own;
	}

	/** Zoom: view bobbing calmer while zoomed (relative view bobbing). */
	@org.spongepowered.asm.mixin.injection.ModifyVariable(method = "applyViewBobbing(F)V", at = @At("STORE"), index = 5)
	private float tgg$zoomBob(float bob) {
		return TGGClient.ready() ? TGGClient.modules().zoom.bob(bob) : bob;
	}

	/** Zoom: the cinematic camera's glide while zooming, by its cinematic camera percentage (each tick's smoothing). */
	@org.spongepowered.asm.mixin.injection.ModifyArg(method = "tick()V", at = @At(value = "INVOKE",
		target = "Lnet/minecraft/client/util/SmoothUtil;smooth(FF)F"), index = 1)
	private float tgg$zoomGlide(float smoother) {
		return TGGClient.ready() ? TGGClient.modules().zoom.smoother(smoother) : smoother;
	}

	@Redirect(method = "updateLightMap(F)V", at = @At(value = "FIELD", target = "Lnet/minecraft/client/options/GameOptions;gamma:F"))
	private float tgg$gamma(GameOptions options) {
		return TGGClient.ready() ? TGGClient.modules().brightness.gamma(options.gamma) : options.gamma;
	}

	/** Waypoints: the camera's matrices for the labels, and the waypoints' blocks, after the translucent blocks and before the hand. */
	@Inject(method = "render(IFJ)V", at = @At(value = "INVOKE_STRING", target = "Lnet/minecraft/util/profiler/Profiler;swap(Ljava/lang/String;)V",
		args = "ldc=hand"))
	private void tgg$waypoints(int pass, float tickDelta, long limit, CallbackInfo ci) {
		if (TGGClient.ready() && TGGClient.modules().waypoints.enabled()) {
			try {
				com.tggclient.legacy.waypoints.WaypointRenderer.world(tickDelta);
			} catch (RuntimeException e) {
				TGGClient.fault(TGGClient.modules().waypoints, e);
			}
		}
	}

	/**
	 * Motion Blur's early pass: after the solid and cutout terrain, before any entity (the split Natural Motion Blur makes, so
	 * players and mobs aren't blurred by your own movement).
	 */
	@Inject(method = "render(IFJ)V", at = @At(value = "INVOKE_STRING", target = "Lnet/minecraft/util/profiler/Profiler;swap(Ljava/lang/String;)V",
		args = "ldc=entities"))
	private void tgg$motionBlurEarly(int pass, float tickDelta, long limit, CallbackInfo ci) {
		if (TGGClient.ready() && TGGClient.modules().motionBlur.enabled()) {
			try {
				TGGClient.modules().motionBlur.early(pass, tickDelta);
			} catch (RuntimeException e) {
				TGGClient.fault(TGGClient.modules().motionBlur, e);
			}
		}
	}

	/** Motion Blur's late pass: the finished world, before the depth is cleared for the hand (the hand and the HUD stay sharp). */
	@Inject(method = "render(IFJ)V", at = @At(value = "INVOKE_STRING", target = "Lnet/minecraft/util/profiler/Profiler;swap(Ljava/lang/String;)V",
		args = "ldc=hand"))
	private void tgg$motionBlur(int pass, float tickDelta, long limit, CallbackInfo ci) {
		if (TGGClient.ready() && TGGClient.modules().motionBlur.enabled()) {
			try {
				TGGClient.modules().motionBlur.late(pass, tickDelta);
			} catch (RuntimeException e) {
				TGGClient.fault(TGGClient.modules().motionBlur, e);
			}
		}
	}
}
