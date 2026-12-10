package com.flintclient.client.control.feature;

import com.flintclient.client.control.store.RewardsClient;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.time.Clock;
import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneId;
import java.util.ArrayList;
import java.util.List;
import org.jspecify.annotations.Nullable;

/**
 * Free, offline daily rewards. Claims are stored locally on this computer and never require a Store account, network
 * connection, payment, or online Minecraft profile. The seven-day reward track repeats; a missed calendar day resets
 * the current streak without removing previously earned progress.
 */
public final class DailyRewards {
	static final long REFRESH_MILLIS = 60_000L;
	static final long RETRY_MILLIS = 60_000L;
	public static final long COUNT_DELAY_MILLIS = 250;
	public static final long COUNT_MILLIS = 600;
	static final long REFUSED_MILLIS = 0;
	private static final int[] TRACK = { 50, 75, 100, 150, 200, 300, 500 };

	public enum State { UNAVAILABLE, LOADING, NO_ACCOUNT, OFFLINE, PAUSED, STORE_ACCOUNT, READY }

	private final Path file;
	private final Clock clock;
	private LocalDate lastClaim;
	private long balance;
	private int streak;
	private int best;
	private boolean claiming;
	private int claims;
	private int claimedDay;
	private int claimedReward;
	private long claimedAt;
	private long balanceBefore;
	private @Nullable String notice;

	public DailyRewards(Path file, Clock clock) {
		this.file = file;
		this.clock = clock;
		load();
	}

	private static volatile @Nullable DailyRewards shared;

	public static DailyRewards get() {
		DailyRewards rewards = shared;
		if (rewards == null) {
			synchronized (DailyRewards.class) {
				rewards = shared;
				if (rewards == null) {
					Path file = net.fabricmc.loader.api.FabricLoader.getInstance().getConfigDir()
						.resolve("tggclient").resolve("daily-rewards.json");
					rewards = new DailyRewards(file, Clock.systemDefaultZone());
					shared = rewards;
				}
			}
		}
		return rewards;
	}

	/** Refreshes the local daily status. The timestamp is supplied by the caller for deterministic tests. */
	public void update(long now) {
		claiming = false;
	}

	/** Claims today's free reward. A successful claim is saved before it is reported to the view. */
	public void claim(long now) {
		LocalDate today = date(now);
		if (!claimable(now)) return;
		int nextStreak = lastClaim != null && lastClaim.plusDays(1).equals(today) ? streak + 1 : 1;
		int day = Math.floorMod(nextStreak - 1, TRACK.length) + 1;
		int reward = TRACK[day - 1];
		long oldBalance = balance;
		int oldStreak = streak;
		int oldBest = best;
		LocalDate oldClaim = lastClaim;
		balanceBefore = balance;
		balance += reward;
		streak = nextStreak;
		best = Math.max(best, streak);
		lastClaim = today;
		claimedDay = day;
		claimedReward = reward;
		claimedAt = now;
		if (save()) {
			claims++;
		} else {
			balance = oldBalance;
			streak = oldStreak;
			best = oldBest;
			lastClaim = oldClaim;
			claimedDay = 0;
			claimedReward = 0;
			claimedAt = 0;
		}
	}

	public State state() { return State.READY; }
	public RewardsClient.@Nullable Rewards rewards() {
		LocalDate today = date(clock.millis());
		boolean canClaim = !today.equals(lastClaim);
		int nextStreak = lastClaim != null && lastClaim.plusDays(1).equals(today) ? streak + 1 : 1;
		int day = Math.floorMod(nextStreak - 1, TRACK.length) + 1;
		long nextAt = canClaim ? 0 : today.plusDays(1).atStartOfDay(clock.getZone()).toInstant().toEpochMilli();
		List<RewardsClient.Day> track = new ArrayList<>(TRACK.length);
		for (int i = 0; i < TRACK.length; i++) track.add(new RewardsClient.Day(i + 1, TRACK[i]));
		return new RewardsClient.Rewards(balance, streak, best, canClaim, day, TRACK[day - 1], nextAt,
			today.plusDays(1).atStartOfDay(clock.getZone()).toInstant().toEpochMilli(), clock.millis(), TRACK[TRACK.length - 1],
			List.copyOf(track), claimedDay, claimedReward);
	}
	public boolean claimable(long now) { return !date(now).equals(lastClaim); }
	public @Nullable String refusal(long now) { return notice; }
	public @Nullable String closedReason() { return null; }
	public long untilNext(long now) {
		if (claimable(now)) return 0;
		return Math.max(0, date(now).plusDays(1).atStartOfDay(clock.getZone()).toInstant().toEpochMilli() - now);
	}
	public boolean claiming() { return claiming; }
	public int claims() { return claims; }
	public int claimedDay() { return claimedDay; }
	public int claimedReward() { return claimedReward; }
	public long shownBalance(long now) {
		long since = now - claimedAt - COUNT_DELAY_MILLIS;
		if (claimedAt == 0 || since >= COUNT_MILLIS) return balance;
		float t = Math.clamp(since / (float) COUNT_MILLIS, 0, 1);
		float eased = 1 - (1 - t) * (1 - t) * (1 - t);
		return balanceBefore + Math.round((balance - balanceBefore) * eased);
	}
	public long balanceBefore() { return balanceBefore; }
	private LocalDate date(long millis) { return Instant.ofEpochMilli(millis).atZone(clock.getZone()).toLocalDate(); }

	private void load() {
		try {
			if (!Files.isRegularFile(file)) return;
			JsonObject json = JsonParser.parseString(Files.readString(file, StandardCharsets.UTF_8)).getAsJsonObject();
			if (json.has("lastClaim")) lastClaim = LocalDate.parse(json.get("lastClaim").getAsString());
			balance = Math.max(0, json.has("balance") ? json.get("balance").getAsLong() : 0);
			streak = Math.max(0, json.has("streak") ? json.get("streak").getAsInt() : 0);
			best = Math.max(streak, json.has("best") ? json.get("best").getAsInt() : 0);
		} catch (IOException | RuntimeException e) {
			notice = "Local daily rewards could not be read; a new local record will be created after your next claim.";
		}
	}
	private boolean save() {
		try {
			Files.createDirectories(file.toAbsolutePath().getParent());
			JsonObject json = new JsonObject();
			json.addProperty("schema", 1);
			json.addProperty("lastClaim", lastClaim.toString());
			json.addProperty("balance", balance);
			json.addProperty("streak", streak);
			json.addProperty("best", best);
			Path tmp = file.resolveSibling(file.getFileName() + ".tmp");
			Files.writeString(tmp, json.toString(), StandardCharsets.UTF_8);
			try { Files.move(tmp, file, StandardCopyOption.REPLACE_EXISTING, StandardCopyOption.ATOMIC_MOVE); }
			catch (IOException unsupported) { Files.move(tmp, file, StandardCopyOption.REPLACE_EXISTING); }
			notice = null;
			return true;
		} catch (IOException | RuntimeException e) {
			notice = "This free reward could not be saved on this device.";
			return false;
		}
	}
}
