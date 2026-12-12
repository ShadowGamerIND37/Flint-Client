package com.tggclient.client.render;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.tggclient.client.platform.FontRef;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;

/** The one font setting every TGGClient screen draws in (Minecraft's font or TGGClient's own), and what it leaves alone. */
class UiFontTest {
	@AfterEach
	void backToTGGClients() {
		UiFont.set(false);
	}

	@Test
	void outsideAnyScopeTheSettingDecides() {
		UiFont.set(false);
		assertEquals(PixelFace.OFF, PixelFace.everywhere());
		assertSame(TGGFonts.LABEL, PixelFace.shown(TGGFonts.LABEL), "TGGClient's own face as itself");
		UiFont.set(true);
		assertEquals(PixelFace.BY_SIZE, PixelFace.everywhere());
		assertTrue(PixelFace.shown(TGGFonts.LABEL) instanceof PixelFace, "Minecraft's font in its place");
		assertEquals(TGGFonts.LABEL.size, PixelFace.shown(TGGFonts.LABEL).size(), 1e-4, "at the size it stands in for");
	}

	@Test
	void aScreensScopeFollowsTheSettingToo() {
		UiFont.set(true);
		int was = UiFont.begin(3);
		try {
			assertEquals(3, PixelFace.everywhere(), "the screen's own pixel scale");
		} finally {
			UiFont.end(was);
		}
		UiFont.set(false);
		was = UiFont.begin(3);
		try {
			assertEquals(PixelFace.OFF, PixelFace.everywhere(), "TGGClient's faces as themselves");
			assertSame(TGGFonts.SMALL, PixelFace.shown(TGGFonts.SMALL));
		} finally {
			UiFont.end(was);
		}
		assertEquals(PixelFace.OFF, PixelFace.everywhere(), "back to the setting");
	}

	@Test
	void minecraftsOwnFacesStayAsTheyAre() {
		FontFace hud = new FontFace() {
			@Override
			public FontRef forScale(int scale) {
				return FontRef.MINECRAFT;
			}

			@Override
			public float size() {
				return 8;
			}

			@Override
			public float capHeightPx(int scale) {
				return 7 * scale;
			}

			@Override
			public boolean covers(String text) {
				return true;
			}

			@Override
			public boolean minecraft() {
				return true;
			}
		};
		UiFont.set(true);
		assertSame(hud, PixelFace.shown(hud), "the HUD keeps Minecraft's font at its own scale");
		PixelFace fixed = PixelFace.fixed(2);
		UiFont.set(false);
		assertSame(fixed, PixelFace.shown(fixed), "a label drawn in Minecraft's font on purpose (a map's) stays");
	}

	@Test
	void aChangeIsCountedSoLayoutsAreMadeAgain() {
		UiFont.set(false);
		int before = UiFont.version();
		UiFont.set(false);
		assertEquals(before, UiFont.version(), "the same font: nothing to lay out");
		UiFont.set(true);
		assertNotEquals(before, UiFont.version());
	}

	@Test
	void gothicIsOneOfTGGClientsOwnFacesNotMinecrafts() {
		UiFont.setFamily(UiFont.Family.GOTHIC);
		assertTrue(UiFont.gothic(), "the gothic face is on");
		assertEquals(false, UiFont.minecraft(), "it is not Minecraft's font");
		// Outside any scope the gothic face follows the TGGClient road (OFF), not the pixel road, so TGGFonts/ScaledFont pick the gothic file.
		assertEquals(PixelFace.OFF, PixelFace.everywhere(), "TGGClient's faces as themselves (gothic chosen in TGGFonts)");
		assertSame(TGGFonts.LABEL, PixelFace.shown(TGGFonts.LABEL), "the face stays a TGGClient face, not a PixelFace");
	}

	@Test
	void eachFaceIsCountedSoLayoutsAreMadeAgain() {
		UiFont.setFamily(UiFont.Family.DEFAULT);
		int atDefault = UiFont.version();
		UiFont.setFamily(UiFont.Family.GOTHIC);
		assertNotEquals(atDefault, UiFont.version(), "default to gothic re-lays out");
		int atGothic = UiFont.version();
		UiFont.setFamily(UiFont.Family.MINECRAFT);
		assertNotEquals(atGothic, UiFont.version(), "gothic to Minecraft re-lays out");
	}
}
