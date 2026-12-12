package com.tggclient.qa;

import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import net.minecraft.client.Minecraft;

/**
 * The launcher's Store handoff as the TGGClient app writes it while an equip made in the launcher is on its way ({@code wearing}):
 * {@code call com.tggclient.qa.QaHandoff.wear SLOT ID} (ID "none": the slot taken off), then {@code call
 * com.tggclient.qa.QaHandoff.clear} (the Store answered: {@code wearing} gone, {@code equipRevision} moved). Written to the
 * game folder's {@code .tggclient-store.json} by a rename, as the app does; the Store is {@code -Dtggclient.store.baseUrl}. Dev only.
 */
public final class QaHandoff {
	private static long revision = 1000;

	private QaHandoff() {
	}

	public static String wear(String slot, String id) throws Exception {
		Minecraft mc = Minecraft.getInstance();
		String uuid = mc.getUser().getUuid().replace("-", ""); // 1.19: the user's id as text (1.19.2 added getProfileId)
		String cosmetic = id.equals("none") ? "null" : "\"" + id + "\"";
		return write(",\n  \"wearing\": {\"uuid\": \"" + uuid + "\", \"slot\": \"" + slot + "\", \"cosmeticId\": " + cosmetic + "}");
	}

	public static String clear() throws Exception {
		return write("");
	}

	private static String write(String wearing) throws Exception {
		Path dir = Minecraft.getInstance().gameDirectory.toPath();
		String base = System.getProperty("tggclient.store.baseUrl", "https://tgglauncher.netlify.app");
		revision++;
		String json = "{\n  \"schema\": 1,\n  \"contractVersion\": 1,\n  \"storeBaseUrl\": \"" + base + "\",\n  \"equipRevision\": " + revision + wearing
			+ "\n}\n";
		Path temp = dir.resolve(".tggclient-store.json.tmp");
		Files.writeString(temp, json, StandardCharsets.UTF_8);
		Files.move(temp, dir.resolve(".tggclient-store.json"), StandardCopyOption.REPLACE_EXISTING, StandardCopyOption.ATOMIC_MOVE);
		return "handoff revision " + revision + (wearing.isEmpty() ? " (no wearing)" : wearing.replace("\n", ""));
	}
}
