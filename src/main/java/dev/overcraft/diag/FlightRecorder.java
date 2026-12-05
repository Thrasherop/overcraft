package dev.overcraft.diag;

import java.util.ArrayList;
import java.util.List;

/**
 * The last few minutes of everything, in memory only: each ability press, packet burst, warning and state change. Nothing here
 * reaches the disk unless a spike, crash or mark asks for it ({@link Diag#recent}), so it can be as detailed as it likes.
 * A fixed ring: the oldest entries are overwritten, so it never grows.
 */
final class FlightRecorder {
	/** Entries kept: at the busiest few hundred a second, that is a minute or more; on a quiet server, much longer. */
	private static final int SIZE = 16_384;
	/** Past this many a second (something spamming), the rest of that second are counted, not kept. */
	private static final int PER_SECOND = 1_500;

	private final long[] times = new long[SIZE];
	private final String[] lines = new String[SIZE];
	private long next;
	private long second;
	private int thisSecond;
	private int droppedThisSecond;

	synchronized void add(long millis, String line) {
		long s = millis / 1000;
		if (s != second) {
			if (droppedThisSecond > 0) {
				put(second * 1000 + 999, "RECORDER " + droppedThisSecond + " more entries that second, not kept (over " + PER_SECOND + "/s)");
			}
			second = s;
			thisSecond = 0;
			droppedThisSecond = 0;
		}
		if (++thisSecond > PER_SECOND) {
			droppedThisSecond++;
			return;
		}
		put(millis, line);
	}

	private void put(long millis, String line) {
		int i = (int) (next % SIZE);
		times[i] = millis;
		lines[i] = line;
		next++;
	}

	/** Entries since {@code fromMillis}, oldest first, each led by its time; at most {@code max} (the newest). */
	synchronized List<String> since(long fromMillis, int max) {
		List<String> out = new ArrayList<>();
		long first = Math.max(0, next - SIZE);
		for (long n = Math.max(first, next - max); n < next; n++) {
			int i = (int) (n % SIZE);
			if (times[i] >= fromMillis) {
				out.add(Diag.stamp(times[i]) + " " + lines[i]);
			}
		}
		return out;
	}
}
