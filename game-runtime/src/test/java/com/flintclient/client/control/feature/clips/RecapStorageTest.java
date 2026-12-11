package com.flintclient.client.control.feature.clips;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.flintclient.client.control.model.mods.ClipMods.Recap;
import java.util.List;
import org.junit.jupiter.api.Test;

/** The selectable full-session durations and the disk-cap eviction rules. */
class RecapStorageTest {
	@Test
	void exposesOnlyTheRequestedSessionDurationPresets() {
		assertEquals(40 * 60 * 60, Recap.lengthSecondsForOption(0));
		assertEquals(100 * 60 * 60, Recap.lengthSecondsForOption(1));
		assertEquals(150 * 60 * 60, Recap.lengthSecondsForOption(2));
		assertEquals(40 * 60 * 60, Recap.lengthSecondsForOption(-1));
		assertEquals(150 * 60 * 60, Recap.lengthSecondsForOption(3));
	}

	@Test
	void storageCapDropsOldestSegmentsFirst() {
		SegmentRing ring = ring(5);
		List<SegmentRing.Segment> removed = ring.pruneToBytes(20, ignored -> 10);
		assertEquals(3, removed.size());
		assertEquals("seg000002.ts", removed.get(2).file(), "the oldest three entries were evicted");
		assertEquals("seg000004.ts", ring.tail(1).get(0).file());
		assertEquals(2, ring.size());
	}

	@Test
	void storageCapNeverDeletesSegmentsPinnedByASave() {
		SegmentRing ring = ring(5);
		List<SegmentRing.Segment> pinned = ring.pickAndPin(0, 2);
		assertTrue(ring.pruneToBytes(1, ignored -> 10).isEmpty());
		assertEquals(5, ring.size());
		ring.unpin(pinned);
		assertEquals(4, ring.pruneToBytes(10, ignored -> 10).size());
	}

	private static SegmentRing ring(int count) {
		SegmentRing ring = new SegmentRing();
		for (int i = 0; i < count; i++) {
			ring.add(new SegmentRing.Segment(String.format("seg%06d.ts", i), i, i + 1));
		}
		return ring;
	}
}
