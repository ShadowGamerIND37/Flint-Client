package com.tggclient.legacy;

import com.tggclient.legacy.mods.ArmorStatus;
import com.tggclient.legacy.mods.AutoText;
import com.tggclient.legacy.mods.Backups;
import com.tggclient.legacy.mods.BetterSounds;
import com.tggclient.legacy.mods.MenuBlur;
import com.tggclient.legacy.mods.CullLogs;
import com.tggclient.legacy.mods.DeathInfo;
import com.tggclient.legacy.mods.Discord;
import com.tggclient.legacy.mods.DropPrevention;
import com.tggclient.legacy.mods.ItemDespawn;
import com.tggclient.legacy.mods.Reconnect;
import com.tggclient.legacy.mods.ScrollableTooltips;
import com.tggclient.legacy.mods.ExtraHud;
import com.tggclient.legacy.mods.PlayerModel;
import com.tggclient.legacy.mods.PackDisplay;
import com.tggclient.legacy.mods.ItemInfo;
import com.tggclient.legacy.mods.DamageIndicator;
import com.tggclient.legacy.mods.JumpReset;
import com.tggclient.legacy.mods.BlockIndicator;
import com.tggclient.legacy.mods.HorseStats;
import com.tggclient.legacy.mods.PotionCounter;
import com.tggclient.legacy.mods.Playtime;
import com.tggclient.legacy.mods.Tps;
import com.tggclient.legacy.mods.Stopwatch;
import com.tggclient.legacy.mods.Momentum;
import com.tggclient.legacy.mods.Mousestrokes;
import com.tggclient.legacy.mods.ServerAddress;
import com.tggclient.legacy.mods.HeightLimit;
import com.tggclient.legacy.mods.MemoryUsage;
import com.tggclient.legacy.mods.ViewAngles;
import com.tggclient.legacy.mods.BlockOverlay;
import com.tggclient.legacy.mods.Brightness;
import com.tggclient.legacy.mods.Clock;
import com.tggclient.legacy.mods.Combo;
import com.tggclient.legacy.mods.Coordinates;
import com.tggclient.legacy.mods.Cps;
import com.tggclient.legacy.mods.Crosshair;
import com.tggclient.legacy.mods.DayCounter;
import com.tggclient.legacy.mods.Direction;
import com.tggclient.legacy.mods.Fps;
import com.tggclient.legacy.mods.GuiScale;
import com.tggclient.legacy.mods.HitColor;
import com.tggclient.legacy.mods.ItemCounter;
import com.tggclient.legacy.mods.ItemCustomizer;
import com.tggclient.legacy.mods.Keystrokes;
import com.tggclient.legacy.mods.MotionBlur;
import com.tggclient.legacy.mods.MusicPlayer;
import com.tggclient.legacy.mods.Nametags;
import com.tggclient.legacy.mods.Ping;
import com.tggclient.legacy.mods.PotionEffects;
import com.tggclient.legacy.mods.Reach;
import com.tggclient.legacy.mods.Recap;
import com.tggclient.legacy.mods.Saturation;
import com.tggclient.legacy.mods.Scoreboard;
import com.tggclient.legacy.mods.StreamerMode;
import com.tggclient.legacy.mods.Subtitles;
import com.tggclient.legacy.mods.TntTimer;
import com.tggclient.legacy.mods.ToggleSprint;
import com.tggclient.legacy.mods.UhcOverlay;
import com.tggclient.legacy.mods.VisualPolish;
import com.tggclient.legacy.mods.Waypoints;
import com.tggclient.legacy.mods.FovChanger;
import com.tggclient.legacy.mods.Overlay;
import com.tggclient.legacy.mods.WeatherChanger;
import com.tggclient.legacy.mods.DamageTint;
import com.tggclient.legacy.mods.FogCustomizer;
import com.tggclient.legacy.mods.Camera;
import com.tggclient.legacy.mods.ParticleChanger;
import com.tggclient.legacy.mods.Snaplook;
import com.tggclient.legacy.mods.AutoPerspective;
import com.tggclient.legacy.mods.AutohideHud;
import com.tggclient.legacy.mods.ChunkBorders;
import com.tggclient.legacy.mods.Hitbox;
import com.tggclient.legacy.mods.Titles;
import com.tggclient.legacy.mods.BossBar;
import com.tggclient.legacy.mods.Items2d;
import com.tggclient.legacy.mods.Zoom;
import com.tggclient.legacy.mods.Skins3d;
import com.tggclient.legacy.mods.WavyCapes;
import com.tggclient.legacy.mods.Glint;
import com.tggclient.legacy.mods.Chat;
import com.tggclient.legacy.mods.Tablist;
import com.tggclient.legacy.mods.ColorSaturation;
import com.tggclient.legacy.mods.TimeChanger;
import com.tggclient.legacy.mods.Hypixel;
import com.tggclient.legacy.module.Module;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.List;

/** Every TGGClient mod on 1.8.9, in the menu's order (by name). */
public final class Modules {
	public final ArmorStatus armorStatus = new ArmorStatus();
	public final BlockOverlay blockOverlay = new BlockOverlay();
	public final Brightness brightness = new Brightness();
	public final Clock clock = new Clock();
	public final Combo combo = new Combo();
	public final Coordinates coordinates = new Coordinates();
	public final Cps cps = new Cps();
	public final Crosshair crosshair = new Crosshair();
	public final DayCounter dayCounter = new DayCounter();
	public final Direction direction = new Direction();
	public final Fps fps = new Fps();
	public final GuiScale guiScale = new GuiScale();
	public final HitColor hitColor = new HitColor();
	public final ItemCounter itemCounter = new ItemCounter();
	public final ItemCustomizer itemCustomizer = new ItemCustomizer();
	public final Keystrokes keystrokes = new Keystrokes();
	public final MotionBlur motionBlur = new MotionBlur();
	public final MusicPlayer musicPlayer = new MusicPlayer();
	public final Nametags nametags = new Nametags();
	public final Ping ping = new Ping();
	public final PotionEffects potionEffects = new PotionEffects();
	public final Reach reach = new Reach();
	/** Recap (null in a release built without it, {@link com.tggclient.client.TGGFeatures#RECAP}: no card, no key). */
	public final @org.jspecify.annotations.Nullable Recap recap = com.tggclient.client.TGGFeatures.RECAP ? new Recap() : null;
	public final Saturation saturation = new Saturation();
	public final Scoreboard scoreboard = new Scoreboard();
	public final StreamerMode streamerMode = new StreamerMode();
	public final Subtitles subtitles = new Subtitles();
	public final TntTimer tntTimer = new TntTimer();
	public final ToggleSprint toggleSprint = new ToggleSprint();
	public final UhcOverlay uhcOverlay = new UhcOverlay();
	public final Waypoints waypoints = new Waypoints();
	public final VisualPolish visualPolish = new VisualPolish();
	public final FovChanger fovChanger = new FovChanger();
	public final Overlay overlay = new Overlay();
	public final WeatherChanger weatherChanger = new WeatherChanger();
	public final DamageTint damageTint = new DamageTint();
	public final FogCustomizer fogCustomizer = new FogCustomizer();
	public final Camera camera = new Camera();
	public final ParticleChanger particleChanger = new ParticleChanger();
	public final Snaplook snaplook = new Snaplook();
	public final AutoPerspective autoPerspective = new AutoPerspective();
	public final AutohideHud autohideHud = new AutohideHud();
	public final ChunkBorders chunkBorders = new ChunkBorders();
	public final Hitbox hitbox = new Hitbox();
	public final Titles titles = new Titles();
	public final BossBar bossBar = new BossBar();
	public final Items2d items2d = new Items2d();
	public final Zoom zoom = new Zoom();
	public final Skins3d skins3d = new Skins3d();
	public final WavyCapes wavyCapes = new WavyCapes();
	public final Glint glint = new Glint();
	public final Chat chat = new Chat();
	public final Tablist tablist = new Tablist();
	public final ColorSaturation colorSaturation = new ColorSaturation();
	public final TimeChanger timeChanger = new TimeChanger();
	public final Hypixel hypixel = new Hypixel();
	public final AutoText autoText = new AutoText();
	public final Backups backups = new Backups();
	public final CullLogs cullLogs = new CullLogs();
	public final DeathInfo deathInfo = new DeathInfo();
	public final ItemDespawn itemDespawn = new ItemDespawn();
	public final Reconnect reconnect = new Reconnect();
	public final BetterSounds betterSounds = new BetterSounds();
	public final MenuBlur menuBlur = new MenuBlur();
	public final DropPrevention dropPrevention = new DropPrevention();
	public final Discord discord = new Discord();
	public final ScrollableTooltips scrollableTooltips = new ScrollableTooltips();
	public final ViewAngles viewAngles = new ViewAngles();
	public final MemoryUsage memoryUsage = new MemoryUsage();
	public final HeightLimit heightLimit = new HeightLimit();
	public final ServerAddress serverAddress = new ServerAddress();
	public final Mousestrokes mousestrokes = new Mousestrokes();
	public final Momentum momentum = new Momentum();
	public final Stopwatch stopwatch = new Stopwatch();
	public final Tps tps = new Tps();
	public final Playtime playtime = new Playtime();
	public final PotionCounter potionCounter = new PotionCounter();
	public final HorseStats horseStats = new HorseStats();
	public final BlockIndicator blockIndicator = new BlockIndicator();
	public final JumpReset jumpReset = new JumpReset();
	public final DamageIndicator damageIndicator = new DamageIndicator();
	public final ItemInfo itemInfo = new ItemInfo();
	public final PackDisplay packDisplay = new PackDisplay();
	public final PlayerModel playerModel = new PlayerModel();
	/** The small HUD modules of 1.0.5, drawn by the shared HUD. */
	public final ExtraHud battery = new ExtraHud("battery", "battery");
	public final ExtraHud customText = new ExtraHud("custom_text", "custom_text");
	public final ExtraHud chunkCounter = new ExtraHud("chunk_counter", "chunk_counter");
	public final ExtraHud entityCounter = new ExtraHud("entity_counter", "entity_counter");
	public final ExtraHud weatherDisplay = new ExtraHud("weather_display", "weather_display");
	public final ExtraHud blockAbove = new ExtraHud("block_above", "block_above");
	public final ExtraHud hudShape = new ExtraHud("hud_shape", "hud_shape");
	public final ExtraHud analogClock = new ExtraHud("analog_clock", "analog_clock");
	public final ExtraHud enderChest = new ExtraHud("ender_chest", "ender_chest");
	public final ExtraHud playerHead = new ExtraHud("player_head", "player_head");
	public final ExtraHud lyrics = new ExtraHud("lyrics", "lyrics");
	public final com.tggclient.legacy.mods.InventoryHud inventoryHud = new com.tggclient.legacy.mods.InventoryHud();
	/** TGGClient's own settings (not a mod: no card). */
	public final General general = new General();

	private final List<Module> all;
	private final Module[] array;

	Modules() {
		List<Module> list = new ArrayList<Module>();
		Collections.addAll(list, armorStatus, blockOverlay, brightness, clock, combo, coordinates, cps, crosshair, dayCounter, direction, fps, guiScale,
			hitColor, itemCounter, itemCustomizer, keystrokes, motionBlur, musicPlayer, nametags, ping, potionEffects, reach, saturation, scoreboard, streamerMode,
			subtitles, tntTimer, toggleSprint, uhcOverlay, visualPolish, waypoints, zoom,
			autoText, backups, cullLogs, deathInfo, itemDespawn, reconnect, betterSounds, menuBlur, dropPrevention, discord, scrollableTooltips,
			viewAngles, memoryUsage, heightLimit, serverAddress, mousestrokes, momentum, stopwatch, tps, playtime, potionCounter, horseStats, blockIndicator, jumpReset, damageIndicator, itemInfo, packDisplay, playerModel,
			fovChanger, overlay, weatherChanger, damageTint, fogCustomizer, camera, particleChanger, snaplook, autoPerspective, autohideHud, chunkBorders, hitbox, titles, bossBar, items2d, skins3d, wavyCapes, glint, chat, tablist,
			colorSaturation, timeChanger, hypixel, battery, customText, chunkCounter, entityCounter, weatherDisplay, blockAbove, hudShape, analogClock, enderChest, playerHead, inventoryHud, lyrics);
		if (recap != null) {
			list.add(recap);
		}
		Collections.sort(list, new Comparator<Module>() {
			@Override
			public int compare(Module a, Module b) {
				return a.name.compareToIgnoreCase(b.name);
			}
		});
		all = Collections.unmodifiableList(list);
		array = list.toArray(new Module[0]);
	}

	public List<Module> all() {
		return all;
	}

	/** The same, as an array (no iterator per frame). */
	public Module[] array() {
		return array;
	}


	/** The mod backing shared module {@code id} (an older 1.8.9 id is taken too, for scripts and old favourites). */
	public Module byId(String id) {
		String shared = com.tggclient.legacy.shared.Migration189.SHARED_IDS.getOrDefault(id, id);
		for (Module m : array) {
			if (m.id.equals(shared)) {
				return m;
			}
		}
		return null;
	}
}
