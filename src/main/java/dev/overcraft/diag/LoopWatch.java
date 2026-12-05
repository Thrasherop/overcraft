package dev.overcraft.diag;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

/**
 * One game loop's clock: the server's tick or the client's frame. The loop marks each unit's start and end; the {@link Sampler}
 * thread looks at a unit still running and, once it has run past {@link #sampleAfterMs}, records where the loop's thread is
 * every 10 ms. A unit that ends past {@link #spikeMs} becomes a spike report with those samples: the "why" of a lag spike,
 * captured while it happened, not guessed afterwards.
 */
public final class LoopWatch {
	final String name;
	final String side;
	/** Past this, a unit is a spike: a line in the log, and a report (rate-limited). */
	final long spikeMs;
	/** Past this, a unit is noted as slow (a line only). */
	final long slowMs;
	/** How far into a unit the sampler starts taking stacks. */
	final long sampleAfterMs;
	volatile Thread thread;
	/** The running unit's start (System.nanoTime), or 0 between units. */
	volatile long startNanos;
	/** Counts units, so the sampler can tell one unit's samples from the next's. */
	volatile long unit;

	/** Stacks taken during the running unit (by the sampler thread): guarded by this. */
	private final List<StackTraceElement[]> samples = new ArrayList<>();
	private long samplesUnit = -1;
	/** Hang reports already written for the running unit (2 s, 15 s, 45 s). */
	int hangReports;
	long hangUnit = -1;

	/** The last 1200 units' lengths (ms): a minute of server ticks. */
	private final float[] recent = new float[1200];
	private int recentNext;
	private int recentCount;
	/** Time spent in each named part of the running unit (nanoseconds): its phases, filled by the hooks. */
	private final Map<String, long[]> phases = new LinkedHashMap<>();
	/** The same, summed over the minute (for the heartbeat). */
	private final Map<String, long[]> minutePhases = new HashMap<>();
	private long lastReport;
	private long biggestUnreported;
	int spikesThisMinute;
	int slowThisMinute;

	LoopWatch(String name, String side, long slowMs, long spikeMs, long sampleAfterMs) {
		this.name = name;
		this.side = side;
		this.slowMs = slowMs;
		this.spikeMs = spikeMs;
		this.sampleAfterMs = sampleAfterMs;
	}

	/** The loop's unit starts (its own thread). */
	public void begin() {
		thread = Thread.currentThread();
		unit++;
		for (long[] p : phases.values()) {
			p[0] = 0;
		}
		startNanos = System.nanoTime();
	}

	/** Adds time to a named part of the running unit (the loop's own thread). */
	public void phase(String name, long nanos) {
		long[] p = phases.get(name);
		if (p == null) {
			p = new long[1];
			phases.put(name, p);
			minutePhases.put(name, new long[1]);
		}
		p[0] += nanos;
		minutePhases.get(name)[0] += nanos;
	}

	/**
	 * The unit ends (its own thread). Returns its length in ms; a spike's report is built here, on the loop's thread, where the
	 * world can be read safely ({@code state} adds what the side knows: players, entities).
	 */
	public float end(Diag.StateSource state) {
		long start = startNanos;
		if (start == 0) {
			return 0;
		}
		long nanos = System.nanoTime() - start;
		startNanos = 0;
		// what no hook measured: the connections, the player list, sending chunks, the vanilla rest
		long accounted = 0;
		for (Map.Entry<String, long[]> e : phases.entrySet()) {
			if (!e.getKey().contains(" > ") && !e.getKey().equals("other")) {
				accounted += e.getValue()[0];
			}
		}
		if (nanos > accounted) {
			phase("other", nanos - accounted);
		}
		float ms = nanos / 1_000_000f;
		recent[recentNext] = ms;
		recentNext = (recentNext + 1) % recent.length;
		recentCount = Math.min(recentCount + 1, recent.length);
		if (ms >= slowMs) {
			List<StackTraceElement[]> taken = takeSamples();
			boolean spike = ms >= spikeMs;
			if (spike) {
				spikesThisMinute++;
			} else {
				slowThisMinute++;
			}
			String where = topPhases(4);
			String hot = spike || !taken.isEmpty() ? Stacks.headline(taken) : "";
			Diag.line(side, (spike ? "SPIKE " : "SLOW ") + name + " " + Math.round(ms) + " ms" + (where.isEmpty() ? "" : " | " + where)
				+ (hot.isEmpty() ? "" : " | " + hot));
			long now = System.currentTimeMillis();
			if (spike) {
				// one report per 30 s per loop: a server stuck at a spike a second writes a report every 30 s, not every second;
				// the line above still records each one, and the next report names the biggest it skipped
				if (now - lastReport >= 30_000) {
					lastReport = now;
					String skipped = biggestUnreported > 0 ? "biggest spike since the last report: " + biggestUnreported + " ms\n" : "";
					biggestUnreported = 0;
					Diag.report("spike", side, report("LAG SPIKE", ms, taken, state, skipped, false));
				} else {
					biggestUnreported = Math.max(biggestUnreported, Math.round(ms));
				}
			}
		} else if (samplesUnit == unit) {
			takeSamples();
		}
		return ms;
	}

	/** Called by the sampler thread: one stack of the running unit. */
	synchronized void sample(long forUnit, StackTraceElement[] stack) {
		if (samplesUnit != forUnit) {
			samples.clear();
			samplesUnit = forUnit;
		}
		if (samples.size() < 3000) {
			samples.add(stack);
		}
	}

	private synchronized List<StackTraceElement[]> takeSamples() {
		if (samplesUnit != unit) {
			return List.of();
		}
		List<StackTraceElement[]> out = new ArrayList<>(samples);
		samples.clear();
		samplesUnit = -1;
		return out;
	}

	synchronized List<StackTraceElement[]> peekSamples() {
		return samplesUnit == unit ? new ArrayList<>(samples) : List.of();
	}

	/** The running unit's slowest parts: "level minecraft:overworld 790 ms, packets 3 ms". */
	String topPhases(int n) {
		List<Map.Entry<String, long[]>> list = new ArrayList<>(phases.entrySet());
		list.removeIf(e -> e.getValue()[0] < 1_000_000);
		list.sort((a, b) -> Long.compare(b.getValue()[0], a.getValue()[0]));
		StringBuilder sb = new StringBuilder();
		for (int i = 0; i < Math.min(n, list.size()); i++) {
			if (i > 0) {
				sb.append(", ");
			}
			sb.append(list.get(i).getKey()).append(' ').append(Math.round(list.get(i).getValue()[0] / 1e6)).append(" ms");
		}
		return sb.toString();
	}

	/** Builds a report of the unit that just ended, or (hang) of one still running, seen from the sampler. */
	String report(String kind, float ms, List<StackTraceElement[]> taken, Diag.StateSource state, String note, boolean running) {
		StringBuilder sb = new StringBuilder(64 * 1024);
		Diag.header(sb, side + " " + kind + ": " + name + (running ? " STILL RUNNING after " : " took ") + Math.round(ms) + " ms");
		sb.append(note);
		sb.append("\n-- where the ").append(name).append(" went --\n");
		List<Map.Entry<String, long[]>> list = new ArrayList<>(phases.entrySet());
		list.sort((a, b) -> Long.compare(b.getValue()[0], a.getValue()[0]));
		for (Map.Entry<String, long[]> e : list) {
			if (e.getValue()[0] >= 100_000) {
				sb.append(String.format(Locale.ROOT, "  %8.1f ms  %s%n", e.getValue()[0] / 1e6, e.getKey()));
			}
		}
		if (running) {
			sb.append("  (the parts finished so far; the rest is in the stacks below)\n");
		}
		sb.append("\n-- the ").append(name).append(" thread's stacks, every 10 ms from ").append(sampleAfterMs).append(" ms in --\n");
		Stacks.summarize(sb, taken);
		sb.append("\n-- recent ").append(name).append("s (ms, oldest first) --\n");
		recentTo(sb, 200);
		if (state != null) {
			sb.append("\n-- state --\n");
			try {
				state.describe(sb);
			} catch (Throwable t) {
				sb.append("  (couldn't read the state: ").append(t).append(")\n");
			}
		}
		Diag.system(sb);
		if (running) {
			Diag.allThreads(sb);
		}
		Diag.recentEvents(sb, 60_000, 3000);
		return sb.toString();
	}

	void recentTo(StringBuilder sb, int n) {
		int count = Math.min(n, recentCount);
		for (int i = 0; i < count; i++) {
			int idx = Math.floorMod(recentNext - count + i, recent.length);
			sb.append(Math.round(recent[idx]));
			sb.append(i % 25 == 24 ? "\n" : " ");
		}
		sb.append('\n');
	}

	public String minuteSummary() {
		return minute();
	}

	public String minuteParts(int n) {
		return minutePhases(n);
	}

	public void recentFrames(StringBuilder sb, int n) {
		recentTo(sb, n);
	}

	/** The minute's figures, and the minute is reset: "mspt avg 12.3 p95 30 max 210 over 1200 ticks, 2 spikes". */
	String minute() {
		int count = recentCount;
		float[] copy = new float[count];
		for (int i = 0; i < count; i++) {
			copy[i] = recent[Math.floorMod(recentNext - count + i, recent.length)];
		}
		java.util.Arrays.sort(copy);
		double sum = 0;
		for (float f : copy) {
			sum += f;
		}
		String s = count == 0 ? name + " none" : String.format(Locale.ROOT, "%s ms avg %.1f p50 %.0f p95 %.0f p99 %.0f max %.0f (%d), %d slow, %d spikes",
			name, sum / count, copy[count / 2], copy[(int) (count * 0.95)], copy[Math.min(count - 1, (int) (count * 0.99))], copy[count - 1], count,
			slowThisMinute, spikesThisMinute);
		recentCount = 0;
		spikesThisMinute = 0;
		slowThisMinute = 0;
		return s;
	}

	/** The minute's slowest parts (total ms), and they're reset. */
	String minutePhases(int n) {
		List<Map.Entry<String, long[]>> list = new ArrayList<>(minutePhases.entrySet());
		list.removeIf(e -> e.getKey().contains(" > ") || e.getValue()[0] < 1_000_000);
		list.sort((a, b) -> Long.compare(b.getValue()[0], a.getValue()[0]));
		StringBuilder sb = new StringBuilder();
		for (int i = 0; i < Math.min(n, list.size()); i++) {
			sb.append(i > 0 ? ", " : "").append(list.get(i).getKey()).append(' ').append(Math.round(list.get(i).getValue()[0] / 1e6)).append("ms");
		}
		for (long[] v : minutePhases.values()) {
			v[0] = 0;
		}
		return sb.toString();
	}

	/** The named parts' totals this minute so far, by name (for the heartbeat's mod subsystem figures). */
	Map<String, Long> minutePhaseTotals(String prefix) {
		Map<String, Long> out = new HashMap<>();
		for (Map.Entry<String, long[]> e : minutePhases.entrySet()) {
			if (e.getKey().startsWith(prefix)) {
				out.put(e.getKey(), e.getValue()[0]);
			}
		}
		return out;
	}
}
