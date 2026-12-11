package com.tggclient.qa;

import java.lang.reflect.Field;

/**
 * TGGClient's zoomed text for before/after shots: {@code call com.tggclient.qa.QaText.crispZoom false} draws text under a zoom as
 * enlarged glyphs (as before the fix), {@code true} rasterised for its zoomed size (Canvas.crispZoomedText). Dev-only.
 */
public final class QaText {
	private QaText() {
	}

	public static String crispZoom(Boolean on) throws ReflectiveOperationException {
		Field f = Class.forName("com.tggclient.client.render.Canvas").getDeclaredField("crispZoomedText");
		f.setAccessible(true);
		f.setBoolean(null, on);
		return "crispZoomedText=" + f.getBoolean(null);
	}
}
