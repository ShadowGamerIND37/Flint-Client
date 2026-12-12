package com.tggclient.client.render;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

class FontCoverageTest {
	@Test
	void latinTextUsesTGGClientsFontsAndOtherScriptsFallBack() {
		assertTrue(TGGFonts.LABEL.covers("Singleplayer"));
		assertTrue(TGGFonts.LABEL.covers("Tryb wieloosobowy – Łódź"), "Polish and dashes are covered");
		assertTrue(TGGFonts.LABEL.covers("TGGClient 0.4.0 · Minecraft 26.3"));
		assertFalse(TGGFonts.LABEL.covers("单人游戏"), "CJK falls back to Minecraft's font");
		assertFalse(TGGFonts.LABEL.covers("Одиночная игра"), "Cyrillic falls back to Minecraft's font");
		assertTrue(TGGFonts.WORDMARK.covers("TGGCLIENT"));
		assertFalse(TGGFonts.WORDMARK.covers("Ł"), "the wordmark font only has Latin-1");
	}

	@Test
	void capHeightScalesWithTheGuiScale() {
		float one = TGGFonts.LABEL.capHeightPx(1);
		assertTrue(Math.abs(TGGFonts.LABEL.capHeightPx(4) - 4 * one) < 1e-4);
	}
}
