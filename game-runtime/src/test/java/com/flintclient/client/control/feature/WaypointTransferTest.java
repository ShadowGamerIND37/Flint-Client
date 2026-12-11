package com.flintclient.client.control.feature;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.nio.file.Path;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

class WaypointTransferTest {
	@TempDir
	Path dir;

	@Test
	void portableExportRoundTripsSettingsAndStoreSkipsExactDuplicates() {
		Waypoint original = new Waypoint("Nether hub", 120, 64, -32, "minecraft:the_nether", 0x47B8FF, true)
			.withGroup("Travel").withShows(true, false, true, false).withInitials("NH");
		List<Waypoint> decoded = WaypointTransfer.decode(WaypointTransfer.encode(List.of(original)));
		assertEquals(List.of(original), decoded);

		WaypointStore store = new WaypointStore(dir);
		store.enter("sp:destination");
		WaypointStore.ImportResult first = store.importAll(decoded);
		WaypointStore.ImportResult again = store.importAll(decoded);
		assertEquals(new WaypointStore.ImportResult(1, 0), first);
		assertEquals(new WaypointStore.ImportResult(0, 1), again);
		assertEquals(original, store.all().get(0));
	}

	@Test
	void rejectsUnsupportedAndOversizedClipboardPayloads() {
		assertThrows(IllegalArgumentException.class, () -> WaypointTransfer.decode("not json"));
		assertThrows(IllegalArgumentException.class, () -> WaypointTransfer.decode("{\"format\":99,\"waypoints\":[]}"));
		assertThrows(IllegalArgumentException.class, () -> WaypointTransfer.decode(" ".repeat(1_000_001)));
		assertTrue(WaypointTransfer.decode(WaypointTransfer.encode(List.of(
			new Waypoint("Base", 0, 64, 0, "minecraft:overworld", 0xFF8139, true)))).get(0).beam());
	}
}
