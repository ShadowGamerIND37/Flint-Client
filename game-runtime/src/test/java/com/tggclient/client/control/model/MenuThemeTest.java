package com.tggclient.client.control.model;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

/** The menu's theme: the app's five looks and two fonts, read back from what was saved. */
class MenuThemeTest {
	@Test
	void missingPartsAreTGGClientsOwn() {
		assertEquals(MenuTheme.TGGCLIENT, new MenuTheme(null, null));
		assertEquals(MenuTheme.TGGCLIENT, MenuTheme.read(null, null));
		assertEquals(MenuTheme.TGGCLIENT, MenuTheme.read("plaid", "comic"));
	}

	@Test
	void savedPartsReadBack() {
		for (MenuTheme.Look look : MenuTheme.Look.values()) {
			for (MenuTheme.Font font : MenuTheme.Font.values()) {
				assertEquals(new MenuTheme(look, font), MenuTheme.read(look.id(), font.id()));
			}
		}
	}

	@Test
	void tggclientIsDawnsSlateWhiteAndOrange() {
		assertEquals(MenuTheme.Look.TGGCLIENT, MenuTheme.TGGCLIENT.look());
		assertEquals(0x0D0F12, MenuTheme.Look.TGGCLIENT.background);
		assertEquals(0xEDEDED, MenuTheme.Look.TGGCLIENT.ink);
		assertEquals(0xF97316, MenuTheme.TGGCLIENT.accentRgb());
		assertEquals(6, MenuTheme.Look.values().length, "Orange (TGGClient's own), Ice Cream, Mint, Cherry, Passion Fruit and Blueberry");
		assertEquals(java.util.List.of("Orange", "Ice Cream", "Mint", "Cherry", "Passion Fruit", "Blueberry"),
			java.util.Arrays.stream(MenuTheme.Look.values()).map(MenuTheme.Look::label).toList(), "the names shown, no \"TGGClient \" prefix");
		assertEquals(java.util.List.of("tggclient", "icecream", "moss", "bloodstone", "dusk", "aurora"),
			java.util.Arrays.stream(MenuTheme.Look.values()).map(MenuTheme.Look::id).toList(), "the saved ids are kept");
		assertEquals("Orange", MenuTheme.Look.TGGCLIENT.label());
		assertEquals("tggclient", MenuTheme.Look.TGGCLIENT.id(), "the id saved settings use is kept");
	}

	@Test
	void theRemovedEmberLookReadsAsTGGClientsOwn() {
		assertEquals(MenuTheme.Look.TGGCLIENT, MenuTheme.read("ember", "default").look());
	}

	@Test
	void obsidianWasRemadeAsIceCreamTheLightTheme() {
		assertEquals(MenuTheme.Look.ICE_CREAM, MenuTheme.read("obsidian", "default").look(), "a saved Obsidian keeps working");
		assertEquals("icecream", MenuTheme.Look.ICE_CREAM.id());
		assertEquals(MenuTheme.Look.ICE_CREAM, MenuTheme.read("icecream", null).look());
		assertTrue(MenuTheme.Look.ICE_CREAM.light());
		for (MenuTheme.Look look : MenuTheme.Look.values()) {
			assertEquals(look == MenuTheme.Look.ICE_CREAM, look.light(), look + " light");
		}
	}
}
