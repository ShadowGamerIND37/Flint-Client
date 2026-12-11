package com.flintclient.client.control.feature.clips;

import static org.junit.jupiter.api.Assertions.assertEquals;

import com.flintclient.client.control.recap.Recaps;
import org.junit.jupiter.api.Test;

class RecapTimeTest {
	@Test
	void formatsLongRecordingsWithHours() {
		assertEquals("0:07", Recaps.time(7_000));
		assertEquals("12:05", Recaps.time(725_000));
		assertEquals("40:00:00", Recaps.time(40L * 60 * 60 * 1000));
		assertEquals("150:00:00", Recaps.time(150L * 60 * 60 * 1000));
	}
}
