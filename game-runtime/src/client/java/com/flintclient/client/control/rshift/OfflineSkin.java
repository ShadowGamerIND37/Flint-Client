package com.flintclient.client.control.rshift;

import com.flintclient.client.control.feature.CapePng;
import com.flintclient.client.platform.Texture;
import java.nio.file.Files;
import java.nio.file.Path;
import org.jspecify.annotations.Nullable;

/** Loads the launcher-saved skin for this offline identity once a world is ready. It is local to this game client. */
public final class OfflineSkin {
	private static boolean attempted;
	private static boolean worn;
	private static @Nullable Texture texture;
	private static boolean slim;

	private OfflineSkin() {
	}

	/** Called on the render thread from Minecraft's client tick. */
	public static void tick() {
		if (!com.flintclient.client.integrity.Integrity.active()) {
			return;
		}
		if (worn) {
			return;
		}
		if (!attempted) {
			attempted = true;
			load();
		}
		Texture skin = texture;
		if (skin != null) {
			try {
				worn = com.flintclient.client.platform.MenuHost.wearOwnSkin(skin, slim);
			} catch (RuntimeException | LinkageError e) {
				com.flintclient.client.FlintLog.LOGGER.warn("TGGClient: couldn't apply this offline identity's saved local skin", e);
				worn = true;
				skin.release();
				texture = null;
			}
		}
	}

	private static void load() {
		String path = System.getenv("FLINT_OFFLINE_SKIN_PATH");
		if (path == null || path.isBlank()) {
			return;
		}
		try {
			Path file = Path.of(path);
			if (!Files.isRegularFile(file) || Files.size(file) > 64 * 1024) {
				return;
			}
			CapePng.Image image = CapePng.decode(Files.readAllBytes(file), 64, 64);
			if (image.width() != 64 || image.height() != 64 && image.height() != 32) {
				return;
			}
			int[] pixels = WardrobeModel.modernSkin(image.argb(), image.width(), image.height());
			texture = Texture.upload("offline/skin", 64, 64, pixels, false);
			slim = "slim".equals(System.getenv("FLINT_OFFLINE_SKIN_MODEL"));
		} catch (Exception | LinkageError e) {
			com.flintclient.client.FlintLog.LOGGER.warn("TGGClient: couldn't read this offline identity's saved local skin", e);
		}
	}
}
