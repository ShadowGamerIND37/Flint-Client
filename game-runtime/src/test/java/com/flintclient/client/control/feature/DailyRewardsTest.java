package com.flintclient.client.control.feature;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.nio.file.Path;
import java.time.Clock;
import java.time.Instant;
import java.time.ZoneId;
import java.time.ZoneOffset;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

class DailyRewardsTest {
	@TempDir Path directory;

	@Test
	void claimsAreFreePersistLocallyAndRepeatOnTheFollowingDay() {
		MutableClock clock = new MutableClock(Instant.parse("2026-12-07T08:00:00Z"));
		Path file = directory.resolve("daily-rewards.json");
		DailyRewards rewards = new DailyRewards(file, clock);
		assertEquals(DailyRewards.State.READY, rewards.state());
		assertTrue(rewards.claimable(clock.millis()));
		rewards.claim(clock.millis());
		assertEquals(50, rewards.rewards().balance());
		assertEquals(1, rewards.rewards().streak());
		assertFalse(rewards.claimable(clock.millis()));

		DailyRewards restored = new DailyRewards(file, clock);
		assertEquals(50, restored.rewards().balance());
		assertFalse(restored.claimable(clock.millis()), "a restart cannot claim twice on the same day");

		clock.advanceSeconds(86_400);
		restored.update(clock.millis());
		assertTrue(restored.claimable(clock.millis()));
		restored.claim(clock.millis());
		assertEquals(125, restored.rewards().balance());
		assertEquals(2, restored.rewards().streak());
		assertEquals(2, restored.claimedDay());
		assertEquals(75, restored.claimedReward());
	}

	@Test
	void aMissedDayStartsTheTrackAgainAndTrackRepeatsAfterSevenDays() {
		MutableClock clock = new MutableClock(Instant.parse("2026-12-07T08:00:00Z"));
		DailyRewards rewards = new DailyRewards(directory.resolve("daily.json"), clock);
		rewards.claim(clock.millis());
		clock.advanceSeconds(3 * 86_400);
		assertTrue(rewards.claimable(clock.millis()));
		rewards.claim(clock.millis());
		assertEquals(1, rewards.rewards().streak());
		for (int i = 0; i < 6; i++) {
			clock.advanceSeconds(86_400);
			rewards.claim(clock.millis());
		}
		assertEquals(7, rewards.claimedDay());
		assertEquals(500, rewards.claimedReward(), "the seventh day is free and the track repeats on the next claim");
		assertEquals(7, rewards.rewards().best());
	}

	private static final class MutableClock extends Clock {
		private Instant instant;
		MutableClock(Instant instant) { this.instant = instant; }
		void advanceSeconds(long seconds) { instant = instant.plusSeconds(seconds); }
		@Override public ZoneId getZone() { return ZoneOffset.UTC; }
		@Override public Clock withZone(ZoneId zone) { return this; }
		@Override public Instant instant() { return instant; }
	}
}
