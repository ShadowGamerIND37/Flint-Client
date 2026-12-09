package com.flintclient.legacy.ui;

import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.awt.image.BufferedImage;
import java.io.InputStream;
import javax.imageio.ImageIO;

/** The supplied TGGClient crest, rasterised at the pixel height it is shown at. Render thread. */
public final class Mark {
	public static final float ASPECT = 1.0F;
	private static BufferedImage crest;
	private static boolean tried;

	private Mark() {
	}

	public static int width(int heightPx) {
		return heightPx;
	}

	/** Draws the supplied crest {@code heightPx} tall with its top left at ({@code x}, {@code y}). */
	public static void draw(float x, float y, int heightPx, float alpha) {
		long key = Atlas.key(Atlas.KIND_MARK, heightPx, 0, 0);
		Atlas.Entry e = Atlas.get().find(key);
		if (e == null) {
			int size = Math.max(1, heightPx);
			e = Atlas.get().add(key, size, size, pixels(size));
		}
		Gfx.entry(e, x, y, Gfx.withAlpha(0xFFFFFF, alpha));
	}

	private static int[] pixels(int size) {
		int[] out = new int[size * size];
		BufferedImage source = crest();
		if (source == null) {
			return out;
		}
		BufferedImage scaled = new BufferedImage(size, size, BufferedImage.TYPE_INT_ARGB);
		Graphics2D g = scaled.createGraphics();
		try {
			g.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_BICUBIC);
			g.setRenderingHint(RenderingHints.KEY_ALPHA_INTERPOLATION, RenderingHints.VALUE_ALPHA_INTERPOLATION_QUALITY);
			g.drawImage(source, 0, 0, size, size, null);
		} finally {
			g.dispose();
		}
		scaled.getRGB(0, 0, size, size, out, 0, size);
		return out;
	}

	private static BufferedImage crest() {
		if (!tried) {
			tried = true;
			try (InputStream in = Mark.class.getResourceAsStream("/assets/flintclient/tggclient-icon.png")) {
				if (in != null) {
					crest = ImageIO.read(in);
				}
			} catch (Exception ignored) {
				// The UI remains usable if a custom runtime omits the optional brand picture.
			}
		}
		return crest;
	}
}
