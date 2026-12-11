package dev.overcraft.diag;

import dev.overcraft.Overcraft;
import java.lang.management.ManagementFactory;
import java.util.Locale;
import javax.management.ObjectName;
import net.minecraft.server.MinecraftServer;

/**
 * What fills a dedicated server's memory (the players' server ran out of it on 2026-12-10, and nothing in the lag marks could say
 * of what). When the heap is nearly full at the heartbeat, the JVM's own list of everything alive in it goes into a
 * {@code memory-*-server.txt} report, at most every 10 minutes: it costs one full collection (a third of a second on that
 * server, which at that point is doing them constantly anyway).
 */
final class MemoryDiag {
	/** Ours: this full at a heartbeat. */
	private static final double NEARLY_FULL = 0.85;
	private static final long EVERY_MS = 10 * 60_000L;
	private static final int LINES = 60;
	private static long last = Long.MIN_VALUE;

	private MemoryDiag() {
	}

	static void minute(MinecraftServer server) {
		Runtime rt = Runtime.getRuntime();
		long now = System.currentTimeMillis();
		if (server.isDedicatedServer() && rt.totalMemory() - rt.freeMemory() > NEARLY_FULL * rt.maxMemory() && (last == Long.MIN_VALUE || now - last > EVERY_MS)) {
			last = now;
			take();
		}
	}

	/** The list, made on its own thread (the collection still stops the game while it counts). */
	static void take() {
		Thread t = new Thread(() -> {
			try {
				String all = (String) ManagementFactory.getPlatformMBeanServer().invoke(new ObjectName("com.sun.management:type=DiagnosticCommand"),
					"gcClassHistogram", new Object[] {new String[0]}, new String[] {String[].class.getName()});
				long max = Runtime.getRuntime().maxMemory() >> 20;
				String[] lines = all.split("\\R");
				long alive = -1;
				for (int i = lines.length - 1; i >= 0 && alive < 0; i--) {
					String[] p = lines[i].trim().split("\\s+");
					if (p[0].equals("Total")) {
						alive = Long.parseLong(p[2]) >> 20;
					}
				}
				StringBuilder sb = new StringBuilder();
				Diag.headerFor(sb, "what fills the memory: " + alive + " MB in use after a full collection, of " + max + " MB");
				for (int i = 0; i < Math.min(LINES, lines.length); i++) {
					sb.append(lines[i]).append('\n');
				}
				sb.append("\nthe mod's own:\n");
				int ours = 0;
				for (String l : lines) {
					if (l.contains("dev.overcraft") && ours++ < 40) {
						sb.append(l).append('\n');
					}
				}
				String name = Diag.report("memory", "S", sb.toString());
				if (alive > NEARLY_FULL * max) {
					Overcraft.LOG.warn(String.format(Locale.ROOT, "The server's memory is nearly full: %d MB in use of %d MB. Give it more"
						+ " (-Xmx4G in its start command). What fills it: overcraft/%s", alive, max, name));
				}
			} catch (Exception e) {
				Overcraft.LOG.warn("Couldn't list what fills the memory: {}", e.toString());
			}
		}, "Overcraft-Diag-Memory");
		t.setDaemon(true);
		t.start();
	}
}
