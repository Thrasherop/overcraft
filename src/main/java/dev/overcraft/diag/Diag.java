package dev.overcraft.diag;

import com.sun.management.GarbageCollectionNotificationInfo;
import java.lang.management.GarbageCollectorMXBean;
import java.lang.management.ManagementFactory;
import java.lang.management.MemoryUsage;
import java.lang.management.ThreadInfo;
import java.nio.file.Path;
import java.time.Instant;
import java.time.ZoneId;
import java.time.ZonedDateTime;
import java.time.format.DateTimeFormatter;
import java.util.Locale;
import java.util.concurrent.atomic.AtomicInteger;
import javax.management.NotificationEmitter;
import javax.management.openmbean.CompositeData;
import net.fabricmc.loader.api.FabricLoader;
import net.fabricmc.loader.api.ModContainer;

/**
 * The mod's diagnostics (owner, 2026-12-05: a dedicated server for the players, after "multiple server crashes during our
 * speedrun"): enough on disk that a timestamp and the {@code logs/overcraft} folder say what was happening and why.
 * <ul>
 *   <li>{@link #event}: into the in-memory flight recorder only (the last minutes, any detail).</li>
 *   <li>{@link #line}: into today's {@code diag-<date>.log} too (and the recorder).</li>
 *   <li>Spikes, hangs, crashes and marks write their own reports with the recorder's last minute in them.</li>
 * </ul>
 * Read with {@code py tools/diag_lookup.py <folder> "<time>"}; how it works: techniques/testing/diagnostics.md.
 */
public final class Diag {
	private static final DateTimeFormatter STAMP = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss.SSS", Locale.ROOT);
	private static final DateTimeFormatter FILE = DateTimeFormatter.ofPattern("yyyy-MM-dd_HH.mm.ss", Locale.ROOT);
	private static final FlightRecorder RECORDER = new FlightRecorder();
	private static final AtomicInteger REPORTS_TODAY = new AtomicInteger();
	/** Reports a day, at most: past it only lines (a server lagging all day doesn't fill the disk; the cap holds the rest). */
	private static final int MAX_REPORTS_A_DAY = 400;
	private static volatile DiagWriter writer;
	private static volatile int reportDay = -1;
	private static long gcCount;
	private static long gcMillis;
	private static long gcWorst;

	/** What a side can add to a report about its world (players, entities), read on its own thread. */
	public interface StateSource {
		void describe(StringBuilder sb);
	}

	private Diag() {
	}

	/** Once, from the mod's initializer (both sides): opens the folder, the GC watch and the log tap. */
	public static synchronized void init() {
		if (writer != null) {
			return;
		}
		Path dir = FabricLoader.getInstance().getGameDir().resolve("logs").resolve("overcraft");
		writer = new DiagWriter(dir);
		StringBuilder sb = new StringBuilder("START ");
		sb.append(FabricLoader.getInstance().getEnvironmentType() == net.fabricmc.api.EnvType.SERVER ? "dedicated server" : "client");
		sb.append(" | mod ").append(modVersion("overcraft")).append(" | minecraft ").append(modVersion("minecraft"));
		sb.append(" | fabric-api ").append(modVersion("fabric-api")).append(" | loader ").append(modVersion("fabricloader"));
		sb.append(" | java ").append(System.getProperty("java.version")).append(' ').append(System.getProperty("java.vm.name"));
		sb.append(" | ").append(System.getProperty("os.name")).append(' ').append(System.getProperty("os.arch"));
		sb.append(" | cores ").append(Runtime.getRuntime().availableProcessors());
		sb.append(" | heap max ").append(Runtime.getRuntime().maxMemory() >> 20).append(" MB");
		sb.append(" | gc ");
		for (GarbageCollectorMXBean gc : ManagementFactory.getGarbageCollectorMXBeans()) {
			sb.append(gc.getName()).append(';');
		}
		sb.append(" | ").append(zone());
		line("-", sb.toString());
		line("-", "MODS " + mods());
		watchGc();
		LogTap.install();
		writer.prune();
	}

	/** A loop to watch (the client's frame): the sampler looks at it from now on. */
	public static LoopWatch loop(String name, String side, long slowMs, long spikeMs, long sampleAfterMs) {
		LoopWatch w = new LoopWatch(name, side, slowMs, spikeMs, sampleAfterMs);
		Sampler.watch(w);
		return w;
	}

	public static String heapLine() {
		return heap();
	}

	public static String gcLine() {
		return gcMinute();
	}

	public static void headerFor(StringBuilder sb, String title) {
		header(sb, title);
	}

	public static void systemBlock(StringBuilder sb) {
		system(sb);
	}

	public static void recentBlock(StringBuilder sb, long ms, int max) {
		recentEvents(sb, ms, max);
	}

	static Path dir() {
		DiagWriter w = writer;
		return w == null ? null : w.dir();
	}

	private static String modVersion(String id) {
		return FabricLoader.getInstance().getModContainer(id).map(m -> m.getMetadata().getVersion().getFriendlyString()).orElse("?");
	}

	/** Every loaded mod but the built-in ones and fabric-api's parts (another mod can be the lag's cause). */
	private static String mods() {
		StringBuilder sb = new StringBuilder();
		for (ModContainer m : FabricLoader.getInstance().getAllMods()) {
			String id = m.getMetadata().getId();
			if (id.startsWith("fabric-") && !id.equals("fabric-api") || id.equals("java") || id.equals("mixinextras") || id.startsWith("org_")) {
				continue;
			}
			sb.append(id).append(' ').append(m.getMetadata().getVersion().getFriendlyString()).append(", ");
		}
		return sb.toString();
	}

	public static String stamp(long millis) {
		return STAMP.format(Instant.ofEpochMilli(millis).atZone(ZoneId.systemDefault()));
	}

	/** "UTC-08:00 (America/Los_Angeles)": the zone this machine's times are in. */
	public static String zone() {
		ZonedDateTime now = ZonedDateTime.now();
		return "UTC" + now.getOffset().getId().replace("Z", "+00:00") + " (" + now.getZone().getId() + ")";
	}

	/** Into the flight recorder only: detail kept in memory for a later report. {@code side}: "S" server, "C" client. */
	public static void event(String side, String text) {
		RECORDER.add(System.currentTimeMillis(), "[" + side + "/" + Thread.currentThread().getName() + "] " + text);
	}

	/** Into today's log and the recorder. */
	public static void line(String side, String text) {
		long now = System.currentTimeMillis();
		RECORDER.add(now, "[" + side + "] " + text);
		DiagWriter w = writer;
		if (w != null) {
			w.line(stamp(now) + " [" + side + "] " + text);
		}
	}

	public static String fileStamp(long millis) {
		return FILE.format(Instant.ofEpochMilli(millis).atZone(ZoneId.systemDefault()));
	}

	/** A whole file in the diagnostics folder (a path in it), queued for the writer; written over if it's there. */
	static void file(String path, String text) {
		DiagWriter w = writer;
		if (w != null) {
			w.report(path, text);
		}
	}

	/** Work for the writer's own thread. */
	static void task(Runnable work) {
		DiagWriter w = writer;
		if (w != null) {
			w.task(work);
		}
	}

	/**
	 * Today's log's last {@code ms} and this side's newest spike, hang and crash reports from them, read from the disk (never on
	 * a game thread): unlike the recorder it outlives a crash, so a report made after restarting still shows it.
	 */
	public static String fromDisk(long ms, String side) {
		Path dir = dir();
		StringBuilder sb = new StringBuilder();
		if (dir == null) {
			return "";
		}
		long from = System.currentTimeMillis() - ms;
		sb.append("\n-- the log's last ").append(ms / 60_000).append(" min --\n");
		try {
			Path log = dir.resolve("diag-" + java.time.LocalDate.now() + ".log");
			if (java.nio.file.Files.exists(log)) {
				String since = stamp(from);
				try (java.io.RandomAccessFile f = new java.io.RandomAccessFile(log.toFile(), "r")) {
					int size = (int) Math.min(512 * 1024, f.length());
					byte[] tail = new byte[size];
					f.seek(f.length() - size);
					f.readFully(tail);
					for (String line : new String(tail, java.nio.charset.StandardCharsets.UTF_8).split("\\R")) {
						if (line.compareTo(since) >= 0 && line.startsWith("20")) {
							sb.append("  ").append(line).append('\n');
						}
					}
				}
			}
			String end = side.equals("S") ? "-server.txt" : "-client.txt";
			java.util.List<Path> found = new java.util.ArrayList<>();
			try (java.util.stream.Stream<Path> files = java.nio.file.Files.list(dir)) {
				for (Path p : files.toList()) {
					String n = p.getFileName().toString();
					if (n.endsWith(end) && (n.startsWith("spike-") || n.startsWith("hang-") || n.startsWith("crash-"))
						&& java.nio.file.Files.getLastModifiedTime(p).toMillis() >= from) {
						found.add(p);
					}
				}
			}
			// crashes first, then hangs, then spikes; the newest of each
			found.sort(java.util.Comparator.comparingInt((Path p) -> switch (p.getFileName().toString().charAt(0)) {
				case 'c' -> 0;
				case 'h' -> 1;
				default -> 2;
			}).thenComparing(p -> p.getFileName().toString(), java.util.Comparator.reverseOrder()));
			for (Path p : found.subList(0, Math.min(3, found.size()))) {
				String text = java.nio.file.Files.readString(p);
				sb.append("\n\n######## ").append(p.getFileName()).append(" ########\n");
				sb.append(text, 0, Math.min(400_000, text.length())).append('\n');
			}
		} catch (java.io.IOException | RuntimeException e) {
			sb.append("  (couldn't read it: ").append(e).append(")\n");
		}
		return sb.toString();
	}

	private static boolean mayReport() {
		int day = java.time.LocalDate.now().getDayOfYear();
		if (day != reportDay) {
			reportDay = day;
			REPORTS_TODAY.set(0);
		}
		return REPORTS_TODAY.incrementAndGet() <= MAX_REPORTS_A_DAY;
	}

	private static String fileName(String kind, String side) {
		return kind + "-" + FILE.format(ZonedDateTime.now()) + "-" + (side.equals("S") ? "server" : "client") + ".txt";
	}

	/** A report, queued for the writer: its file's name, or null if the day's reports are spent. */
	public static String report(String kind, String side, String text) {
		DiagWriter w = writer;
		if (w == null || !mayReport()) {
			return null;
		}
		String name = fileName(kind, side);
		w.report(name, text);
		line(side, "REPORT " + name);
		return name;
	}

	/** A report written now, on this thread (a crash or hang: the game may not live to let the writer get to it). */
	public static Path reportNow(String kind, String side, String text) {
		DiagWriter w = writer;
		if (w == null) {
			return null;
		}
		String name = fileName(kind, side);
		line(side, "REPORT " + name);
		return w.reportNow(name, text);
	}

	static void header(StringBuilder sb, String title) {
		sb.append("=== Overcraft diagnostics: ").append(title).append(" ===\n");
		sb.append("time ").append(stamp(System.currentTimeMillis())).append(" (").append(zone()).append(")");
		sb.append("  mod ").append(modVersion("overcraft")).append("  thread ").append(Thread.currentThread().getName()).append('\n');
	}

	/** Memory, garbage collection, threads, CPU: one block. */
	static void system(StringBuilder sb) {
		sb.append("\n-- system --\n");
		Runtime rt = Runtime.getRuntime();
		sb.append(String.format(Locale.ROOT, "  heap used %d MB of %d MB committed, %d MB max%n",
			(rt.totalMemory() - rt.freeMemory()) >> 20, rt.totalMemory() >> 20, rt.maxMemory() >> 20));
		MemoryUsage nonHeap = ManagementFactory.getMemoryMXBean().getNonHeapMemoryUsage();
		sb.append("  non-heap used ").append(nonHeap.getUsed() >> 20).append(" MB\n");
		for (GarbageCollectorMXBean gc : ManagementFactory.getGarbageCollectorMXBeans()) {
			sb.append("  gc ").append(gc.getName()).append(": ").append(gc.getCollectionCount()).append(" runs, ")
				.append(gc.getCollectionTime()).append(" ms in all\n");
		}
		sb.append("  threads ").append(ManagementFactory.getThreadMXBean().getThreadCount());
		if (ManagementFactory.getOperatingSystemMXBean() instanceof com.sun.management.OperatingSystemMXBean os) {
			sb.append(String.format(Locale.ROOT, ", cpu: this process %.0f%%, whole machine %.0f%%, machine memory free %d of %d MB",
				os.getProcessCpuLoad() * 100, os.getCpuLoad() * 100, os.getFreeMemorySize() >> 20, os.getTotalMemorySize() >> 20));
		}
		sb.append('\n');
	}

	/** Every thread's stack (for a hang or crash: what else was running, and who holds which lock). */
	static void allThreads(StringBuilder sb) {
		sb.append("\n-- all threads --\n");
		try {
			for (ThreadInfo ti : ManagementFactory.getThreadMXBean().dumpAllThreads(true, true, 48)) {
				sb.append("  \"").append(ti.getThreadName()).append("\" ").append(ti.getThreadState());
				if (ti.getLockName() != null) {
					sb.append(" on ").append(ti.getLockName());
				}
				if (ti.getLockOwnerName() != null) {
					sb.append(" held by \"").append(ti.getLockOwnerName()).append('"');
				}
				sb.append('\n');
				StackTraceElement[] st = ti.getStackTrace();
				for (int i = 0; i < st.length; i++) {
					sb.append("      at ").append(Stacks.frame(st[i])).append('\n');
				}
			}
		} catch (Throwable t) {
			sb.append("  (couldn't dump the threads: ").append(t).append(")\n");
		}
	}

	/** The flight recorder's last {@code ms}, into a report. */
	static void recentEvents(StringBuilder sb, long ms, int max) {
		sb.append("\n-- the last ").append(ms / 1000).append(" s of events (newest last) --\n");
		for (String line : RECORDER.since(System.currentTimeMillis() - ms, max)) {
			sb.append("  ").append(line).append('\n');
		}
	}

	/** The recorder's newest entries as one block, for a crash report's section. */
	public static String recent(long ms, int max) {
		StringBuilder sb = new StringBuilder();
		for (String line : RECORDER.since(System.currentTimeMillis() - ms, max)) {
			sb.append(line).append('\n');
		}
		return sb.toString();
	}

	/** Garbage collection runs, each into the recorder, a long one into the log too (a GC pause is a lag spike of its own). */
	private static void watchGc() {
		for (GarbageCollectorMXBean gc : ManagementFactory.getGarbageCollectorMXBeans()) {
			if (gc instanceof NotificationEmitter emitter) {
				emitter.addNotificationListener((n, h) -> {
					if (!GarbageCollectionNotificationInfo.GARBAGE_COLLECTION_NOTIFICATION.equals(n.getType())) {
						return;
					}
					GarbageCollectionNotificationInfo info = GarbageCollectionNotificationInfo.from((CompositeData) n.getUserData());
					long ms = info.getGcInfo().getDuration();
					long before = 0;
					long after = 0;
					for (MemoryUsage u : info.getGcInfo().getMemoryUsageBeforeGc().values()) {
						before += u.getUsed();
					}
					for (MemoryUsage u : info.getGcInfo().getMemoryUsageAfterGc().values()) {
						after += u.getUsed();
					}
					synchronized (Diag.class) {
						gcCount++;
						gcMillis += ms;
						gcWorst = Math.max(gcWorst, ms);
					}
					String text = "GC " + info.getGcName() + " (" + info.getGcCause() + ") " + ms + " ms, " + (before >> 20) + " -> " + (after >> 20) + " MB";
					// a concurrent collector's cycle runs beside the game: only a pause stops it ("Pauses" in G1's and ZGC's names)
					boolean pause = !info.getGcName().contains("Cycles") && !info.getGcName().contains("Concurrent");
					if (pause && ms >= 100) {
						line("-", text);
					} else {
						event("-", text);
					}
				}, null, null);
			}
		}
	}

	/** The minute's garbage collection, and it's reset: "gc 12x 140 ms (worst 40)". */
	static synchronized String gcMinute() {
		String s = "gc " + gcCount + "x " + gcMillis + " ms (worst " + gcWorst + ")";
		gcCount = 0;
		gcMillis = 0;
		gcWorst = 0;
		return s;
	}

	static String heap() {
		Runtime rt = Runtime.getRuntime();
		return "heap " + ((rt.totalMemory() - rt.freeMemory()) >> 20) + "/" + (rt.maxMemory() >> 20) + " MB";
	}
}
