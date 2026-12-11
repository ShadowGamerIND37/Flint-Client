package com.tggclient.client.control.feature;

import com.tggclient.client.cosmetics.CosmeticKind;
import com.tggclient.client.cosmetics.DevCosmetics;
import com.tggclient.client.cosmetics.ModelItem;
import com.tggclient.client.module.social.SocialLink.Item;
import com.tggclient.client.control.store.JsonStore;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import org.jspecify.annotations.Nullable;

/** TGGClient-owned local cosmetics: free, offline, and never sent to a Store or another player. */
public final class FreeCosmetics {
	private static final int SCHEMA = 1;
	private static final String FIELD = "equipped";
	private static List<DevCosmetics.DevItem> loaded = List.of();
	private static Path root;
	private static @Nullable JsonStore file;
	private static final Map<String, String> worn = new LinkedHashMap<>();

	private FreeCosmetics() {
	}

	/** Loads local packs from {@code root}; equip choices live in TGGClient's local configuration file. */
	public static synchronized void load(Path root, @Nullable Path config) {
		Path normalized = root.toAbsolutePath().normalize();
		if (normalized.equals(FreeCosmetics.root) && (config == null || file != null)) {
			return;
		}
		FreeCosmetics.root = normalized;
		installStarterPack(normalized);
		loaded = DevCosmetics.read(normalized);
		worn.clear();
		file = config == null ? null : new JsonStore(config, SCHEMA);
		if (file != null) {
			JsonElement element = file.root().get(FIELD);
			if (element != null && element.isJsonObject()) {
				for (String slot : CosmeticKinds.SLOTS) {
					JsonElement value = element.getAsJsonObject().get(slot);
					if (value != null && value.isJsonPrimitive()) {
						String id = value.getAsString();
						if (find(id) != null) {
							worn.put(slot, id);
						}
					}
				}
			}
		}
	}

	private static final List<String> STARTER_PACKS = List.of("starter_aurora_wings", "starter_sky_crown", "starter_mint_aura",
		"starter_cloud_pet", "starter_prism_shield", "starter_solar_gloves", "starter_traveller_bodywear");

	/** Installs only missing files, preserving player edits and third-party packs. */
	private static void installStarterPack(Path root) {
		try {
			java.nio.file.Files.createDirectories(root);
			Path realRoot = root.toRealPath();
			for (String pack : STARTER_PACKS) {
				Path dir = realRoot.resolve(pack);
				if (java.nio.file.Files.isSymbolicLink(dir)) {
					com.tggclient.client.TGGLog.LOGGER.warn("Not installing TGGClient free cosmetic {} through a symbolic link", pack);
					continue;
				}
				try {
					java.nio.file.Files.createDirectories(dir);
					if (java.nio.file.Files.isSymbolicLink(dir) || !dir.toRealPath().startsWith(realRoot)) {
						com.tggclient.client.TGGLog.LOGGER.warn("Not installing TGGClient free cosmetic {} outside its collection folder", pack);
						continue;
					}
				} catch (java.io.IOException e) {
					com.tggclient.client.TGGLog.LOGGER.warn("Couldn't prepare TGGClient free cosmetic {}: {}", pack, e.toString());
					continue;
				}
				for (String name : List.of("item.json", "geometry.json", "texture.png")) {
					Path target = dir.resolve(name);
					// Do not follow or overwrite user-provided files, including dangling links.
					if (java.nio.file.Files.exists(target, java.nio.file.LinkOption.NOFOLLOW_LINKS)) {
						continue;
					}
					String resource = "assets/flintclient/free-cosmetics/" + pack + "/" + name;
					try (var in = FreeCosmetics.class.getClassLoader().getResourceAsStream(resource)) {
						if (in == null) {
							continue;
						}
						java.nio.file.Files.copy(in, target);
					} catch (java.io.IOException | RuntimeException e) {
						com.tggclient.client.TGGLog.LOGGER.warn("Couldn't install TGGClient free cosmetic {}: {}", pack, e.toString());
					}
				}
			}
		} catch (java.io.IOException | RuntimeException e) {
			com.tggclient.client.TGGLog.LOGGER.warn("Couldn't prepare TGGClient free cosmetics folder: {}", e.toString());
		}
	}

	/** Whether local pack discovery has been initialized. */
	public static synchronized boolean ready() {
		return root != null;
	}

	/** User-editable free local cosmetics; each folder is one model pack. */
	public static synchronized List<Item> items() {
		List<Item> result = new ArrayList<>(loaded.size());
		for (DevCosmetics.DevItem d : loaded) {
			ModelItem model = d.item();
			if (model.kind() == CosmeticKind.EMOTE) {
				continue;
			}
			String name = d.folder().replace('_', ' ').replace('-', ' ').strip();
			if (!name.isEmpty()) {
				name = Character.toUpperCase(name.charAt(0)) + name.substring(1);
			}
			String kind = model.kind().id;
			result.add(new Item(model.id(), name, kind, false, null, false, -1, null, true, -1, 0, null));
		}
		return List.copyOf(result);
	}

	/** The local model for a free pack item, or null for an account/Store item. */
	public static synchronized @Nullable ModelItem model(String id) {
		DevCosmetics.DevItem d = find(id);
		return d == null ? null : d.item();
	}

	/** Whether {@code id} is from this local collection. */
	public static synchronized boolean contains(String id) {
		return find(id) != null;
	}

	/** What is locally equipped in a slot; null means let the account's equipment show. */
	public static synchronized @Nullable String equipped(String slot) {
		return worn.get(slot);
	}

	/** Locally equips {@code id} in its model slot, or clears the local override. */
	public static synchronized boolean equip(String slot, @Nullable String id) {
		if (!CosmeticKinds.SLOTS.contains(slot)) {
			return false;
		}
		if (id != null) {
			DevCosmetics.DevItem d = find(id);
			if (d == null || d.item().kind() == CosmeticKind.EMOTE || !d.item().kind().slot.equals(slot)) {
				return false;
			}
		}
		if (id == null) {
			worn.remove(slot);
		} else {
			worn.put(slot, id);
		}
		if (file != null) {
			JsonObject choices = new JsonObject();
			for (String s : CosmeticKinds.SLOTS) {
				String current = worn.get(s);
				if (current != null) {
					choices.addProperty(s, current);
				}
			}
			file.root().add(FIELD, choices);
			file.markDirty();
			file.save();
		}
		return true;
	}

	/** TGGClient's free local model overrides, in slot order. */
	public static synchronized List<ModelItem> worn() {
		List<ModelItem> result = new ArrayList<>();
		for (String slot : CosmeticKinds.SLOTS) {
			String id = worn.get(slot);
			DevCosmetics.DevItem d = id == null ? null : find(id);
			if (d != null) {
				result.add(d.item());
			}
		}
		return List.copyOf(result);
	}

	/** The folder the models are allowed to read from (never arbitrary local paths). */
	public static synchronized @Nullable Path root() {
		return root;
	}

	private static DevCosmetics.@Nullable DevItem find(String id) {
		for (DevCosmetics.DevItem d : loaded) {
			if (d.item().id().equals(id)) {
				return d;
			}
		}
		return null;
	}
}
