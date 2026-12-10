package com.flintclient.client.control.rshift;

import static com.flintclient.client.control.rshift.MenuStyle.d;

import com.flintclient.client.control.rshift.MenuStyle.Label;
import com.flintclient.client.control.rshift.MenuStyle.Type;
import com.flintclient.client.module.servers.QuickPlay;
import com.flintclient.client.module.servers.ServerShortcuts;
import com.flintclient.client.platform.MenuHost;
import com.flintclient.client.render.Canvas;
import com.flintclient.client.render.Palette;
import com.flintclient.client.ui.kit.Node;
import com.flintclient.client.ui.kit.Pressable;
import com.flintclient.client.ui.kit.ScrollView;
import java.util.List;

/**
 * Quick Play inside Right Shift: the servers pinned from the TGGClient launcher, joined through Minecraft's own connection
 * screen. Pins are deliberately shared with the main-menu shortcuts rather than maintained as a second list.
 */
final class QuickPlayPage extends Node {
	private static final float PAD = 36;
	private static final float HEADER = 64;
	private static final float ROW_H = 78;
	private static final float GAP = 10;

	private final Object parent;
	private final Label title = new Label(Type.PAGE_TITLE, "QUICK PLAY");
	private final Label empty = new Label(Type.EMPTY, "No pinned servers");
	private final Label note = new Label(Type.EMPTY_NOTE, "Pin a saved server from the Multiplayer screen or TGGClient launcher to show it here.");
	private final Label message = new Label(Type.ROW_NOTE, "");
	private final ScrollView scroll;
	private final Rows rows = new Rows();
	private List<QuickPlay.Entry> pins = List.of();
	private long noteAt;
	private boolean noteBad;

	QuickPlayPage(Object parent) {
		this.parent = parent;
		scroll = add(new ScrollView(rows));
		scroll.flatBar(MenuStyle.SCROLL_THUMB, d(12), d(80));
		refresh();
	}

	private void refresh() {
		pins = ServerShortcuts.pins();
		while (rows.childCount() > 0) {
			rows.remove(rows.child(0));
		}
		for (QuickPlay.Entry pin : pins) {
			rows.add(new ServerCard(pin));
		}
		invalidate();
	}

	private void join(QuickPlay.Entry pin) {
		String blocked = MenuHost.multiplayerBlocked();
		if (blocked != null) {
			say(blocked, true);
			return;
		}
		MenuHost.joinServer(parent, pin.name(), pin.address());
	}

	private void say(String text, boolean bad) {
		message.set(text);
		noteBad = bad;
		noteAt = System.currentTimeMillis();
		invalidate();
	}

	@Override
	protected void layout() {
		float px = x + d(PAD);
		float py = y + d(26);
		title.setBounds(px, py, w - 2 * d(PAD), d(30));
		scroll.flatBar(MenuStyle.SCROLL_THUMB, d(12), d(80));
		scroll.setBounds(px, py + d(HEADER), w - 2 * d(PAD) + d(12), h - d(HEADER) - d(32));
		scroll.setVisible(!pins.isEmpty());
	}

	@Override
	protected void paint(Canvas c) {
		float px = x + d(PAD);
		float py = y + d(26);
		MenuStyle.text(c, title, px, py + d(16), MenuStyle.TEXT);
		if (pins.isEmpty()) {
			float mid = y + h * 0.48F;
			MenuStyle.centered(c, empty, x + w / 2, mid - d(14), MenuStyle.EMPTY_TEXT, w - d(80));
			MenuStyle.centered(c, note, x + w / 2, mid + d(20), MenuStyle.EMPTY_NOTE, w - d(100));
		}
		if (!message.text().isEmpty() && System.currentTimeMillis() - noteAt < 5000) {
			MenuStyle.fitted(c, message, px, y + h - d(26), noteBad ? MenuStyle.DANGER : MenuStyle.NEUTRAL, w - d(2 * PAD));
		}
	}

	private final class Rows extends Node {
		@Override
		public float prefHeight(float width) {
			return pins.isEmpty() ? 0 : pins.size() * (d(ROW_H) + d(GAP)) - d(GAP) + d(20);
		}

		@Override
		protected void layout() {
			float at = y;
			for (int i = 0; i < childCount(); i++) {
				child(i).setBounds(x, at, w - d(12), d(ROW_H));
				at += d(ROW_H) + d(GAP);
			}
		}
	}

	private final class ServerCard extends Pressable {
		private final Label name;
		private final Label address;
		private final Label join = new Label(Type.BUTTON, "Join");

		ServerCard(QuickPlay.Entry pin) {
			super(() -> join(pin));
			name = new Label(Type.SENTENCE, pin.name());
			address = new Label(Type.ROW_NOTE, pin.address());
			name("Join " + pin.name() + " at " + pin.address());
		}

		@Override
		protected void paint(Canvas c) {
			float radius = MenuStyle.radius();
			int fill = Palette.lerp(MenuStyle.CARD, MenuStyle.CARD_HOVER, hover);
			int x0 = c.px(x);
			int y0 = c.px(y);
			int pw = c.px(x + w) - x0;
			int ph = c.px(y + h) - y0;
			c.roundRect(x0, y0, pw, ph, c.px(radius), fill);
			c.ring(x0, y0, pw, ph, c.px(radius), Math.max(1, c.px(d(1))),
				Palette.lerp(MenuStyle.CARD_EDGE, Palette.withAlpha(MenuStyle.ACCENT, 0.7F), hover));
			float left = x + d(22);
			MenuStyle.fitted(c, name, left, y + h * 0.38F, MenuStyle.TEXT, w - d(180));
			MenuStyle.fitted(c, address, left, y + h * 0.70F, MenuStyle.NEUTRAL, w - d(180));
			MenuStyle.box(c, x + w - d(112), y + h / 2 - d(19), d(88), d(38), d(12),
				Palette.withAlpha(MenuStyle.ACCENT, hover > 0.01F ? 0.95F : 0.76F));
			MenuStyle.centered(c, join, x + w - d(68), y + h / 2, 0xFFFFFFFF, d(80));
			MenuStyle.focusRing(c, x, y, w, h, radius, focus);
		}
	}
}
