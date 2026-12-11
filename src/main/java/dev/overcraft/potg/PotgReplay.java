package dev.overcraft.potg;

import dev.overcraft.Overcraft;
import dev.overcraft.hero.HeroManager;
import dev.overcraft.net.PotgPayload;
import dev.overcraft.vendor.arcade.replay.viewer.ReplayViewer;
import dev.overcraft.vendor.arcade.replay.viewer.ReplayViewers;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.boss.enderdragon.EnderDragon;
import net.minecraft.world.entity.player.Player;
import org.jspecify.annotations.Nullable;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.UUID;

/**
 * Play of the Game (techniques/potg/design.md): the server's half of a showing. At the dragon's death (tick 199) the best
 * of everyone's highlights since the last POTG is chosen; every player sees the card, the line and the music, then is
 * taken out of the world by the vendored replay engine (Arcade's server-side viewer, MIT: dev.overcraft.vendor.arcade),
 * brought to the play's dimension and shown it through the scorer's eyes, all starting in the same tick, and put back
 * exactly as they were. The world is held still meanwhile (owner, 2026-11-11: nobody skips): Minecraft's tick freeze,
 * its news kept from the viewers (ReplayTap), the viewers not ticked, the mod's own ticks skipped; in single player the
 * integrated server also pauses itself once its only player is out watching. All timing here is by wall clock (the
 * integrated server pauses, so server ticks stop). A highlight can also be watched alone by its owner
 * ({@link #watchHighlight}): only that player is taken out, and the world isn't held.
 */
public final class PotgReplay {
	private PotgReplay() {
	}

	/** The replay's window: 12 s from the hero's point of view (W: the POTG's replay part). */
	public static final int WINDOW_TICKS = 240;
	/**
	 * Before the play (techniques/potg/potg_reference.md, the owner's clip): the team lineup 2.95 s (8.00-10.95), a dip to
	 * black 0.18 s (12.85-13.03), the hero's highlight intro 4.93 s (13.03 to the cut to white at 17.967). The play starts
	 * under the white. A solo highlight has no lineup: it opens on the dip.
	 */
	public static final int LINEUP_MS = 2950;
	public static final int DIP_MS = 180;
	public static final int INTRO_MS = 4930;
	/** After the play (the clip): black 0.6 s, a 0.2 s fade into the end screen; the end screen 6 s and a 0.3 s fade out (ours). */
	public static final int OUTRO_MS = 600 + 200 + 6000 + 300;
	/** Ends regardless this long after the replay should have (ours: a slow seek, a lost client). */
	public static final long WATCHDOG_EXTRA_MS = 20_000;

	/** A showing: the highlight, whose it is, and the card's words. */
	public record Show(Highlights.Highlight highlight, UUID owner, String player, String hero, String category) {
	}

	/** The replay backend: plays a showing for these viewers, each reporting when its replay is over. */
	public interface Backend {
		/** Whether it can replay a play from dimension {@code where} for viewers standing in {@code here}. */
		boolean canReplay(String where, ServerLevel here);

		/** Starts the replay for every viewer in this tick; returns the viewers started. */
		List<ServerPlayer> play(MinecraftServer server, Show show, List<ServerPlayer> viewers);
	}

	/**
	 * The vendored engine (owner, 2026-11-11): each viewer gets their own server-side viewer of the play's segment, which
	 * takes them to its dimension, seeks to the window and locks the camera on the scorer. Step 2's ghost engine is gone:
	 * this plays in single player, on a LAN and on a server, from any dimension.
	 */
	public static final Backend REPLAY = new Backend() {
		@Override
		public boolean canReplay(String where, ServerLevel here) {
			return true;
		}

		@Override
		public List<ServerPlayer> play(MinecraftServer server, Show show, List<ServerPlayer> viewers) {
			Highlights.Highlight h = show.highlight();
			Path zip = PotgRecorder.dir(server, show.owner()).resolve(h.segment);
			List<ServerPlayer> started = new ArrayList<>();
			if (!Files.exists(zip)) {
				Overcraft.LOG.warn("[POTG] the play's segment {} is missing", zip);
				return started;
			}
			List<ReplayViewer> made = new ArrayList<>();
			for (ServerPlayer p : viewers) {
				if (ReplayViewers.has(p.getUUID())) {
					continue;
				}
				try {
					made.add(ReplayViewers.create(zip, p));
					started.add(p);
				} catch (Exception e) {
					Overcraft.LOG.warn("[POTG] couldn't open a viewer for {}: {}", p.getName().getString(), e.toString());
				}
			}
			// every viewer starts in this one tick (the spike: they stayed together)
			long from = h.startTick() * 50L;
			long to = h.endTick * 50L + 250;
			for (ReplayViewer v : made) {
				v.start();
				UUID id = v.getPlayer().getUUID();
				v.playWindow(from, to, h.entityId, () -> viewerDone(server, id));
			}
			return started;
		}
	};

	public static Backend backend = REPLAY;

	private static final Set<UUID> VIEWERS = new HashSet<>();
	private static final Set<UUID> WATCHING = new HashSet<>();
	private static boolean active;
	/** The world is held for this showing (the POTG), not for a solo highlight. */
	private static boolean holdsWorld;
	private static boolean wasFrozen;
	private static long startedAt;
	private static long watchdogAt;
	private static int generation;
	/** The dragon died and its POTG waits for the music's cue. */
	private static boolean dragonPending;
	private static boolean shown;
	/**
	 * The world stays held through the POTG's end screen, after the viewers are back: until every viewer's client says its
	 * end screen is over (HighlightsPayload DONE), or this wall-clock worst case (critique 6: a client whose return loads
	 * slowly starts its end screen later than the server's clock). 0: no hold.
	 */
	private static long holdUntil;
	private static final Set<UUID> OUTRO = new HashSet<>();
	/** The worst case past the end screen's own length: a slow return's loading screen (ours). */
	private static final long OUTRO_SLACK_MS = 8_000;
	private static final java.util.Timer TIMER = new java.util.Timer("overcraft-potg", true);

	public static boolean shownSinceArmed() {
		return shown;
	}

	public static boolean active() {
		return active;
	}

	public static boolean viewing(ServerPlayer player) {
		return active && VIEWERS.contains(player.getUUID());
	}

	/** Runs on the server thread after {@code ms} of wall clock, if this showing is still the one. */
	private static void later(MinecraftServer server, long ms, Runnable run) {
		int gen = generation;
		TIMER.schedule(new java.util.TimerTask() {
			@Override
			public void run() {
				server.execute(() -> {
					if (gen == generation && active) {
						run.run();
					}
				});
			}
		}, ms);
	}

	/**
	 * The card starts this long after the killing blow (ours, from the music: VICTORY's music is the end track from 4.93 s, the
	 * POTG's intro starts on its 15.28 s cue (tools/soundmaps/kiriko.txt), and the intro is the card's LINEUP_MS + DIP_MS in):
	 * 15.28 - 4.93 - 3.13 = 7.22 s. The owner on 0.3.66 (#161): the visuals waited for the dragon to fly back to the fountain
	 * and die there (tick 199 of its death), while the music started at the blow, so a far kill put them seconds apart.
	 */
	public static final int CARD_AFTER_KILL_MS = 15280 - 4930 - LINEUP_MS - DIP_MS;

	/**
	 * The dragon has taken its killing blow (AFTER_DEATH: Minecraft's die(), where VICTORY and its music start; the dragon
	 * then flies to the fountain to die): scoring stops. Whoever dealt the blow, the POTG is left to the plays: a player out of
	 * hero mode doesn't take it away from everyone (owner, 2026-11-17, #161: "No"; their own Minecraft-mode kills still don't
	 * score). The POTG itself starts on the music's cue, CARD_AFTER_KILL_MS after the blow.
	 */
	public static void dragonDied(EnderDragon dragon, DamageSource source) {
		Entity killer = source.getEntity();
		dragonPending = true;
		int token = ++dragonToken;
		if (!(dragon.level() instanceof ServerLevel level)) {
			return;
		}
		MinecraftServer server = level.getServer();
		PlayScore.close(server);
		PotgState.setDragonKilled(server);
		Overcraft.LOG.info("[POTG] the dragon died, killer {} ({}); scoring closed; the POTG in {} ms", killer == null ? "(none)"
			: killer.getName().getString() + (killer instanceof Player p && !(HeroManager.hero(p) != null && HeroManager.heroMode(p)) ? ", out of hero mode" : ""),
			"the plays decide", CARD_AFTER_KILL_MS);
		TIMER.schedule(new java.util.TimerTask() {
			@Override
			public void run() {
				server.execute(() -> {
					if (token == dragonToken) {
						dragonCue(server, dragon);
					}
				});
			}
		}, CARD_AFTER_KILL_MS);
	}

	/** When the POTG being shown began, set as the world's last POTG once its replay starts; 0 when none waits. */
	private static long potgShownFrom;

	/** Each dragon's kill; a cue for an earlier one (a second dragon killed within the 7 s) does nothing. */
	private static int dragonToken;

	/**
	 * The music's cue after the dragon's killing blow (CARD_AFTER_KILL_MS): the POTG is chosen and starts, and the world freezes
	 * there (the dragon mid-death: the exit portal opens after the POTG, as the note's timeline has it).
	 */
	static void dragonCue(MinecraftServer server, EnderDragon dragon) {
		if (!dragonPending) {
			return;
		}
		dragonPending = false;
		shown = true;
		PlayScore.Choice choice = PlayScore.choose(server, PotgState.lastPotg(server));
		Overcraft.LOG.info("[POTG] at the music's cue: {}; highlights:{}; {}", choice == null ? "no play" : choice.player() + " "
			+ choice.category() + " " + Math.round(choice.score()), choice == null ? "" : choice.table(), PlayScore.costReport());
		// the next plays start from nothing (the run goes on after the dragon: "the whole time"); the highlights stay
		PlayScore.open();
		MobStats.decided(server, dragon);
		if (choice != null) {
			if (active && !holdsWorld) {
				// a highlight someone watches alone gives way to the dragon's POTG (critique 2: the POTG was refused and the
				// run's plays were lost); the watcher is put back first, and sees the POTG with everyone
				end(server, "the dragon's POTG");
			}
			Overcraft.LOG.info("[POTG] the dragon's POTG: {}", startPotg(server, show(choice.highlight(), choice.owner())));
		} else {
			Overcraft.LOG.info("[POTG] no POTG: no play since the last POTG");
		}
		// the run is over at the dragon, POTG or not (critique 9): its totals start again; hero time stays
		PlayerStats.runOver(server);
	}

	/**
	 * What the viewers' screens show besides the play (techniques/potg/potg_look.md), as JSON: the POTG's player and hero,
	 * their card (most-played heroes in this world, PlayerStats), and for the POTG the lineup (every viewer and their hero)
	 * and the end screen's cards (players, then mobs with what they did: MobStats; the dragon always).
	 */
	static com.google.gson.JsonObject showData(MinecraftServer server, Show show, List<ServerPlayer> viewers, boolean potg) {
		com.google.gson.JsonObject o = new com.google.gson.JsonObject();
		o.addProperty("player", show.player());
		o.addProperty("hero", show.highlight().hero);
		o.addProperty("heroName", show.hero());
		o.addProperty("dimension", show.highlight().dimension);
		com.google.gson.JsonArray most = new com.google.gson.JsonArray();
		for (var e : PlayerStats.mostPlayed(server, show.owner(), 3)) {
			com.google.gson.JsonObject m = new com.google.gson.JsonObject();
			m.addProperty("hero", e.getKey());
			m.addProperty("seconds", e.getValue());
			most.add(m);
		}
		o.add("most", most);
		if (!potg) {
			return o;
		}
		com.google.gson.JsonArray lineup = new com.google.gson.JsonArray();
		com.google.gson.JsonArray cards = new com.google.gson.JsonArray();
		for (ServerPlayer p : viewers) {
			com.google.gson.JsonObject l = new com.google.gson.JsonObject();
			l.addProperty("name", p.getName().getString());
			l.addProperty("hero", heroOf(server, p));
			lineup.add(l);
		}
		// the clip's end screen has two cards a side; ours: up to three players, then two mobs (ours)
		List<ServerPlayer> byStat = new ArrayList<>(viewers);
		byStat.sort(java.util.Comparator.comparingDouble((ServerPlayer p) -> statOf(server, p)[0]).reversed());
		for (ServerPlayer p : byStat.subList(0, Math.min(3, byStat.size()))) {
			double[] stat = statOf(server, p);
			com.google.gson.JsonObject c = new com.google.gson.JsonObject();
			c.addProperty("side", "ally");
			c.addProperty("name", p.getName().getString());
			c.addProperty("hero", heroOf(server, p));
			c.addProperty("stat", Math.round(stat[0]));
			// the clip's labels (HEALING DONE, HERO DAMAGE DONE); "DAMAGE DONE" since most of ours is on mobs
			c.addProperty("label", stat[1] == 1 ? "HEALING DONE" : stat[1] == 2 ? "ELIMINATIONS" : "DAMAGE DONE");
			cards.add(c);
		}
		MobStats.Mob dragon = null;
		MobStats.Mob other = null;
		for (MobStats.Mob m : MobStats.last(server)) {
			if (m.type.equals("minecraft:ender_dragon")) {
				dragon = dragon == null || better(m, dragon) ? m : dragon;
			} else if (other == null || better(m, other)) {
				other = m;
			}
		}
		if (dragon == null) {
			dragon = new MobStats.Mob();
			dragon.type = "minecraft:ender_dragon";
		}
		List<MobStats.Mob> enemies = other == null || other.playersKilled == 0 && other.damageToPlayers < 1
			? List.of(dragon) : List.of(dragon, other);
		for (MobStats.Mob m : enemies) {
			com.google.gson.JsonObject c = new com.google.gson.JsonObject();
			c.addProperty("side", "enemy");
			c.addProperty("mob", m.type);
			c.addProperty("name", m.name != null ? m.name : "");
			boolean kills = m.playersKilled > 0;
			c.addProperty("stat", kills ? m.playersKilled : Math.round(m.damageToPlayers));
			c.addProperty("label", kills ? (m.playersKilled == 1 ? "PLAYER KILLED" : "PLAYERS KILLED") : "DAMAGE TO PLAYERS");
			cards.add(c);
		}
		o.add("lineup", lineup);
		o.add("cards", cards);
		return o;
	}

	private static String heroOf(MinecraftServer server, ServerPlayer p) {
		dev.overcraft.hero.Hero hero = HeroManager.hero(p);
		return hero != null ? hero.id : PlayerStats.of(server, p.getUUID()).lastHero;
	}

	private static boolean better(MobStats.Mob a, MobStats.Mob b) {
		return a.playersKilled != b.playersKilled ? a.playersKilled > b.playersKilled : a.damageToPlayers > b.damageToPlayers;
	}

	/** A player's one stat for their card, a notable one as Overwatch shows: healing if it beats damage, else damage, else eliminations (ours). */
	private static double[] statOf(MinecraftServer server, ServerPlayer p) {
		PlayerStats.Player s = PlayerStats.of(server, p.getUUID());
		if (s.healing > s.damage) {
			return new double[] {s.healing, 1};
		}
		if (s.damage > 0 || s.kills == 0) {
			return new double[] {s.damage, 0};
		}
		return new double[] {s.kills, 2};
	}

	/** Whether this world's dragon has been killed (the Highlights menu appears only after: owner, 2026-11-11). */
	public static boolean dragonKilled(MinecraftServer server) {
		ServerLevel end = server.getLevel(net.minecraft.world.level.Level.END);
		var fight = end == null ? null : end.getDragonFight();
		return fight != null && fight.hasPreviouslyKilledDragon() || PotgState.dragonKilled(server);
	}

	/**
	 * The Highlights menu (HighlightsPayload): watch -1 sends the player their own top 5, watch n plays their n-th to them
	 * alone (nobody else is pulled in). Only after the world's dragon has died; not during a showing.
	 */
	public static void highlightsAsked(ServerPlayer player, int watch, String arg) {
		MinecraftServer server = player.level().getServer();
		if (watch == dev.overcraft.net.HighlightsPayload.DONE) {
			viewerDoneWatching(player);
			return;
		}
		if (watch == dev.overcraft.net.HighlightsPayload.STATUS) {
			ServerPlayNetworking.send(player, new dev.overcraft.net.HighlightsPayload(dev.overcraft.net.HighlightsPayload.STATUS,
				dragonKilled(server) ? "1" : "0"));
			return;
		}
		com.google.gson.JsonObject o = new com.google.gson.JsonObject();
		if (!dragonKilled(server)) {
			o.addProperty("locked", true);
			ServerPlayNetworking.send(player, new dev.overcraft.net.HighlightsPayload(-1, o.toString()));
			return;
		}
		List<Highlights.Highlight> list = Highlights.of(server, player.getUUID());
		if (watch == dev.overcraft.net.HighlightsPayload.WATCH) {
			// by its time, not its place in the list (critique 8: the list can change between showing and click)
			Highlights.Highlight h = null;
			for (Highlights.Highlight x : list) {
				if (Long.toString(x.epochMs).equals(arg)) {
					h = x;
				}
			}
			String result = h == null ? "That highlight is gone" : !player.isAlive() ? "Not while dead"
				: watchHighlight(player, player.getUUID(), h);
			Overcraft.LOG.info("[POTG] {} asks to watch highlight {}: {}", player.getName().getString(), arg, result);
			if (!result.startsWith("Watching")) {
				player.sendOverlayMessage(net.minecraft.network.chat.Component.literal(result));
			}
			return;
		}
		com.google.gson.JsonArray arr = new com.google.gson.JsonArray();
		for (Highlights.Highlight h : list) {
			com.google.gson.JsonObject j = new com.google.gson.JsonObject();
			j.addProperty("hero", h.hero);
			j.addProperty("category", h.category);
			j.addProperty("score", Math.round(h.score));
			j.addProperty("epochMs", h.epochMs);
			j.addProperty("dimension", h.dimension);
			arr.add(j);
		}
		o.add("highlights", arr);
		ServerPlayNetworking.send(player, new dev.overcraft.net.HighlightsPayload(-1, o.toString()));
	}

	/** A highlight as a showing, the hero by name for the card. */
	public static Show show(Highlights.Highlight h, UUID owner) {
		dev.overcraft.hero.Hero hero = dev.overcraft.hero.Hero.byId(h.hero);
		return new Show(h, owner, h.player, hero == null ? "" : hero.displayName, h.category);
	}

	/** The POTG for everyone online, the world held: the card, then the replay. Also the dev command's. */
	public static String startPotg(MinecraftServer server, Show show) {
		if (active) {
			return "A showing is already playing";
		}
		List<ServerPlayer> viewers = new ArrayList<>(server.getPlayerList().getPlayers());
		if (viewers.isEmpty()) {
			return "Nobody to show it to";
		}
		int lead = LINEUP_MS + DIP_MS + INTRO_MS;
		begin(server, viewers, true, lead);
		// the plays count as shown once the replay starts (replay()): a missing segment left them spent (the critique's 6)
		long shownFrom = System.currentTimeMillis();
		potgShownFrom = shownFrom;
		String data = showData(server, show, viewers, true).toString();
		for (ServerPlayer p : viewers) {
			ServerPlayNetworking.send(p, new PotgPayload(PotgPayload.CARD, show.player(), show.hero(), show.category(), lead / 1000f, data));
		}
		Overcraft.LOG.info("[POTG] showing {} to {} viewer(s), world frozen (was {})", show.highlight(), viewers.size(), wasFrozen);
		var zipped = PotgRecorder.hold(server);
		// this showing's, when its zip finishes: a slow zip mustn't start its replay inside a later showing (#170, the critique's 7)
		int gen = generation;
		later(server, lead, () -> zipped.whenComplete((v, err) -> server.execute(() -> {
			if (active && generation == gen) {
				replay(server, show, viewers);
			}
		})));
		return "Showing " + show.highlight();
	}

	/** One player watches one of their saved highlights alone (owner, 2026-11-11): nobody else moves, the world runs on. */
	public static String watchHighlight(ServerPlayer player, UUID owner, Highlights.Highlight h) {
		MinecraftServer server = player.level().getServer();
		if (active || holdUntil > 0) {
			return "A showing is already playing";
		}
		int lead = DIP_MS + INTRO_MS;
		begin(server, List.of(player), false, lead);
		Show show = show(h, owner);
		// every highlight opens with the hero's intro, as the POTG does (owner, 2026-11-11)
		ServerPlayNetworking.send(player, new PotgPayload(PotgPayload.SOLO, h.player, show.hero(), h.category, lead / 1000f,
			showData(server, show, List.of(player), false).toString()));
		// both recorders stopped here, on the server thread (#172: the viewer's was stopped from the zip's writer thread once
		// the owner's zip was done; for their own highlight that was the new segment the server thread had just started and was
		// ticking, and a dedicated server crashed recording into its shut writer)
		var ownerZip = PotgRecorder.holdOne(server, owner);
		var zipped = owner.equals(player.getUUID()) ? ownerZip
			: java.util.concurrent.CompletableFuture.allOf(ownerZip, PotgRecorder.holdOne(server, player.getUUID()));
		int gen = generation;
		later(server, lead, () -> zipped.whenComplete((v, err) -> server.execute(() -> {
			// still this showing (a slow zip after the dragon's POTG replaced it: #170), and the viewer alive and here (the void,
			// /kill or a quit during the intro: no replay for a dead or gone viewer, the critique's 3)
			if (active && generation == gen && player.isAlive() && !player.hasDisconnected()) {
				replay(server, show, List.of(player));
			} else if (active && generation == gen) {
				// no replay for them: the showing ends now, not at its watchdog 37 s in (found playing: a viewer killed
				// during the card waited it out)
				end(server, "the viewer is dead or gone");
			}
		})));
		return "Watching " + h;
	}

	private static boolean warmed;

	/**
	 * Reads the replay's code from the disk while the card is up, off the server's thread. The first replay of a session did it as
	 * it opened, with the server stopped and the screen white: 0.9 to 4.1 s on a slow disk, and the dragon's is nearly always the first.
	 * Only loads the classes; one that can't be here (a client's, on a server) is passed over, and opening says so if it was needed.
	 */
	private static void warm() {
		if (warmed) {
			return;
		}
		warmed = true;
		Thread thread = new Thread(() -> {
			long from = System.nanoTime();
			int loaded = 0;
			String root = "dev/overcraft/vendor/arcade";
			var mod = net.fabricmc.loader.api.FabricLoader.getInstance().getModContainer(Overcraft.MOD_ID);
			// (one root in a jar; in development the Kotlin classes have their own)
			for (Path top : mod.isEmpty() ? List.<Path>of() : mod.get().getRootPaths()) {
				Path dir = top.resolve(root);
				if (!Files.isDirectory(dir)) {
					continue;
				}
				try (var files = Files.walk(dir)) {
					for (Path file : (Iterable<Path>) files::iterator) {
						String name = dir.relativize(file).toString().replace(file.getFileSystem().getSeparator(), "/");
						// (a mixin's class can't be loaded by name)
						if (name.endsWith(".class") && !name.contains("mixins/")) {
							try {
								Class.forName((root + "/" + name.substring(0, name.length() - 6)).replace('/', '.'), false, PotgReplay.class.getClassLoader());
								loaded++;
							} catch (ClassNotFoundException | LinkageError | RuntimeException e) {
								Overcraft.LOG.debug("[POTG] not read ahead: {}", e.toString());
							}
						}
					}
				} catch (java.io.IOException | java.io.UncheckedIOException e) {
					Overcraft.LOG.warn("[POTG] couldn't read the replay's code ahead: {}", e.toString());
				}
			}
			try {
				ReplayViewers.warm();
			} catch (LinkageError | RuntimeException e) {
				Overcraft.LOG.warn("[POTG] couldn't start the replay's coroutines ahead: {}", e.toString());
			}
			Overcraft.LOG.info("[POTG] the replay's code read ahead: {} classes in {} ms", loaded, (System.nanoTime() - from) / 1_000_000);
		}, "Overcraft replay code");
		thread.setDaemon(true);
		thread.start();
	}

	private static void begin(MinecraftServer server, List<ServerPlayer> viewers, boolean holdWorld, int leadMs) {
		warm();
		generation++;
		active = true;
		holdsWorld = holdWorld;
		VIEWERS.clear();
		WATCHING.clear();
		for (ServerPlayer viewer : viewers) {
			VIEWERS.add(viewer.getUUID());
		}
		startedAt = System.currentTimeMillis();
		watchdogAt = startedAt + leadMs + WINDOW_TICKS * 50L + WATCHDOG_EXTRA_MS;
		// a new showing during the last one's end screen (only a dragon's POTG may start then): the hold ends first, so the
		// world goes back to how it was before the first showing
		thaw(server, "a new showing");
		wasFrozen = server.tickRateManager().isFrozen();
		if (holdWorld) {
			// broadcast to everyone but the viewers, whose copies ReplayTap holds back
			server.tickRateManager().setFrozen(true);
		}
		later(server, watchdogAt - startedAt, () -> end(server, "watchdog"));
	}

	private static void replay(MinecraftServer server, Show show, List<ServerPlayer> viewers) {
		if (!active) {
			return;
		}
		List<ServerPlayer> online = new ArrayList<>();
		for (ServerPlayer p : viewers) {
			ServerPlayer now = server.getPlayerList().getPlayer(p.getUUID());
			// not one who left during the card and came back (viewerLeft took them out): their new client never had the card,
			// and they'd watch without a viewer's protections, maybe never put back (#172); they wait in the held world
			if (now != null && VIEWERS.contains(p.getUUID())) {
				online.add(now);
			}
		}
		List<ServerPlayer> started = backend.play(server, show, online);
		if (!started.isEmpty() && holdsWorld && potgShownFrom > 0) {
			PotgState.setLastPotg(server, potgShownFrom);
			potgShownFrom = 0;
		}
		for (ServerPlayer p : started) {
			WATCHING.add(p.getUUID());
		}
		Overcraft.LOG.info("[POTG] replay started for {} viewer(s) {} ms after the card began", started.size(),
			System.currentTimeMillis() - startedAt);
		if (started.isEmpty()) {
			end(server, "nothing to replay");
		}
	}

	/** A viewer's stream reached the window's end (server thread): they're put back; the last one ends the showing. */
	private static void viewerDone(MinecraftServer server, UUID id) {
		if (!WATCHING.remove(id)) {
			return;
		}
		cut(server, id);
		ReplayViewer v = viewerOf(id);
		if (v != null) {
			v.stop();
		}
		if (WATCHING.isEmpty()) {
			end(server, "replay done");
		}
	}

	/** The play is over for this viewer: their screen cuts to black now, before they're put back (the clip's hard cut). */
	private static void cut(MinecraftServer server, UUID id) {
		PotgPayload cut = new PotgPayload(PotgPayload.CUT, "", "", "", 0);
		ReplayViewer v = viewerOf(id);
		if (v != null) {
			// a viewer is out of the player list while it watches: through the viewer's own channel (found in play: the CUT
			// sent to the player list never came, and the return's loading screen showed under the banner)
			((dev.overcraft.vendor.arcade.replay.ducks.ReplayViewable) v.getConnection())
				.arcade_sendReplayViewerPacket(new net.minecraft.network.protocol.common.ClientboundCustomPayloadPacket(cut));
			return;
		}
		ServerPlayer p = server.getPlayerList().getPlayer(id);
		if (p != null) {
			ServerPlayNetworking.send(p, cut);
		}
	}

	private static @Nullable ReplayViewer viewerOf(UUID id) {
		for (ReplayViewer v : ReplayViewers.viewers()) {
			if (v.getPlayer().getUUID().equals(id)) {
				return v;
			}
		}
		return null;
	}

	/** Every viewer is put back, the world thaws, the clients hear the showing is over. */
	private static void end(MinecraftServer server, String why) {
		if (!active) {
			return;
		}
		for (UUID id : new ArrayList<>(WATCHING)) {
			cut(server, id);
		}
		for (ReplayViewer v : new ArrayList<>(ReplayViewers.viewers())) {
			if (VIEWERS.contains(v.getPlayer().getUUID())) {
				try {
					v.stop();
				} catch (Exception e) {
					Overcraft.LOG.warn("[POTG] a viewer didn't stop cleanly", e);
				}
			}
		}
		active = false;
		generation++;
		WATCHING.clear();
		if (holdsWorld) {
			// held on through the end screen: thawed when every viewer's end screen is done, or the worst case (tick)
			holdUntil = System.currentTimeMillis() + OUTRO_MS + OUTRO_SLACK_MS;
			OUTRO.clear();
			for (ServerPlayer p : server.getPlayerList().getPlayers()) {
				if (VIEWERS.contains(p.getUUID())) {
					OUTRO.add(p.getUUID());
				}
			}
		}
		for (ServerPlayer player : server.getPlayerList().getPlayers()) {
			if (VIEWERS.contains(player.getUUID())) {
				ServerPlayNetworking.send(player, new PotgPayload(PotgPayload.END, "", "", "", 0));
				// the live world's time and weather again: the replay's own were shown (a night play replays at night), and the
				// rejoin's were dropped while the showing was still active (ReplayTap), so a noon world stayed dark (found replaying)
				server.getPlayerList().sendLevelInfo(player, player.level());
				// held looks come again, as for someone who has just come to see them (the replay's hero_sync overwrote the
				// viewer's own client state: the spike)
				var map = ((dev.overcraft.mixin.ChunkMapAccessor) player.level().getChunkSource().chunkMap).overcraft$entityMap();
				for (Object o : map.values()) {
					dev.overcraft.mixin.TrackedEntityAccessor tracked = (dev.overcraft.mixin.TrackedEntityAccessor) o;
					if (tracked.overcraft$entity() == player || tracked.overcraft$seenBy().contains(player.connection)) {
						HeroManager.showState(tracked.overcraft$entity(), player);
					}
				}
			}
		}
		PotgRecorder.release();
		Overcraft.LOG.info("[POTG] showing ended ({}) after {} ms, world {}", why, System.currentTimeMillis() - startedAt,
			!holdsWorld ? "not held" : "held for the end screen");
		VIEWERS.clear();
	}

	/** END_SERVER_TICK, first: true while a showing holds the world, and then the mod's own ticks are skipped too. */
	public static boolean tick(MinecraftServer server) {
		if (!active) {
			if (holdUntil > 0) {
				OUTRO.removeIf(id -> server.getPlayerList().getPlayer(id) == null);
				if (OUTRO.isEmpty() || System.currentTimeMillis() >= holdUntil) {
					thaw(server, OUTRO.isEmpty() ? "every end screen done" : "worst case");
				}
			}
			return holdUntil > 0;
		}
		for (ServerPlayer player : server.getPlayerList().getPlayers()) {
			if (VIEWERS.contains(player.getUUID())) {
				// the viewer's client sends no moves while it watches; don't let the floating check count that
				((dev.overcraft.mixin.ServerGamePacketListenerAccessor) player.connection).overcraft$setAboveGroundTickCount(0);
			}
		}
		// and once the replay has them they're out of the player list, but their listener still ticks: a dedicated server
		// (allow-flight off) kicked a viewer held in the air for "flying" about 4 s in (#170, the critique's 2)
		for (ReplayViewer v : ReplayViewers.viewers()) {
			ServerPlayer player = v.getPlayer();
			if (VIEWERS.contains(player.getUUID()) && player.connection != null) {
				((dev.overcraft.mixin.ServerGamePacketListenerAccessor) player.connection).overcraft$setAboveGroundTickCount(0);
			}
		}
		if (System.currentTimeMillis() > watchdogAt) {
			end(server, "watchdog");
		}
		return holdsWorld;
	}

	/** The end screen's hold is over (or must end now): the world back as it was before the showing. Every end path comes here. */
	private static void thaw(MinecraftServer server, String why) {
		if (holdUntil <= 0) {
			return;
		}
		holdUntil = 0;
		OUTRO.clear();
		server.tickRateManager().setFrozen(wasFrozen);
		Overcraft.LOG.info("[POTG] end screen over ({}): world {}", why, wasFrozen ? "left frozen" : "thawed");
	}

	/** A viewer's client: its end screen (or a solo's black) is over and its input is back. */
	public static void viewerDoneWatching(ServerPlayer player) {
		OUTRO.remove(player.getUUID());
		if (VICTORY_OWED.remove(player.getUUID())) {
			ServerPlayNetworking.send(player, new dev.overcraft.net.VictoryPayload());
		}
		// the dragon fight's music where it stands now: its news was held back while they watched (#172)
		EndPhase.joined(player);
	}

	/** Solo viewers put back at a dragon's death, who get its VICTORY once they're back (out of the player list, they missed it). */
	private static final java.util.Set<UUID> VICTORY_OWED = new java.util.HashSet<>();

	/**
	 * A dragon died (Overcraft's AFTER_DEATH, before VICTORY is sent): a highlight someone watches alone ends now, so they see
	 * the kill's VICTORY with everyone (#172: it was dropped, the solo ending only at the POTG's cue 7 s later).
	 */
	public static void soloEndsAtDragonDeath(MinecraftServer server) {
		if (!active || holdsWorld) {
			return;
		}
		VICTORY_OWED.addAll(VIEWERS);
		end(server, "the dragon died");
	}

	/**
	 * A viewer left the server (the vendored listener's onDisconnect, server thread): their viewer closes without finishing, so
	 * they're no longer waited for; the last one still watching ends the showing now. Before, the others sat in the frozen
	 * world until the watchdog, 13-20 s late (#170, the critique's 1).
	 */
	public static void viewerLeft(MinecraftServer server, UUID id) {
		OUTRO.remove(id);
		// a VICTORY owed to one who left before they were back isn't shown at their next showing (the critique of 0.3.120)
		VICTORY_OWED.remove(id);
		if (!active) {
			return;
		}
		VIEWERS.remove(id);
		if (WATCHING.remove(id) && WATCHING.isEmpty() || VIEWERS.isEmpty()) {
			// (also during the card, before anyone watches: a solo viewer who relogged left an empty showing to the watchdog,
			// 37 s in which they couldn't watch another: #172)
			end(server, "the last viewer left");
		}
	}

	/**
	 * SERVER_STOPPING, first: a showing ends, its viewers put back in the player list so the server saves them, and the world
	 * back as it was (#172: a viewer is out of the player list while it watches, and a /stop then never saved them).
	 */
	public static void serverStopping(MinecraftServer server) {
		end(server, "the server is stopping");
		thaw(server, "the server is stopping");
		dragonToken++; // its card's timer would still go off, on the timer's own thread (#195)
	}

	/** Whether the POTG's end screen still holds the world (no highlight may start then: critique 1). */
	public static boolean holding() {
		return holdUntil > 0;
	}

	public static void clear() {
		VICTORY_OWED.clear();
		active = false;
		holdUntil = 0;
		OUTRO.clear();
		dragonPending = false;
		dragonToken++;
		generation++;
		VIEWERS.clear();
		WATCHING.clear();
	}
}
