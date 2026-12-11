package com.tggclient.client.mixin.feature;

import com.tggclient.client.control.platform.FullscreenMode;
import com.tggclient.client.control.platform.FullscreenMode.Kind;
import com.mojang.blaze3d.platform.Monitor;
import com.mojang.blaze3d.platform.VideoMode;
import com.mojang.blaze3d.platform.Window;
import java.util.Optional;
import org.lwjgl.glfw.GLFW;
import org.lwjgl.glfw.GLFWVidMode;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.Redirect;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * 26.1 (1.21.x and 1.19.x carry the same class as FullscreenModeMixin): TGGClient's Borderless fullscreen. Minecraft's
 * own code decides everything about a resolution change, as in vanilla: when it applies (F11; Video Settings' Fullscreen
 * Resolution when the screen closes: changeFullscreenVideoMode), which monitor and video mode (findBestMonitor,
 * getPreferredVidMode), and the windowed size it keeps and puts back (setMode). TGGClient only replaces the one GLFW call that makes
 * the window: with the switch on and that mode the screen's own ("Current", or the desktop's mode picked), it is an undecorated
 * window over the whole monitor at the desktop's resolution, as 26.x's own non-exclusive fullscreen (Alt+Tab is instant, Windows
 * composes the game like any window, so a screen capture gets every frame), one pixel wider than the monitor so Windows doesn't
 * promote it to exclusive presentation. Any other mode, or the switch off: Minecraft's own exclusive call, unchanged.
 *
 * <p>The smoothing around it: the window's place (the monitor the next change picks), size (the mouse's scale) and framebuffer
 * are read back afterwards (Minecraft sets them to the picked mode before asking, and a borderless window that didn't change size
 * or place sends no event); the screen's own mode is never read from an exclusive window; TGGClient's switch changed while
 * fullscreen makes the window again through Minecraft's changeFullscreenVideoMode; and for a few seconds after leaving
 * exclusive, the borderless window is put back if Windows resized it. Only GLFW calls.
 *
 * <p>Minecraft's own non-exclusive fullscreen here is GLFW's soft fullscreen, a window hint that never switches the display's
 * mode and can't be changed once the window exists (GLFW 3.5: "Invalid window attribute 0x00020010"), so the window is made
 * without it (SoftFullscreenMixin) and TGGClient makes the borderless window, as on 1.21.x.
 */
@Mixin(Window.class)
abstract class FullscreenWindowMixin {
	@Shadow
	private Optional<VideoMode> preferredFullscreenVideoMode;
	@Shadow
	private int x;
	@Shadow
	private int y;
	@Shadow
	private int width;
	@Shadow
	private int height;
	@Shadow
	private int framebufferWidth;
	@Shadow
	private int framebufferHeight;
	@Shadow
	private boolean dirty;

	@Unique
	private boolean tgg$borderless;
	/** What the last setMode made (TGGClient's switch changed while fullscreen: made again when this would change). */
	@Unique
	private Kind tgg$applied = Kind.WINDOWED;
	@Unique
	private boolean tgg$switchSeen = true;
	/** The desktop's own mode of the monitor last seen (GLFW reports the exclusive mode while one is on: FullscreenMode.desktopSource). */
	@Unique
	private long tgg$desktopOf;
	@Unique
	private int tgg$desktopW;
	@Unique
	private int tgg$desktopH;
	@Unique
	private int tgg$desktopHz;
	/**
	 * Until when (System.nanoTime) the borderless window's size is checked each frame after leaving exclusive fullscreen: as the
	 * desktop's mode comes back, Windows fits the window to the monitor (2560 wide, not 2561), after the window was sized.
	 */
	@Unique
	private long tgg$settleUntil;
	@Unique
	private long tgg$handle;

	/** While TGGClient's borderless window is up it counts as fullscreen, so switching again doesn't take it for the windowed size. */
	@Redirect(method = "setMode", at = @At(value = "INVOKE", target = "Lorg/lwjgl/glfw/GLFW;glfwGetWindowMonitor(J)J", remap = false))
	private long tgg$monitorNow(long handle) {
		return tgg$borderless ? 1L : GLFW.glfwGetWindowMonitor(handle);
	}

	@Redirect(method = "setMode", at = @At(value = "INVOKE", target = "Lorg/lwjgl/glfw/GLFW;glfwSetWindowMonitor(JJIIIII)V", remap = false))
	private void tgg$setMonitor(long handle, long monitor, int x, int y, int width, int height, int refreshRate) {
		tgg$handle = handle;
		boolean switchOn = FullscreenMode.borderlessOn();
		tgg$switchSeen = switchOn;
		Kind kind = monitor == 0 ? Kind.WINDOWED : tgg$desktop(handle, monitor) ? FullscreenMode.kind(true, switchOn,
			preferredFullscreenVideoMode.isPresent(), width, height, refreshRate, tgg$desktopW, tgg$desktopH, tgg$desktopHz) : Kind.EXCLUSIVE;
		tgg$applied = kind;
		if (kind == Kind.BORDERLESS) {
			int[] left = new int[1];
			int[] top = new int[1];
			if (GLFW.glfwGetWindowMonitor(handle) != 0) {
				// From exclusive fullscreen: back to a window first (the desktop's mode comes back with it).
				tgg$settleUntil = System.nanoTime() + 3_000_000_000L;
				GLFW.glfwGetMonitorPos(monitor, left, top);
				GLFW.glfwSetWindowMonitor(handle, 0, left[0], top[0], tgg$desktopW, tgg$desktopH, GLFW.GLFW_DONT_CARE);
			}
			GLFW.glfwGetMonitorPos(monitor, left, top);
			if (!tgg$borderless) {
				GLFW.glfwSetWindowAttrib(handle, GLFW.GLFW_DECORATED, GLFW.GLFW_FALSE);
			}
			GLFW.glfwSetWindowMonitor(handle, 0, left[0], top[0], tgg$desktopW, tgg$desktopH, GLFW.GLFW_DONT_CARE);
			tgg$borderless = true;
			tgg$readBack(handle);
			FullscreenMode.log("borderless at the screen's own " + tgg$desktopW + "x" + tgg$desktopH + "@" + tgg$desktopHz + "; window "
				+ this.width + "x" + this.height + " at " + this.x + "," + this.y + ", framebuffer " + framebufferWidth + "x" + framebufferHeight);
			return;
		}
		if (tgg$borderless) {
			GLFW.glfwSetWindowAttrib(handle, GLFW.GLFW_DECORATED, GLFW.GLFW_TRUE);
			tgg$borderless = false;
		}
		GLFW.glfwSetWindowMonitor(handle, monitor, x, y, width, height, refreshRate);
		tgg$readBack(handle);
		if (monitor != 0) {
			GLFWVidMode now = GLFW.glfwGetVideoMode(monitor);
			FullscreenMode.log("exclusive " + width + "x" + height + "@" + refreshRate + "; display " + (now == null ? "?"
				: now.width() + "x" + now.height() + "@" + now.refreshRate()) + ", window " + this.width + "x" + this.height + ", framebuffer "
				+ framebufferWidth + "x" + framebufferHeight);
		} else {
			FullscreenMode.log("windowed " + this.width + "x" + this.height + " at " + this.x + "," + this.y);
		}
	}

	/**
	 * Each frame: TGGClient's switch changed while fullscreen (tgg$followSwitch); and for a few seconds after leaving exclusive
	 * fullscreen, the borderless window back to its size if Windows changed it (the resize reaches Minecraft through its own GLFW
	 * size callbacks, as any resize does).
	 */
	@Inject(method = "updateFullscreenIfChanged", at = @At("TAIL"))
	private void tgg$frame(CallbackInfo ci) {
		tgg$followSwitch();
		if (tgg$settleUntil == 0L) {
			return;
		}
		if (!tgg$borderless || System.nanoTime() > tgg$settleUntil) {
			tgg$settleUntil = 0L;
			return;
		}
		int[] w = new int[1];
		int[] h = new int[1];
		GLFW.glfwGetWindowSize(tgg$handle, w, h);
		if (w[0] != tgg$desktopW || h[0] != tgg$desktopH) {
			int[] left = new int[1];
			int[] top = new int[1];
			GLFW.glfwGetMonitorPos(tgg$desktopOf, left, top);
			GLFW.glfwSetWindowMonitor(tgg$handle, 0, left[0], top[0], tgg$desktopW, tgg$desktopH, GLFW.GLFW_DONT_CARE);
			FullscreenMode.log("borderless resized back to " + (tgg$desktopW) + "x" + tgg$desktopH + " (Windows had made it " + w[0] + "x" + h[0] + ")");
		}
	}

	/**
	 * TGGClient's Borderless switch changed while fullscreen: when that changes what the window is (FullscreenMode.reapply), it is made
	 * again through Minecraft's own path, as Video Settings closing does (changeFullscreenVideoMode: setMode, then the resize).
	 */
	@Unique
	private void tgg$followSwitch() {
		boolean switchOn = FullscreenMode.borderlessOn();
		if (switchOn == tgg$switchSeen) {
			return;
		}
		tgg$switchSeen = switchOn;
		Window window = (Window) (Object) this;
		if (!window.isFullscreen() || tgg$applied == Kind.WINDOWED || tgg$desktopOf == 0) {
			return;
		}
		Monitor monitor = window.findBestMonitor();
		if (monitor == null) {
			return;
		}
		VideoMode mode = monitor.getPreferredVidMode(preferredFullscreenVideoMode);
		Kind wanted = FullscreenMode.kind(true, switchOn, preferredFullscreenVideoMode.isPresent(), mode.getWidth(), mode.getHeight(),
			mode.getRefreshRate(), tgg$desktopW, tgg$desktopH, tgg$desktopHz);
		if (FullscreenMode.reapply(tgg$applied, wanted)) {
			FullscreenMode.log("Borderless fullscreen switched " + (switchOn ? "on" : "off") + " while fullscreen: " + tgg$applied + " -> " + wanted);
			dirty = true;
			window.changeFullscreenVideoMode();
		}
	}

	/** The desktop's mode of {@code monitor} into the fields (FullscreenMode.desktopSource). False when there is none. */
	@Unique
	private boolean tgg$desktop(long handle, long monitor) {
		switch (FullscreenMode.desktopSource(GLFW.glfwGetWindowMonitor(handle) != 0, tgg$desktopOf == monitor)) {
			case LIVE: {
				GLFWVidMode desktop = GLFW.glfwGetVideoMode(monitor);
				if (desktop == null) {
					return false;
				}
				tgg$keepDesktop(monitor, desktop.width(), desktop.height(), desktop.refreshRate());
				return true;
			}
			case MINECRAFTS_RECORD: {
				// Made exclusive at creation (Minecraft started in fullscreen): its record of the monitor is from before that.
				Monitor record = ((Window) (Object) this).findBestMonitor();
				if (record == null || record.getMonitor() != monitor) {
					return false;
				}
				VideoMode desktop = record.getCurrentMode();
				tgg$keepDesktop(monitor, desktop.getWidth(), desktop.getHeight(), desktop.getRefreshRate());
				return true;
			}
			default:
				return true;
		}
	}

	@Unique
	private void tgg$keepDesktop(long monitor, int w, int h, int hz) {
		tgg$desktopOf = monitor;
		tgg$desktopW = w;
		tgg$desktopH = h;
		tgg$desktopHz = hz;
	}

	/** The window's place (while not on a monitor), size (the mouse's scale) and framebuffer as they really are now. */
	@Unique
	private void tgg$readBack(long handle) {
		int[] w = new int[1];
		int[] h = new int[1];
		if (GLFW.glfwGetWindowMonitor(handle) == 0) {
			GLFW.glfwGetWindowPos(handle, w, h);
			this.x = w[0];
			this.y = h[0];
		}
		GLFW.glfwGetWindowSize(handle, w, h);
		if (w[0] > 0 && h[0] > 0) {
			this.width = w[0];
			this.height = h[0];
		}
		GLFW.glfwGetFramebufferSize(handle, w, h);
		if (w[0] > 0 && h[0] > 0) {
			framebufferWidth = w[0];
			framebufferHeight = h[0];
		}
	}
}
