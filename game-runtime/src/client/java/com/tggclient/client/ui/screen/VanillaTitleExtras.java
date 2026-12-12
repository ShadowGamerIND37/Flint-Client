package com.tggclient.client.ui.screen;

import com.tggclient.client.control.rshift.DailyRewardsScreen;
import com.tggclient.client.module.news.WhatsNew;
import com.tggclient.client.platform.Frame;
import com.tggclient.client.ui.MenuScale;
import com.tggclient.client.ui.widget.MenuScaled;
import com.tggclient.client.ui.widget.MenuToggle;
import com.tggclient.client.ui.widget.NewsCard;
import com.tggclient.client.ui.widget.RewardsCard;
import java.util.ArrayList;
import java.util.List;
import java.util.function.BooleanSupplier;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;

/**
 * What TGGClient adds to Minecraft's own title screen when the player picked it over TGGClient's menu: the menu switch in the top-left
 * corner (to come back), and the "What's new" and "Daily rewards" cards at the bottom right, above Minecraft's copyright line.
 * Each is drawn in menu units, exactly as on TGGClient's menu and in the same place ({@link MenuLayout}), so they stay put while
 * the menus blend into each other ({@link MenuBlend}).
 */
public final class VanillaTitleExtras {
	/** Room kept between Minecraft's button column and the cards, in menu units. */
	private static final int CLEAR = 8;
	/** Half the width of Minecraft's title screen buttons, in GUI units. */
	private static final int COLUMN_HALF = 100;

	private VanillaTitleExtras() {
	}

	/** The parts for {@code screen} (Minecraft's title screen, laid out at {@code guiWidth} GUI units wide), placed. */
	public static List<MenuScaled> build(Screen screen, int guiWidth) {
		Minecraft minecraft = Minecraft.getInstance();
		BooleanSupplier drawn = () -> !MenuBlend.coveringVanilla() && !MenuBlend.drawingGhost();
		List<MenuScaled> parts = new ArrayList<>();
		float px = MenuScale.pixels();
		int width = Math.max(1, (int) (minecraft.getWindow().getWidth() / px));
		int height = Math.max(1, (int) (minecraft.getWindow().getHeight() / px));

		MenuToggle toggle = new MenuToggle(Component.translatable("tgglauncher.menu.choice.open", Component.translatable("tgglauncher.menu.choice.vanilla")),
			Component.translatable("tgglauncher.menu.choice.tggclient"), Component.translatable("tgglauncher.menu.choice.vanilla"), true, vanilla -> {
				if (!vanilla) {
					MenuBlend.toTGGClient(screen);
				}
			});
		toggle.tooltip(Component.translatable("tgglauncher.menu.choice.tooltip"));
		MenuScaled switcher = new MenuScaled(toggle, drawn);
		MenuGeometry.Box spot = MenuLayout.switchSpot(toggle, width, height);
		switcher.place(spot.x(), spot.y(), spot.w(), spot.h());
		toggle.drawScale(spot.scale());
		parts.add(switcher);

		WhatsNew.Note note = WhatsNew.current();
		MenuScaled news = note == null ? null
			: new MenuScaled(new NewsCard(note, () -> minecraft.gui.setScreen(new WhatsNewScreen(screen, note))), drawn);
		MenuScaled rewards = new MenuScaled(new RewardsCard(() -> minecraft.gui.setScreen(new DailyRewardsScreen(screen))), drawn);
		// Clear of Minecraft's buttons: their column's right edge, in menu units.
		int columnRight = (int) Math.ceil((guiWidth / 2 + COLUMN_HALF) * Frame.windowGuiScale() / px) + CLEAR;
		int topBarBottom = spot.bottom();
		MenuLayout.placeCards(news == null ? null : spot(news), spot(rewards), width, height, columnRight, topBarBottom);
		if (news != null) {
			parts.add(news);
		}
		parts.add(rewards);
		return parts;
	}

	/**
	 * At the end of the screen's drawing: the tooltip one of the parts asked for (the switch's), drawn in menu units as TGGClient's
	 * menu draws it. Without this it would wait for the next TGGClient screen and flash there.
	 */
	public static void paintTooltip(net.minecraft.client.gui.GuiGraphicsExtractor graphics) {
		float px = MenuScale.pixels();
		Minecraft minecraft = Minecraft.getInstance();
		com.tggclient.client.ui.TGGFrame.begin(graphics);
		com.tggclient.client.render.Canvas frame = com.tggclient.client.render.Canvas.beginAtGuiScale(Frame.of(graphics), px);
		try {
			com.tggclient.client.ui.TGGTooltip.draw(graphics, (int) (minecraft.getWindow().getWidth() / px), (int) (minecraft.getWindow().getHeight() / px));
		} finally {
			frame.end();
			com.tggclient.client.ui.TGGFrame.end();
		}
	}

	private static MenuLayout.Spot spot(MenuScaled part) {
		return box -> {
			part.place(box.x(), box.y(), box.w(), box.h());
			part.inner().drawScale(box.scale());
			part.visible = box.shown();
			part.active = box.shown();
		};
	}
}
