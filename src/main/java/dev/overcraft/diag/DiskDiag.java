package dev.overcraft.diag;

import dev.overcraft.Overcraft;
import java.util.Locale;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;
import net.minecraft.server.MinecraftServer;

/**
 * The world's writes to the disk (#195, #201). Minecraft's dedicated server opens its region files so that each write waits for
 * the disk to confirm it ({@code sync-chunk-writes}, true by default), two writes a chunk. On a slow disk they pile up in memory
 * behind the game: /stop waits for the whole pile, a chunk the game needs waits behind it, and the heap fills. This counts them,
 * and once the disk can't keep up says so and has RegionFileWaitMixin stop waiting for each chunk. During a stop it says every 5 s
 * what is left. (The stop that never ended wasn't the disk: ServerTaskThreadMixin. These lines told the two apart.)
 */
public final class DiskDiag {
	/** An IOWorker (IOWorkerDiagMixin). */
	public interface Queue {
		int overcraft$waiting();
	}

	/**
	 * Ours: a pile this deep, at this many ms a chunk, is a disk that can't keep up. This PC's USB hard drive
	 * took 2 to 6 ms a chunk with four players jumping around, compressing it included, until minutes of steady writing slowed it.
	 */
	private static final int SLOW_WAITING = 256;
	private static final double SLOW_MS = 20;
	private static final long SAY_EVERY_MS = 5_000;

	private static final Set<Queue> QUEUES = ConcurrentHashMap.newKeySet();
	private static final Object LOCK = new Object();
	private static long minuteChunks, minuteNanos, minuteWorst, allChunks;
	/** The disk can't keep up: chunks are written without waiting for each, until the server stops. */
	private static volatile boolean behind;
	/** The last writes' time each, smoothed (ms), for the waiting kind only. */
	private static double recentMs;
	private static volatile Thread watching;
	private static volatile boolean stopping;
	/** Dev only (/ocdiagtest diskwait true): Minecraft's own way throughout, every chunk confirmed on its own, to show the difference. */
	public static volatile boolean devAlwaysWait;
	/** Dev only (/ocdiagtest slowdisk): each confirmed write takes this much longer, two a chunk, as on a slow disk. */
	public static volatile int devSlowMs;

	private DiskDiag() {
	}

	public static void opened(Queue q) {
		QUEUES.add(q);
	}

	public static void closed(Queue q) {
		QUEUES.remove(q);
	}

	/** Chunks are written without waiting for the disk to confirm each (RegionFileWaitMixin). */
	public static boolean dontWait() {
		return (stopping || behind) && !devAlwaysWait;
	}

	public static boolean stopping() {
		return stopping;
	}

	/** Dev only: on the disk's own thread, {@code waits} confirmations. */
	public static void devSlow(int waits) {
		long ms = (long) devSlowMs * waits;
		if (ms > 0) {
			try {
				Thread.sleep(ms);
			} catch (InterruptedException e) {
				Thread.currentThread().interrupt();
			}
		}
	}

	/** A chunk's data is written (the disk's threads, one per folder). */
	public static void wrote(long nanos, boolean sync) {
		double recent;
		synchronized (LOCK) {
			recent = recentMs += (nanos / 1e6 - recentMs) / 32;
			minuteChunks++;
			minuteNanos += nanos;
			minuteWorst = Math.max(minuteWorst, nanos);
			allChunks++;
		}
		if (sync && !behind && !stopping && !devAlwaysWait && recent >= SLOW_MS) {
			int waiting = waiting();
			if (waiting >= SLOW_WAITING) {
				behind = true;
				String said = String.format(Locale.ROOT, "The disk can't keep up with the world: %d chunks are waiting to be saved, at %.0f ms each."
					+ " From now on they're written without waiting for the disk to confirm every one (each file is confirmed every 30 s"
					+ " instead).%s", waiting, recent, net.fabricmc.loader.api.FabricLoader.getInstance().getEnvironmentType() == net.fabricmc.api.EnvType.SERVER
						? " To have it so from the start, set sync-chunk-writes=false in server.properties." : "");
				Overcraft.LOG.warn(said);
				Diag.line("S", "DISK " + said);
			}
		}
	}

	/** Chunks not on the disk yet. (Read from other threads: a number to show, not to rely on.) */
	static int waiting() {
		int n = 0;
		for (Queue q : QUEUES) {
			n += q.overcraft$waiting();
		}
		return n;
	}

	/** The heartbeat's part, once a minute on the server's thread; also where a disk that can't keep up is noticed. */
	static String minute(MinecraftServer server) {
		long chunks, nanos, worst;
		synchronized (LOCK) {
			chunks = minuteChunks;
			nanos = minuteNanos;
			worst = minuteWorst;
			minuteChunks = minuteNanos = minuteWorst = 0;
		}
		int waiting = waiting();
		double ms = chunks == 0 ? 0 : nanos / 1e6 / chunks;
		return String.format(Locale.ROOT, "disk: %d chunks written, %.1f ms each, worst %.0f, %d waiting%s", chunks, ms, worst / 1e6, waiting, behind ? " (not confirming each)" : "");
	}

	/** SERVER_STOPPING: from here to the end, a line every 5 s on what the save waits for. Silent when it's done sooner. */
	static void stopping(MinecraftServer server) {
		stopping = true;
		Thread main = server.getRunningThread();
		Thread t = new Thread(() -> watch(main), "Overcraft-Diag-Stop");
		t.setDaemon(true);
		watching = t;
		t.start();
	}

	static void stopped() {
		stopping = false;
		Thread t = watching;
		watching = null;
		if (t != null) {
			t.interrupt();
		}
		behind = false;
		synchronized (LOCK) {
			recentMs = 0;
		}
	}

	private static void watch(Thread main) {
		long begun = System.nanoTime();
		long chunksBefore;
		synchronized (LOCK) {
			chunksBefore = allChunks;
		}
		long lastChunks = -1;
		try {
			while (watching == Thread.currentThread()) {
				Thread.sleep(SAY_EVERY_MS);
				double secs = (System.nanoTime() - begun) / 1e9;
				long chunks;
				synchronized (LOCK) {
					chunks = allChunks - chunksBefore;
				}
				int waiting = waiting();
				String line;
				if (chunks > 0 && waiting > 0) {
					line = String.format(Locale.ROOT, "Still saving the world (%.0f s): %d chunks written, %d to go, about %s left. Don't kill the server: those"
						+ " chunks would be lost.", secs, chunks, waiting, time(waiting / (chunks / secs)));
				} else {
					line = String.format(Locale.ROOT, "Still stopping (%.0f s): %d chunks written, %d to go.", secs, chunks, waiting);
				}
				Overcraft.LOG.info(line);
				Diag.line("S", "STOP " + line);
				if (chunks == lastChunks) {
					// nothing moved in 5 s: not the disk's pile, so say where the server is
					StringBuilder sb = new StringBuilder("STOP nothing written in 5 s; the server's thread:");
					for (StackTraceElement e : main.getStackTrace()) {
						sb.append("\n\tat ").append(e);
					}
					Diag.line("S", sb.toString());
				}
				lastChunks = chunks;
			}
		} catch (InterruptedException e) {
			// stopped
		}
	}

	private static String time(double secs) {
		return secs < 90 ? Math.max(1, Math.round(secs)) + " s" : Math.round(secs / 60) + " min";
	}
}
