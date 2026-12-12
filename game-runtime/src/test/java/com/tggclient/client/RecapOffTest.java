package com.tggclient.client;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.junit.jupiter.api.Assumptions.assumeFalse;

import com.tggclient.client.control.model.Layout;
import com.tggclient.client.control.model.ModuleRegistry;
import com.tggclient.client.control.store.LayoutCodec;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;
import org.junit.jupiter.api.Test;

/**
 * A release built without Recap ({@link TGGFeatures#RECAP} off, 1.0.5): no module, none of its hooks merged, and a layout
 * saved by a TGGClient that had Recap on reads and saves without it, its Recap settings left in the file for the release that has it.
 */
class RecapOffTest {
	@Test
	void noRecapModule() {
		assumeFalse(TGGFeatures.RECAP);
		assertNull(ModuleRegistry.find("tggclient_clips"), "no Recap card, settings or Save clip key");
	}

	@Test
	void noneOfRecapsHooksAreMerged() throws Exception {
		assumeFalse(TGGFeatures.RECAP);
		// this line's own mixins: every Recap capture and POV hook is one the plugin leaves out, and nothing else is
		List<String> recap = new ArrayList<>();
		List<String> others = new ArrayList<>();
		for (String config : List.of("/tgglauncher.version.mixins.json", "/tgglauncher.client.mixins.json")) {
			try (InputStream in = RecapOffTest.class.getResourceAsStream(config)) {
				if (in == null) {
					continue;
				}
				JsonObject json = JsonParser.parseReader(new InputStreamReader(in, StandardCharsets.UTF_8)).getAsJsonObject();
				String pkg = json.get("package").getAsString();
				for (String side : List.of("mixins", "client")) {
					if (json.has(side)) {
						json.getAsJsonArray(side).forEach(e -> {
							String name = pkg + "." + e.getAsString();
							(TGGFeatures.recapMixin(name) ? recap : others).add(e.getAsString());
						});
					}
				}
			}
		}
		for (String name : recap) {
			assertTrue(name.startsWith("clips.") || name.startsWith("pov."), name);
		}
		for (String name : others) {
			assertFalse(name.startsWith("clips.") || name.startsWith("pov."), name + " is Recap's but would be merged");
		}
		assertFalse(new TGGMixinPlugin().shouldApplyMixin("net.minecraft.client.Minecraft", "com.tggclient.client.mixin.pov.PovMinecraftMixin"));
		assertFalse(new TGGMixinPlugin().shouldApplyMixin("x", "com.tggclient.client.mixin.clips.RecapPresentMixin"));
	}

	@Test
	void aLayoutSavedWithRecapOnReadsAndKeepsItsRecapSettings() {
		assumeFalse(TGGFeatures.RECAP);
		JsonObject saved = LayoutCodec.toJson(new Layout("default", "Default"));
		JsonObject clips = JsonParser.parseString("{\"enabled\":true,\"settings\":{\"saveClipKey\":\"key.keyboard.f8\",\"clipSeconds\":60}}").getAsJsonObject();
		saved.getAsJsonObject("modules").add("tggclient_clips", clips.deepCopy());
		Layout read = LayoutCodec.read(saved, "default");
		assertEquals(LayoutCodec.read(LayoutCodec.toJson(new Layout("default", "Default")), "default"), read, "Recap's entry changes nothing here");
		LayoutCodec.write(read, saved);
		assertEquals(clips, saved.getAsJsonObject("modules").getAsJsonObject("tggclient_clips"), "left in the file as it was, for a release with Recap");
	}
}
