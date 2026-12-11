package com.flintclient.client.control.feature;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import java.util.ArrayList;
import java.util.List;

/** A bounded, portable JSON clipboard format for deliberately moving waypoints between worlds or clients. */
public final class WaypointTransfer {
	private static final Gson GSON = new GsonBuilder().setPrettyPrinting().disableHtmlEscaping().create();
	private static final int FORMAT = 1;
	private static final int MAX_WAYPOINTS = 500;
	private static final int MAX_TEXT_CHARS = 1_000_000;

	private WaypointTransfer() {
	}

	/** Encodes waypoint entries only; world identity and active map state are intentionally not exported. */
	public static String encode(List<Waypoint> waypoints) {
		if (waypoints.size() > MAX_WAYPOINTS) {
			throw new IllegalArgumentException("Too many waypoints to export");
		}
		JsonObject root = new JsonObject();
		root.addProperty("format", FORMAT);
		JsonArray entries = new JsonArray();
		for (Waypoint waypoint : waypoints) {
			entries.add(WaypointStore.write(waypoint));
		}
		root.add("waypoints", entries);
		String encoded = GSON.toJson(root);
		if (encoded.length() > MAX_TEXT_CHARS) {
			throw new IllegalArgumentException("Waypoint export is too large for the clipboard");
		}
		return encoded;
	}

	/** Decodes the versioned clipboard format, skipping malformed entries but rejecting invalid/oversized envelopes. */
	public static List<Waypoint> decode(String encoded) {
		if (encoded == null || encoded.isBlank() || encoded.length() > MAX_TEXT_CHARS) {
			throw new IllegalArgumentException("Clipboard doesn't contain a waypoint export");
		}
		try {
			JsonElement parsed = com.google.gson.JsonParser.parseString(encoded);
			if (!(parsed instanceof JsonObject root) || !root.has("format") || root.get("format").getAsInt() != FORMAT
				|| !(root.get("waypoints") instanceof JsonArray entries) || entries.size() > MAX_WAYPOINTS) {
				throw new IllegalArgumentException("Clipboard isn't a supported waypoint export");
			}
			List<Waypoint> out = new ArrayList<>(entries.size());
			for (JsonElement entry : entries) {
				Waypoint waypoint = WaypointStore.read(entry);
				if (waypoint != null) {
					out.add(waypoint);
				}
			}
			if (out.isEmpty()) {
				throw new IllegalArgumentException("The waypoint export has no usable entries");
			}
			return List.copyOf(out);
		} catch (IllegalArgumentException e) {
			throw e;
		} catch (RuntimeException e) {
			throw new IllegalArgumentException("Clipboard isn't valid waypoint JSON", e);
		}
	}
}
