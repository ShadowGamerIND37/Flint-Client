package com.tggclient.client.control.feature;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;

import com.google.gson.JsonArray;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.Locale;
import java.util.UUID;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;

class TGGPlayersTest {
	@AfterEach
	void reset() {
		TGGPlayers.setOwn(TGGPlayers.Tag.DEFAULT);
		TGGPlayers.forgetChoice();
		TGGPlayers.clear();
	}

	@Test
	void youOwnTheTGGMarkAndTheOneTGGGivesAndWearTheOneYouPick() {
		assertEquals(java.util.List.of(TGGPlayers.Tag.DEFAULT), TGGPlayers.owned(), "everyone has the TGGClient mark");
		TGGPlayers.wear(TGGPlayers.Tag.OWNER);
		assertEquals(TGGPlayers.Tag.DEFAULT, TGGPlayers.worn(), "a mark that isn't yours can't be worn");
		TGGPlayers.setOwn(TGGPlayers.Tag.STAFF);
		assertEquals(java.util.List.of(TGGPlayers.Tag.STAFF, TGGPlayers.Tag.DEFAULT), TGGPlayers.owned());
		assertEquals(TGGPlayers.Tag.STAFF, TGGPlayers.worn(), "the given mark is worn until you pick another");
		TGGPlayers.wear(TGGPlayers.Tag.DEFAULT);
		assertEquals(TGGPlayers.Tag.DEFAULT, TGGPlayers.worn());
		TGGPlayers.setOwn(TGGPlayers.Tag.DEVELOPER);
		assertEquals(TGGPlayers.Tag.DEFAULT, TGGPlayers.worn(), "the choice of the TGGClient mark stays with a new given mark");
		TGGPlayers.wear(TGGPlayers.Tag.DEVELOPER);
		TGGPlayers.setOwn(TGGPlayers.Tag.DEFAULT);
		assertEquals(TGGPlayers.Tag.DEFAULT, TGGPlayers.worn(), "a mark TGGClient took away is no longer worn");
	}

	@Test
	void youWearTheDefaultMarkUntilTGGGivesYouAnother() {
		assertEquals(TGGPlayers.Tag.DEFAULT, TGGPlayers.own());
		TGGPlayers.setOwnNamed("content_creator");
		assertEquals(TGGPlayers.Tag.CONTENT_CREATOR, TGGPlayers.own());
		TGGPlayers.setOwnNamed("nobody");
		assertEquals(TGGPlayers.Tag.CONTENT_CREATOR, TGGPlayers.own(), "an unknown name changes nothing");
	}

	@Test
	void otherPlayersHaveAMarkOnlyOnceKnown() {
		UUID someone = UUID.randomUUID();
		assertNull(TGGPlayers.tag(someone));
		TGGPlayers.set(someone, TGGPlayers.Tag.STAFF);
		assertEquals(TGGPlayers.Tag.STAFF, TGGPlayers.tag(someone));
		TGGPlayers.clear();
		assertNull(TGGPlayers.tag(someone));
	}

	@Test
	void theAppsListIsWhatYouOwnAndTheStoresChoiceIsWorn() {
		TGGPlayers.setOwn(TGGPlayers.Tag.STAFF);
		TGGPlayers.fromLauncher(java.util.List.of("default", "staff", "vip", "a_newer_mark"), "vip");
		assertEquals(java.util.List.of(TGGPlayers.Tag.DEFAULT, TGGPlayers.Tag.STAFF, TGGPlayers.Tag.VIP), TGGPlayers.owned(),
			"the app's marks in its order; a name this game doesn't know is left out");
		assertEquals(TGGPlayers.Tag.VIP, TGGPlayers.worn(), "the one the Store says others see");
		TGGPlayers.setOwn(TGGPlayers.Tag.DEFAULT);
		assertEquals(TGGPlayers.Tag.VIP, TGGPlayers.worn(), "presence doesn't change your own mark while the app's list is there");
		TGGPlayers.wear(TGGPlayers.Tag.OWNER);
		assertEquals(TGGPlayers.Tag.VIP, TGGPlayers.worn(), "a mark that isn't yours can't be worn");
		TGGPlayers.wear(TGGPlayers.Tag.DEFAULT);
		assertEquals(TGGPlayers.Tag.DEFAULT, TGGPlayers.worn(), "a pick shows at once, before the Store answers");
		TGGPlayers.fromLauncher(java.util.List.of("default", "staff", "vip"), "default");
		assertEquals(TGGPlayers.Tag.DEFAULT, TGGPlayers.worn(), "the Store's answer");
		assertNull(TGGPlayers.pick(), "the answer replaces the pick on its way");
	}

	@Test
	void aRefusedPickRollsBack() {
		TGGPlayers.fromLauncher(java.util.List.of("default", "staff"), "staff");
		TGGPlayers.Tag before = TGGPlayers.pick();
		TGGPlayers.wear(TGGPlayers.Tag.DEFAULT);
		assertEquals(TGGPlayers.Tag.DEFAULT, TGGPlayers.worn());
		TGGPlayers.restorePick(before);
		assertEquals(TGGPlayers.Tag.STAFF, TGGPlayers.worn(), "back to what the Store says");
	}

	@Test
	void theTGGMarkIsAlwaysThereAndNoListMeansTodaysMarks() {
		TGGPlayers.fromLauncher(java.util.List.of("staff"), "nobody");
		assertEquals(java.util.List.of(TGGPlayers.Tag.DEFAULT, TGGPlayers.Tag.STAFF), TGGPlayers.owned());
		assertEquals(TGGPlayers.Tag.DEFAULT, TGGPlayers.worn(), "an unknown choice shows the TGGClient mark");
		assertEquals(true, TGGPlayers.fromLauncher());
		TGGPlayers.fromLauncher(null, null);
		assertEquals(false, TGGPlayers.fromLauncher());
		TGGPlayers.setOwn(TGGPlayers.Tag.DEVELOPER);
		assertEquals(java.util.List.of(TGGPlayers.Tag.DEVELOPER, TGGPlayers.Tag.DEFAULT), TGGPlayers.owned(), "as before: worked out here");
		assertEquals(TGGPlayers.Tag.DEVELOPER, TGGPlayers.worn());
		TGGPlayers.fromLauncher(java.util.List.of("default", "owner"), "owner");
		TGGPlayers.forgetChoice();
		assertEquals(false, TGGPlayers.fromLauncher(), "another account: the app's list goes");
	}

	@Test
	void eachTagsGlyphIsItsPictureInTheBadgeFont() throws Exception {
		try (InputStream in = TGGPlayersTest.class.getResourceAsStream("/assets/tgglauncher/font/badge.json")) {
			assertNotNull(in, "the badge font ships");
			JsonObject font = JsonParser.parseReader(new InputStreamReader(in, StandardCharsets.UTF_8)).getAsJsonObject();
			JsonArray providers = font.getAsJsonArray("providers");
			assertEquals(TGGPlayers.Tag.values().length, providers.size());
			for (TGGPlayers.Tag tag : TGGPlayers.Tag.values()) {
				JsonObject provider = providers.get(tag.ordinal()).getAsJsonObject();
				assertEquals(String.valueOf(tag.glyph()), provider.getAsJsonArray("chars").get(0).getAsString());
				String file = "tgglauncher:font/tag_" + tag.name().toLowerCase(Locale.ROOT) + ".png";
				assertEquals(file, provider.get("file").getAsString());
				assertNotNull(TGGPlayersTest.class.getResource("/assets/tgglauncher/textures/font/tag_" + tag.name().toLowerCase(Locale.ROOT) + ".png"),
					tag + "'s picture ships");
			}
		}
	}
}
