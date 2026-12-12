package com.tggclient.client.control.platform;

import com.tggclient.client.TGGClient;
import com.mojang.blaze3d.platform.InputConstants;
import net.minecraft.client.KeyMapping;
import net.minecraft.resources.Identifier;

/**
 * TGGClient's key bindings, as ordinary Minecraft key mappings: they appear under "TGGClient" in Options →
 * Controls → Key Binds, can be rebound there, and are saved in options.txt like vanilla's, where a player's
 * saved choice always wins over these defaults.
 * <ul>
 * <li>Open TGGClient Control Center: Right Shift by default. Vanilla binds nothing to it (sneak is Left
 * Shift).</li>
 * <li>Open HUD editor: unbound by default; the Control Center also opens the editor.</li>
 * </ul>
 * Keyboard defaults use {@link InputConstants.Type#KEYBOARD}, whose values are SDL scancodes in 26.3, the
 * same as vanilla's own defaults. Created when {@code Options} first loads (see {@code OptionsMixin});
 * a category can be registered only once, hence the single static instance.
 */
public final class ControlKeys {
	public static final KeyMapping.Category CATEGORY = KeyMapping.Category.register(Identifier.fromNamespaceAndPath(TGGClient.MOD_ID, "main"));
	static final ControlKeys INSTANCE = new ControlKeys();

	private final KeyMapping controlCenter = new KeyMapping("key.tgglauncher.control_center", com.tggclient.client.compat.McCompat.KEYBOARD, InputConstants.KEY_RSHIFT, CATEGORY);
	private final KeyMapping hudEditor = new KeyMapping("key.tgglauncher.hud_editor", com.tggclient.client.compat.McCompat.KEYBOARD, InputConstants.UNKNOWN.getValue(), CATEGORY);
	private final KeyMapping[] all = {controlCenter, hudEditor};

	private ControlKeys() {
	}

	/** Creates the key bindings if that hasn't happened yet, and returns them. */
	public static ControlKeys get() {
		return INSTANCE;
	}

	/** {@code keyMappings} (Minecraft's list) with TGGClient's bindings added if they're missing; see {@link MappingList}. */
	public KeyMapping[] addTo(KeyMapping[] keyMappings) {
		return MappingList.appendMissing(keyMappings, all);
	}

	public KeyMapping controlCenter() {
		return controlCenter;
	}

	public KeyMapping hudEditor() {
		return hudEditor;
	}
}
