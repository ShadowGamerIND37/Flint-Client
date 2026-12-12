package com.tggclient.client;

import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;

/**
 * TGGClient's log and mod id for the shared code Minecraft 1.8.9 adapts (TGGClient's main menu). 1.8.9's entry point is
 * {@code com.tggclient.legacy.TGGLegacy}; the 26.x one is the shared TGGClient, which 1.8.9 doesn't compile.
 */
public final class TGGClient {
	public static final String MOD_ID = "tgglauncher";
	public static final Logger LOGGER = LogManager.getLogger("TGGClient");

	private TGGClient() {
	}
}
