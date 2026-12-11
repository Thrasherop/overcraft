package dev.overcraft.diag;

import net.minecraft.server.MinecraftServer;

/** Dev only (/ocdiagtest stoprace, stopguard): makes the race that hung /stop (ServerTaskThreadMixin, #195) happen on purpose. */
public final class StopRace {
	/** The old behaviour: a task on another thread counts itself in the server thread's count. */
	public static volatile boolean guardOff;
	/** The next stop has this many threads handing the server empty tasks for its first two seconds. */
	public static volatile int threads;

	private StopRace() {
	}

	static void stopping(MinecraftServer server) {
		for (int i = 0; i < threads; i++) {
			Thread t = new Thread(() -> {
				long end = System.nanoTime() + 2_000_000_000L;
				while (System.nanoTime() < end) {
					server.execute(() -> { });
				}
			}, "Overcraft-StopRace-" + i);
			t.setDaemon(true);
			t.start();
		}
		threads = 0;
	}
}
