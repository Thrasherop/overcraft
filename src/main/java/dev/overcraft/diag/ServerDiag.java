package dev.overcraft.diag;

import com.mojang.brigadier.CommandDispatcher;
import com.mojang.brigadier.arguments.StringArgumentType;
import dev.overcraft.hero.Hero;
import dev.overcraft.hero.HeroManager;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.IdentityHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.atomic.LongAdder;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.common.ClientboundCustomPayloadPacket;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;

/**
 * The server's side of the diagnostics: the tick's clock and where each tick went (packets, each dimension, its entities by
 * type, autosaves, each of the mod's own systems), what it sent, a heartbeat line a minute, {@code /lagmark}, and what a crash
 * report gets. The hooks are in dev.overcraft.mixin.diag; all of it runs on the server thread unless it says otherwise.
 */
public final class ServerDiag {
	public static final LoopWatch TICK = new LoopWatch("tick", "S", 100, 250, 100);
	/**
	 * The server's work between ticks: the queued tasks and the chunk work it runs while it waits for the next tick
	 * (MinecraftServer.waitUntilNextTick). A command, a chunk load finishing or a task another thread queued runs here, outside
	 * the tick: a stall here showed only as Minecraft's "Can't keep up!" (found testing, 2026-12-05).
	 */
	public static final LoopWatch TASK = new LoopWatch("between-tick task", "S", 100, 250, 100);
	private static boolean inTick;
	private static volatile boolean crashNextTick;
	/** Dev only (/ocdiagtest noflight): the integrated server acts as a dedicated one without allow-flight, so its "floating too long" kick can be tested (#188). */
	public static volatile boolean devNoFlight;
	/** Dev only (DevPvp): players' update interval in ticks; 0 is ours (1: PlayerIntervalMixin), 2 Minecraft's. */
	public static volatile int devPlayerInterval;
	/** Dev only (/ocdiagtest floatfix false): Minecraft's kick left alone for heroes, to show the fix is what stops it (#188). */
	public static volatile boolean devFloatFixOff;
	private static volatile MinecraftServer server;
	private static long tickStart;
	private static long lastBeat;
	private static int ticksThisMinute;
	/** Each entity type's tick time: [this tick ns, this tick count, minute ns, minute count]. */
	private static final Map<EntityType<?>, long[]> ENTITY_TIME = new IdentityHashMap<>();
	private static long entityStart;
	private static int entityDepth;
	private static long levelStart;
	private static long levelEntities;
	/** Packets sent, by type: this minute (any thread) and this tick (the server thread's). */
	private static final Map<Object, LongAdder> PACKETS_MINUTE = new ConcurrentHashMap<>();
	private static final Map<Object, int[]> PACKETS_TICK = new HashMap<>();
	private static final Map<UUID, Long> LAST_MARK = new HashMap<>();

	private ServerDiag() {
	}

	public static void started(MinecraftServer s) {
		server = s;
		Sampler.watch(TICK);
		Sampler.watch(TASK);
		lastBeat = System.currentTimeMillis();
		Diag.line("S", "SERVER started: " + (s.isDedicatedServer() ? "dedicated" : "integrated") + ", view distance "
			+ s.getPlayerList().getViewDistance() + ", simulation distance " + s.getPlayerList().getSimulationDistance()
			+ ", max players " + s.getPlayerList().getMaxPlayers());
	}

	public static void stopping(MinecraftServer s) {
		Diag.line("S", "SERVER stopping (tick " + s.getTickCount() + ")");
		DiskDiag.stopping(s);
		StopRace.stopping(s);
	}

	public static void stopped() {
		DiskDiag.stopped();
		server = null;
	}

	// ---- the tick (MinecraftServerDiagMixin) ----

	public static void tickBegin() {
		inTick = true;
		TICK.begin();
		tickStart = System.nanoTime();
		for (long[] t : ENTITY_TIME.values()) {
			t[0] = 0;
			t[1] = 0;
		}
		PACKETS_TICK.clear();
	}

	/** tickServer starts: what came before it this tick was the queued packets (the players' input, the mod's payloads). */
	public static void packetsDone() {
		if (tickStart != 0) {
			TICK.phase("packets", System.nanoTime() - tickStart);
			tickStart = 0;
		}
	}

	public static void tickEnd(MinecraftServer s) {
		if (crashNextTick) {
			crashNextTick = false;
			throw new IllegalStateException("ocdiagtest crash (dev only)");
		}
		ticksThisMinute++;
		inTick = false;
		TICK.end(ServerDiag::describe);
		long now = System.currentTimeMillis();
		if (now - lastBeat >= 60_000) {
			heartbeat(s, now);
		}
	}

	/** A task between ticks starts (pollTask): inside a tick it's the tick's own time, already measured. */
	public static void taskBegin() {
		if (!inTick) {
			TASK.begin();
		}
	}

	public static void taskEnd() {
		if (!inTick) {
			TASK.end(ServerDiag::describe);
		}
	}

	public static void levelBegin() {
		levelStart = System.nanoTime();
		levelEntities = 0;
	}

	public static void levelEnd(ServerLevel level) {
		String dim = level.dimension().identifier().toString();
		TICK.phase("level " + dim, System.nanoTime() - levelStart);
		TICK.phase("level " + dim + " > entities", levelEntities);
	}

	public static void entityBegin() {
		if (entityDepth++ == 0) {
			entityStart = System.nanoTime();
		}
	}

	public static void entityEnd(Entity e) {
		if (--entityDepth != 0) {
			return;
		}
		long ns = System.nanoTime() - entityStart;
		levelEntities += ns;
		long[] t = ENTITY_TIME.get(e.getType());
		if (t == null) {
			t = new long[4];
			ENTITY_TIME.put(e.getType(), t);
		}
		t[0] += ns;
		t[1]++;
		t[2] += ns;
		t[3]++;
	}

	public static void autosave(long nanos) {
		TICK.phase("autosave", nanos);
		Diag.event("S", "AUTOSAVE " + Math.round(nanos / 1e6) + " ms");
	}

	/** One of the mod's systems ran (Overcraft's END_SERVER_TICK): its time, under "overcraft". */
	public static long lap(String part, long since) {
		long now = System.nanoTime();
		TICK.phase("overcraft", now - since);
		TICK.phase("overcraft > " + part, now - since);
		return now;
	}

	// ---- packets (PacketSendDiagMixin; any thread) ----

	public static void sent(Packet<?> packet) {
		Object key = packet instanceof ClientboundCustomPayloadPacket custom ? custom.payload().type() : packet.type();
		PACKETS_MINUTE.computeIfAbsent(key, k -> new LongAdder()).increment();
		MinecraftServer s = server;
		if (s != null && s.isSameThread()) {
			PACKETS_TICK.computeIfAbsent(key, k -> new int[1])[0]++;
		}
	}

	private static String packetName(Object key) {
		String s = key.toString();
		// "PacketType[clientbound/minecraft:set_entity_motion]", "Type[id=overcraft:effect]"
		int a = s.lastIndexOf('/');
		int b = s.indexOf("id=");
		s = b >= 0 ? s.substring(b + 3) : a >= 0 ? s.substring(a + 1) : s;
		return s.replace("]", "").replace("minecraft:", "");
	}

	// ---- what the server knows, for a report ----

	private static String player(ServerPlayer p) {
		Hero hero = HeroManager.hero(p);
		return String.format(Locale.ROOT, "%s (%s%s, %s %d %d %d, %.0f hp, ping %d ms%s)", p.getGameProfile().name(),
			hero == null ? "no hero" : hero.displayName, hero != null && !HeroManager.heroMode(p) ? ", minecraft mode" : "",
			p.level().dimension().identifier().getPath(), p.getBlockX(), p.getBlockY(), p.getBlockZ(), p.getHealth(),
			p.connection.latency(), p.isDeadOrDying() ? ", dead" : "");
	}

	/** The state block of a report (on the server thread). */
	static void describe(StringBuilder sb) {
		MinecraftServer s = server;
		if (s == null) {
			sb.append("  (no server)\n");
			return;
		}
		sb.append("  tick ").append(s.getTickCount()).append(", players ").append(s.getPlayerList().getPlayerCount()).append('\n');
		for (ServerPlayer p : s.getPlayerList().getPlayers()) {
			sb.append("    ").append(player(p)).append('\n');
		}
		Map<String, Integer> counts = new HashMap<>();
		for (ServerLevel level : s.getAllLevels()) {
			int n = 0;
			for (Entity e : level.getAllEntities()) {
				n++;
				counts.merge(BuiltInRegistries.ENTITY_TYPE.getKey(e.getType()).toString(), 1, Integer::sum);
			}
			sb.append("  ").append(level.dimension().identifier()).append(": ").append(n).append(" entities, ")
				.append(chunks(level)).append(" chunks loaded\n");
		}
		sb.append("  entities by type: ").append(top(counts, 25)).append('\n');
		Map<String, Long> slow = new HashMap<>();
		for (Map.Entry<EntityType<?>, long[]> e : ENTITY_TIME.entrySet()) {
			if (e.getValue()[0] > 0) {
				slow.put(BuiltInRegistries.ENTITY_TYPE.getKey(e.getKey()) + " x" + e.getValue()[1], e.getValue()[0] / 1000);
			}
		}
		sb.append("  entity tick time this tick (us): ").append(top(slow, 20)).append('\n');
		Map<String, Integer> pk = new HashMap<>();
		for (Map.Entry<Object, int[]> e : PACKETS_TICK.entrySet()) {
			pk.put(packetName(e.getKey()), e.getValue()[0]);
		}
		sb.append("  packets sent this tick: ").append(top(pk, 20)).append('\n');
	}

	private static <N extends Number> String top(Map<String, N> m, int n) {
		List<Map.Entry<String, N>> list = new ArrayList<>(m.entrySet());
		list.sort((a, b) -> Double.compare(b.getValue().doubleValue(), a.getValue().doubleValue()));
		StringBuilder sb = new StringBuilder();
		for (int i = 0; i < Math.min(n, list.size()); i++) {
			sb.append(i > 0 ? ", " : "").append(list.get(i).getKey()).append(' ').append(list.get(i).getValue());
		}
		return sb.toString();
	}

	/**
	 * "8836 (2500 full)". Most of what Minecraft holds isn't a whole chunk: at view distance 10 a player alone holds 47 x 47 = 2209,
	 * 625 of them full and 441 running mobs, the rest a half-generated ring round them (the same without the mod; measured).
	 */
	private static String chunks(ServerLevel level) {
		int full = 0;
		for (net.minecraft.server.level.ChunkHolder h : ((dev.overcraft.mixin.diag.ChunkMapDiagAccessor) level.getChunkSource().chunkMap).overcraft$holders().values()) {
			if (h.getTicketLevel() <= 33) {
				full++;
			}
		}
		return level.getChunkSource().getLoadedChunksCount() + " (" + full + " full)";
	}

	// ---- the heartbeat: one line a minute ----

	private static void heartbeat(MinecraftServer s, long now) {
		double secs = (now - lastBeat) / 1000.0;
		lastBeat = now;
		// the mod's share first: minutePhases below resets the minute's totals
		Map<String, Long> modTotals = TICK.minutePhaseTotals("overcraft > ");
		StringBuilder sb = new StringBuilder("HB ");
		sb.append(TICK.minute());
		sb.append(" | ").append(TASK.minute());
		TASK.minutePhases(0);
		sb.append(String.format(Locale.ROOT, " | tps %.1f", ticksThisMinute / secs));
		ticksThisMinute = 0;
		sb.append(" | ").append(Diag.heap()).append(", ").append(Diag.gcMinute());
		sb.append(" | ").append(DiskDiag.minute(s));
		sb.append(" | recorder: ").append(dev.overcraft.vendor.arcade.replay.io.writer.ReplayWriter.waiting()).append(" writes waiting");
		MemoryDiag.minute(s);
		sb.append(" | slowest parts: ").append(TICK.minutePhases(6));
		sb.append(" | players ").append(s.getPlayerList().getPlayerCount()).append(':');
		for (ServerPlayer p : s.getPlayerList().getPlayers()) {
			sb.append(' ').append(player(p)).append(';');
		}
		Map<String, Integer> counts = new HashMap<>();
		sb.append(" | levels:");
		for (ServerLevel level : s.getAllLevels()) {
			int n = 0;
			for (Entity e : level.getAllEntities()) {
				n++;
				counts.merge(BuiltInRegistries.ENTITY_TYPE.getKey(e.getType()).toString(), 1, Integer::sum);
			}
			sb.append(' ').append(level.dimension().identifier().getPath()).append(' ').append(n).append(" ents/")
				.append(chunks(level)).append(" chunks;");
		}
		sb.append(" | most entities: ").append(top(counts, 8));
		Map<String, Integer> ours = new HashMap<>();
		for (Map.Entry<String, Integer> e : counts.entrySet()) {
			if (e.getKey().startsWith("overcraft:")) {
				ours.put(e.getKey().substring(10), e.getValue());
			}
		}
		if (!ours.isEmpty()) {
			sb.append(" | mod entities: ").append(top(ours, 12));
		}
		Map<String, Long> slow = new HashMap<>();
		for (Map.Entry<EntityType<?>, long[]> e : ENTITY_TIME.entrySet()) {
			if (e.getValue()[2] >= 1_000_000) {
				slow.put(BuiltInRegistries.ENTITY_TYPE.getKey(e.getKey()).getPath(), e.getValue()[2] / 1_000_000);
			}
			e.getValue()[2] = 0;
			e.getValue()[3] = 0;
		}
		sb.append(" | entity ms/min: ").append(top(slow, 8));
		Map<String, Long> mod = new HashMap<>();
		for (Map.Entry<String, Long> e : modTotals.entrySet()) {
			if (e.getValue() >= 1_000_000) {
				mod.put(e.getKey().substring(12), e.getValue() / 1_000_000);
			}
		}
		sb.append(" | mod ms/min: ").append(top(mod, 8));
		Map<String, Long> pk = new HashMap<>();
		for (Map.Entry<Object, LongAdder> e : PACKETS_MINUTE.entrySet()) {
			pk.put(packetName(e.getKey()), e.getValue().sumThenReset());
		}
		pk.values().removeIf(v -> v == 0);
		sb.append(" | packets/min: ").append(top(pk, 10));
		Diag.line("S", sb.toString());
	}

	// ---- /lagmark: a player says "that, just now" ----

	public static void register(CommandDispatcher<CommandSourceStack> dispatcher) {
		dispatcher.register(Commands.literal("lagmark")
			.executes(c -> mark(c.getSource(), ""))
			.then(Commands.argument("note", StringArgumentType.greedyString())
				.executes(c -> mark(c.getSource(), StringArgumentType.getString(c, "note")))));
		// dev only (runClient's -Dovercraft.dev): stall or crash the server on purpose, to see the reports they leave
		if (Boolean.getBoolean("overcraft.dev")) {
			dispatcher.register(Commands.literal("ocdiagtest")
				.then(Commands.literal("stall").then(Commands.argument("ms", com.mojang.brigadier.arguments.IntegerArgumentType.integer(1, 70_000))
					.executes(c -> {
						long end = System.nanoTime() + com.mojang.brigadier.arguments.IntegerArgumentType.getInteger(c, "ms") * 1_000_000L;
						while (System.nanoTime() < end) {
							stallHere();
						}
						return 1;
					})))
				// on the next tick, not in the command: the command system catches what a command throws
				.then(Commands.literal("crash").executes(c -> {
					crashNextTick = true;
					return 1;
				}))
				.then(Commands.literal("noflight").then(Commands.argument("on", com.mojang.brigadier.arguments.BoolArgumentType.bool())
					.executes(c -> {
						devNoFlight = com.mojang.brigadier.arguments.BoolArgumentType.getBool(c, "on");
						c.getSource().sendSuccess(() -> net.minecraft.network.chat.Component.literal("allow-flight " + (devNoFlight ? "off (as a dedicated server)" : "back on")), false);
						return 1;
					})))
				.then(Commands.literal("shown").then(Commands.argument("on", com.mojang.brigadier.arguments.BoolArgumentType.bool())
					.executes(c -> {
						dev.overcraft.hero.Shown.devOff = !com.mojang.brigadier.arguments.BoolArgumentType.getBool(c, "on");
						c.getSource().sendSuccess(() -> net.minecraft.network.chat.Component.literal("shots tested against what the shooter saw: " + !dev.overcraft.hero.Shown.devOff), false);
						return 1;
					})))
				.then(Commands.literal("heroboxes").then(Commands.argument("on", com.mojang.brigadier.arguments.BoolArgumentType.bool())
					.executes(c -> {
						dev.overcraft.hero.HeroBoxes.devOff = !com.mojang.brigadier.arguments.BoolArgumentType.getBool(c, "on");
						c.getSource().sendSuccess(() -> net.minecraft.network.chat.Component.literal("shots tested against the heroes' own bodies: " + !dev.overcraft.hero.HeroBoxes.devOff), false);
						return 1;
					})))
				.then(Commands.literal("heldlook").then(Commands.argument("on", com.mojang.brigadier.arguments.BoolArgumentType.bool())
					.executes(c -> {
						dev.overcraft.hero.Held.devOff = !com.mojang.brigadier.arguments.BoolArgumentType.getBool(c, "on");
						c.getSource().sendSuccess(() -> net.minecraft.network.chat.Component.literal("held creatures show it: " + !dev.overcraft.hero.Held.devOff), false);
						return 1;
					})))
				.then(Commands.literal("floatfix").then(Commands.argument("on", com.mojang.brigadier.arguments.BoolArgumentType.bool())
					.executes(c -> {
						devFloatFixOff = !com.mojang.brigadier.arguments.BoolArgumentType.getBool(c, "on");
						c.getSource().sendSuccess(() -> net.minecraft.network.chat.Component.literal("hero floating fix " + (devFloatFixOff ? "off" : "on")), false);
						return 1;
					})))
				.then(Commands.literal("slowdisk").then(Commands.argument("ms", com.mojang.brigadier.arguments.IntegerArgumentType.integer(0, 1000))
					.executes(c -> {
						DiskDiag.devSlowMs = com.mojang.brigadier.arguments.IntegerArgumentType.getInteger(c, "ms");
						c.getSource().sendSuccess(() -> net.minecraft.network.chat.Component.literal("each confirmed disk write takes " + DiskDiag.devSlowMs + " ms longer"), false);
						return 1;
					})))
				.then(Commands.literal("diskwait").then(Commands.argument("on", com.mojang.brigadier.arguments.BoolArgumentType.bool())
					.executes(c -> {
						DiskDiag.devAlwaysWait = com.mojang.brigadier.arguments.BoolArgumentType.getBool(c, "on");
						c.getSource().sendSuccess(() -> net.minecraft.network.chat.Component.literal("every chunk confirmed on its own: " + DiskDiag.devAlwaysWait), false);
						return 1;
					})))
				.then(Commands.literal("stopguard").then(Commands.argument("on", com.mojang.brigadier.arguments.BoolArgumentType.bool())
					.executes(c -> {
						StopRace.guardOff = !com.mojang.brigadier.arguments.BoolArgumentType.getBool(c, "on");
						c.getSource().sendSuccess(() -> net.minecraft.network.chat.Component.literal("stop guard " + (StopRace.guardOff ? "off" : "on")), false);
						return 1;
					})))
				.then(Commands.literal("stoprace").then(Commands.argument("threads", com.mojang.brigadier.arguments.IntegerArgumentType.integer(0, 8))
					.executes(c -> {
						StopRace.threads = com.mojang.brigadier.arguments.IntegerArgumentType.getInteger(c, "threads");
						c.getSource().sendSuccess(() -> net.minecraft.network.chat.Component.literal(StopRace.threads + " threads at the next stop"), false);
						return 1;
					}))));
		}
	}

	/** A named frame for the stall test, so the report's stacks can be checked against it. */
	private static void stallHere() {
		Thread.onSpinWait();
	}

	/** The server as it is now: the last minute's ticks, the state, and the last {@code ms} of events. */
	static String snapshot(String title, long ms) {
		StringBuilder sb = new StringBuilder(64 * 1024);
		Diag.header(sb, title);
		sb.append("\n-- the last minute's ticks --\n  ").append("(ms, oldest first)\n");
		TICK.recentTo(sb, 1200);
		sb.append("\n-- state --\n");
		describe(sb);
		Diag.system(sb);
		Diag.recentEvents(sb, ms, 6000);
		return sb.toString();
	}

	/** Who sends a bug report, and what's around them: report.txt's first lines. */
	static void reporter(StringBuilder sb, ServerPlayer p) {
		sb.append("player  ").append(player(p)).append('\n');
		sb.append(String.format(Locale.ROOT, "at      %.2f %.2f %.2f, looking yaw %.0f pitch %.0f, %s, %s%s\n", p.getX(), p.getY(), p.getZ(),
			p.getYRot(), p.getXRot(), p.gameMode().getName(), p.onGround() ? "on the ground" : "in the air", p.isPassenger() ? ", riding" : ""));
		sb.append("holding ").append(p.getMainHandItem().isEmpty() ? "nothing" : p.getMainHandItem().getHoverName().getString()).append('\n');
		Map<String, Integer> near = new HashMap<>();
		for (Entity e : p.level().getEntities(p, p.getBoundingBox().inflate(24))) {
			near.merge(BuiltInRegistries.ENTITY_TYPE.getKey(e.getType()).toString(), 1, Integer::sum);
		}
		sb.append("near    ").append(near.isEmpty() ? "nothing" : top(near, 15)).append(" (within 24 blocks)\n");
	}

	private static int mark(CommandSourceStack source, String note) {
		ServerPlayer p = source.getPlayer();
		long now = System.currentTimeMillis();
		if (p != null) {
			Long last = LAST_MARK.get(p.getUUID());
			if (last != null && now - last < 15_000) {
				source.sendFailure(Component.literal("Marked a moment ago: wait a few seconds."));
				return 0;
			}
			LAST_MARK.put(p.getUUID(), now);
		}
		String who = p == null ? source.getTextName() : p.getGameProfile().name();
		String file = Diag.report("mark", "S", snapshot("S MARK by " + who + (note.isEmpty() ? "" : ": " + note), 120_000));
		Diag.line("S", "MARK by " + who + (note.isEmpty() ? "" : ": " + note));
		if (p != null) {
			// the player's own game writes its side of the same moment
			net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking.send(p, new MarkPayload(note));
		}
		source.sendSuccess(() -> Component.literal("Lag mark saved" + (file == null ? "" : " (" + file + ")")
			+ ". Send the logs/overcraft folder from the server and your game, with the time."), false);
		return 1;
	}

	// ---- crash reports (CrashReportDiagMixin; any thread) ----

	public static boolean onServerThread() {
		MinecraftServer s = server;
		return s != null && s.isSameThread();
	}
}
