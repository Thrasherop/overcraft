package dev.overcraft.diag;

import java.util.List;
import java.util.concurrent.CopyOnWriteArrayList;

/**
 * One background thread that watches the game's loops. Between slow units it only reads two numbers every 10 ms; once a unit
 * runs past its {@link LoopWatch#sampleAfterMs}, it takes the loop thread's stack every 10 ms (a stack costs well under a
 * millisecond, and only while the game is already lagging). A unit still running at 2 s, 15 s and 45 s gets a hang report
 * written right then, with every thread's stack: a server the watchdog kills at 60 s still leaves its reason behind.
 */
final class Sampler {
	private static final long[] HANG_REPORTS_MS = {2_000, 15_000, 45_000};
	private static final List<LoopWatch> LOOPS = new CopyOnWriteArrayList<>();
	private static Thread thread;

	private Sampler() {
	}

	static synchronized void watch(LoopWatch loop) {
		if (!LOOPS.contains(loop)) {
			LOOPS.add(loop);
		}
		if (thread == null) {
			thread = new Thread(Sampler::run, "Overcraft-Diag-Sampler");
			thread.setDaemon(true);
			thread.start();
		}
	}

	private static void run() {
		while (true) {
			try {
				Thread.sleep(10);
				long now = System.nanoTime();
				for (LoopWatch loop : LOOPS) {
					look(loop, now);
				}
			} catch (InterruptedException e) {
				return;
			} catch (Throwable t) {
				// never let the watcher die or take anything with it
			}
		}
	}

	private static void look(LoopWatch loop, long now) {
		long start = loop.startNanos;
		Thread t = loop.thread;
		if (start == 0 || t == null) {
			return;
		}
		long unit = loop.unit;
		long ms = (now - start) / 1_000_000;
		if (ms < loop.sampleAfterMs) {
			return;
		}
		StackTraceElement[] stack = t.getStackTrace();
		// the unit may have ended while the stack was taken: then it belongs to nobody
		if (loop.startNanos != start) {
			return;
		}
		loop.sample(unit, stack);
		if (loop.hangUnit != unit) {
			loop.hangUnit = unit;
			loop.hangReports = 0;
		}
		if (loop.hangReports < HANG_REPORTS_MS.length && ms >= HANG_REPORTS_MS[loop.hangReports]) {
			loop.hangReports++;
			Diag.line(loop.side, "HANG " + loop.name + " still running after " + ms + " ms | " + Stacks.headline(loop.peekSamples()));
			// written now, not queued: the watchdog may halt the game before the writer thread gets to it
			String text;
			try {
				text = loop.report("HANG", ms, loop.peekSamples(), null, "the " + loop.name + " is still running: this report was written by the sampler while it hung\n", true);
			} catch (Throwable e) {
				text = "hang report failed: " + e;
			}
			Diag.reportNow("hang", loop.side, text);
		}
	}
}
