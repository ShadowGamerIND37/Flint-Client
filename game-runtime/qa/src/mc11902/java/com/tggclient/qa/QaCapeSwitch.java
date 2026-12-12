package com.tggclient.qa;

import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.resources.ResourceLocation;

/**
 * Cape switching frame by frame, for the dev tour: {@code call com.tggclient.qa.QaCapeSwitch.begin}, then the switches (the
 * mock Store's {@code --switch}), then {@code call com.tggclient.qa.QaCapeSwitch.end NAME}. Every rendered frame (from the head
 * of {@code runTick}) it reads the cape your skin carries as the cape layer gets it (Minecraft 1.19.2: the player's cape
 * texture, TGGClient's Store cape through {@code PlayerInfoMixin}, else Minecraft's, else none), and {@code end} writes
 * {@code cape-switch-NAME.csv} (one row per change: when, which texture) and answers how many times the cape changed and how
 * many frames showed no TGGClient cape between two TGGClient capes (a flash of Minecraft's cape, or of none). Dev only.
 */
public final class QaCapeSwitch {
	private static volatile boolean recording;
	private static final List<String> CHANGES = new ArrayList<>();
	private static String last = "";
	private static long start;
	private static long frames;
	/** Frames without a TGGClient cape since the last TGGClient one (counted as a gap once a TGGClient cape follows). */
	private static long pendingGap;
	private static long gapFrames;
	private static int gaps;
	private static boolean seenTGGClient;

	private QaCapeSwitch() {
	}

	public static String begin() {
		CHANGES.clear();
		last = "";
		frames = 0;
		pendingGap = 0;
		gapFrames = 0;
		gaps = 0;
		seenTGGClient = false;
		start = System.nanoTime();
		recording = true;
		return "recording";
	}

	/** From the head of every frame (QaFrames.frame). */
	public static void frame() {
		if (!recording) {
			return;
		}
		LocalPlayer player = Minecraft.getInstance().player;
		if (player == null) {
			return;
		}
		frames++;
		ResourceLocation cape = player.getCloakTextureLocation();
		String id = cape == null ? "none" : cape.toString();
		boolean tggclient = id.contains("store-capes/");
		if (tggclient) {
			if (seenTGGClient && pendingGap > 0) {
				gaps++;
				gapFrames += pendingGap;
			}
			pendingGap = 0;
			seenTGGClient = true;
		} else if (seenTGGClient) {
			pendingGap++;
		}
		if (!id.equals(last)) {
			CHANGES.add(String.format(java.util.Locale.ROOT, "%.3f,%s", (System.nanoTime() - start) / 1e9, id));
			last = id;
		}
	}

	public static String end(String name) throws Exception {
		recording = false;
		Path out = Path.of(System.getProperty("tggclientqa.out", "."), "cape-switch-" + name + ".csv");
		Files.writeString(out, "seconds,cape\n" + String.join("\n", CHANGES) + "\n", StandardCharsets.UTF_8);
		long tggclientChanges = CHANGES.stream().filter(c -> c.contains("store-capes/")).count();
		return "frames=" + frames + " changes=" + CHANGES.size() + " tggclientCapes=" + tggclientChanges + " gapsBetweenTGGCapes=" + gaps
			+ " gapFrames=" + gapFrames + " csv=" + out;
	}
}
