package com.tggclient.client.render;

import static org.junit.jupiter.api.Assertions.assertEquals;

import org.junit.jupiter.api.Test;

class FontFaceTest {
	@Test
	void theRolesKeepTheirSizesAsFaces() {
		// The main menu's text depends on these: FontFace must not change them.
		FontFace label = TGGFonts.LABEL;
		assertEquals(4.6F, label.size());
		assertEquals(TGGFonts.LABEL.size, label.size());
		assertEquals(7.0F, TGGFonts.HEADING.size());
		assertEquals(2.9F, TGGFonts.CAPS.size());
		assertEquals(TGGFonts.SMALL.size * TGGFonts.SMALL.capHeight * 3, TGGFonts.SMALL.capHeightPx(3), 1e-5);
	}
}
