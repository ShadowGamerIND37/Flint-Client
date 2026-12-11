package com.tggclient.client;

/**
 * Minecraft 1.8.9's answer to the shared code's "is this a Minecraft TGGClient wasn't built for?" ({@code ui.UiFit}): no, this jar
 * only ever runs on 1.8.9 (its fabric.mod.json says so), so TGGClient's screens are always the ones built for it.
 */
public final class TGGPreLaunch {
	private TGGPreLaunch() {
	}

	public static boolean untested() {
		return false;
	}
}
