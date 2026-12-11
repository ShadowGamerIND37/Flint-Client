package com.flintclient.client.control.feature;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.flintclient.client.cosmetics.CosmeticGeometry;
import com.flintclient.client.cosmetics.CosmeticKind;
import com.flintclient.client.cosmetics.DevCosmetics;
import com.flintclient.client.cosmetics.ModelItem;
import com.flintclient.client.control.feature.CapePng;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import org.junit.jupiter.api.Assumptions;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

class FreeCosmeticsTest {
	@Test
	void starterCollectionInstallsAndLoadsAsIndependentFreeModels(@TempDir Path root) throws Exception {
		FreeCosmetics.load(root.resolve("packs"), null);
		List<DevCosmetics.DevItem> packs = DevCosmetics.read(root.resolve("packs"));
		assertTrue(packs.size() >= 7, "the seven original starter models are installed");
		for (DevCosmetics.DevItem pack : packs) {
			ModelItem item = pack.item();
			assertTrue(item.id().startsWith("dev-starter_"));
			assertTrue(item.kind() != CosmeticKind.EMOTE);
			assertNotNull(item.geometry());
			CosmeticGeometry.parse(Files.readAllBytes(Path.of(item.geometry().url())));
			CapePng.Image texture = CapePng.decode(Files.readAllBytes(Path.of(item.texture().url())), 128, 128);
			assertEquals(32, texture.width());
			assertEquals(32, texture.height());
		}
		assertTrue(FreeCosmetics.items().stream().anyMatch(i -> "wings".equals(i.kind())));
		assertTrue(FreeCosmetics.items().stream().allMatch(i -> i.owned() && i.price() < 0));
	}

	@Test
	void localEquipIsSlotCheckedAndPersists(@TempDir Path root) throws Exception {
		Path packs = root.resolve("packs");
		Path config = root.resolve("settings.json");
		FreeCosmetics.load(packs, config);
		ItemIds ids = new ItemIds(FreeCosmetics.items().stream().filter(i -> "wings".equals(i.kind())).findFirst().orElseThrow().id());
		assertFalse(FreeCosmetics.equip("head", ids.wings));
		assertTrue(FreeCosmetics.equip("back", ids.wings));
		assertEquals(ids.wings, FreeCosmetics.equipped("back"));
		assertEquals(ids.wings, FreeCosmetics.worn().stream().filter(i -> i.kind() == CosmeticKind.WINGS).findFirst().orElseThrow().id());

		// Loading the same configuration against another root simulates a fresh client session, not a stale in-memory selection.
		FreeCosmetics.load(root.resolve("other-packs"), null);
		FreeCosmetics.load(packs, config);
		assertEquals(ids.wings, FreeCosmetics.equipped("back"));
		assertNull(FreeCosmetics.equipped("head"));
		assertTrue(FreeCosmetics.equip("back", null));
		assertNull(FreeCosmetics.equipped("back"));
	}

	@Test
	void starterInstallDoesNotFollowPackDirectorySymlinks(@TempDir Path root) throws Exception {
		Path packs = root.resolve("packs");
		Path outside = root.resolve("outside");
		Files.createDirectories(packs);
		Files.createDirectories(outside);
		try {
			Files.createSymbolicLink(packs.resolve("starter_aurora_wings"), outside);
		} catch (UnsupportedOperationException | java.io.IOException | SecurityException e) {
			Assumptions.assumeTrue(false, "symbolic links are not available in this test environment");
		}

		FreeCosmetics.load(packs, null);
		assertFalse(Files.exists(outside.resolve("item.json")));
		assertFalse(Files.exists(outside.resolve("geometry.json")));
		assertFalse(Files.exists(outside.resolve("texture.png")));
	}

	@Test
	void itemIdsOutsideTheLoadedCollectionCannotBeEquipped(@TempDir Path root) {
		FreeCosmetics.load(root.resolve("packs"), null);
		assertFalse(FreeCosmetics.equip("back", "not-a-free-item"));
		assertFalse(FreeCosmetics.equip("unknown-slot", null));
	}

	private record ItemIds(String wings) {
	}
}
