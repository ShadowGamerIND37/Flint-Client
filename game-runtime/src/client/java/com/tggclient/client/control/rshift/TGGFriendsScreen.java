package com.tggclient.client.control.rshift;

import com.tggclient.client.module.social.FriendsClient;
import com.tggclient.client.platform.Faces;
import com.tggclient.client.ui.kit.Node;
import org.jspecify.annotations.Nullable;

/**
 * TGGClient Friends in the game, a window of its own (as Daily Rewards is): the friends of the TGGClient app's Friends page, their
 * requests and chats, for the account the game plays as. Opened from TGGClient's main menu (its Friends icon);
 * everything it shows and does goes through the TGGClient app that started the game ({@link FriendsClient}): polled every 4 s
 * while it is open, actions run by the app as its own Friends page runs them. Same window on every Minecraft line.
 */
public final class TGGFriendsScreen extends WindowScreen {
	private final FriendsPage page;

	private TGGFriendsScreen(@Nullable Object parent) {
		super("Friends", parent, 1320, 720);
		this.page = new FriendsPage(FriendsClient.get(TGGFriendsScreen::playing), this::openLink,
			com.tggclient.client.platform.MenuHost.minecraftFriends() ? () -> com.tggclient.client.platform.MenuHost.openMinecraftFriends(this) : null);
	}

	/** The Friends window over {@code parent} (an engine screen, or null for the game). */
	public static TGGFriendsScreen friends(@Nullable Object parent) {
		return new TGGFriendsScreen(parent);
	}

	/** The account the game plays as. */
	public static @Nullable String playing() {
		try {
			return Faces.ownId();
		} catch (RuntimeException | LinkageError e) {
			return null;
		}
	}

	@Override
	protected Node content() {
		return page;
	}

	@Override
	protected void step() {
		page.step();
	}

	@Override
	protected void initialFocus(boolean keyboard) {
	}
}
