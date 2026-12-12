package com.tggclient.client.control.platform;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertSame;

import org.junit.jupiter.api.Test;

class MappingListTest {
	/** Stands in for a KeyMapping: compared by identity, like the real thing. */
	private record Key(String name) {
		@Override
		public boolean equals(Object other) {
			return this == other;
		}

		@Override
		public int hashCode() {
			return System.identityHashCode(this);
		}
	}

	private final Key forward = new Key("forward");
	private final Key jump = new Key("jump");
	private final Key open = new Key("tggclient.open");
	private final Key editor = new Key("tggclient.editor");
	private final Key[] tggclient = {open, editor};

	@Test
	void appendsTheMissingOnesAtTheEndInOrder() {
		Key[] vanilla = {forward, jump};
		Key[] merged = MappingList.appendMissing(vanilla, tggclient);
		assertArrayEquals(new Key[] {forward, jump, open, editor}, merged);
		assertArrayEquals(new Key[] {forward, jump}, vanilla, "the original array is left alone");
		assertEquals(Key[].class, merged.getClass(), "keeps the array type Minecraft expects");
	}

	@Test
	void runningAgainChangesNothing() {
		Key[] once = MappingList.appendMissing(new Key[] {forward}, tggclient);
		assertSame(once, MappingList.appendMissing(once, tggclient), "already there: the same array comes back");
	}

	@Test
	void keepsOtherModsEntriesWhicheverRunsFirst() {
		Key other = new Key("othermod.zoom");
		// Fabric ran first: its entry is already on the end.
		assertArrayEquals(new Key[] {forward, other, open, editor}, MappingList.appendMissing(new Key[] {forward, other}, tggclient));
		// TGGClient ran first, then Fabric appended its own after ours: nothing to add, nothing lost.
		Key[] afterFabric = {forward, open, editor, other};
		assertSame(afterFabric, MappingList.appendMissing(afterFabric, tggclient));
	}

	@Test
	void addsOnlyWhatIsMissing() {
		Key[] partial = {forward, editor};
		assertArrayEquals(new Key[] {forward, editor, open}, MappingList.appendMissing(partial, tggclient));
	}

	@Test
	void comparesByIdentityNotByName() {
		Key lookalike = new Key("tggclient.open");
		assertArrayEquals(new Key[] {lookalike, open, editor}, MappingList.appendMissing(new Key[] {lookalike}, tggclient));
	}

	@Test
	void handlesEmptyLists() {
		assertArrayEquals(tggclient, MappingList.appendMissing(new Key[0], tggclient));
		Key[] vanilla = {forward};
		assertSame(vanilla, MappingList.appendMissing(vanilla, new Key[0]));
	}
}
