package dev.overcraft.diag;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;

/**
 * Turns a slow unit's stack samples into what a reader needs: which method the thread sat in (self), which methods were on
 * the stack most (inclusive: the call that led there), how much of it was the mod's own code, and the distinct stacks with
 * their counts. Each sample is 10 ms, so a count is roughly a time.
 */
final class Stacks {
	private static final int DEPTH = 40;

	private Stacks() {
	}

	static String frame(StackTraceElement e) {
		String c = e.getClassName();
		return c + "." + e.getMethodName() + (e.getLineNumber() > 0 ? ":" + e.getLineNumber() : "");
	}

	private static String method(StackTraceElement e) {
		return e.getClassName() + "." + e.getMethodName();
	}

	/** The mod's frame nearest the top, if any: whose code the thread was in, or called into the slow part. */
	private static String firstMod(StackTraceElement[] s) {
		for (StackTraceElement e : s) {
			if (e.getClassName().startsWith("dev.overcraft.") && !e.getClassName().startsWith("dev.overcraft.diag.")) {
				return method(e);
			}
		}
		return null;
	}

	/** One line for the log: "samples 61, top self: X 40%, in mod code 70% (mostly Y)". */
	static String headline(List<StackTraceElement[]> samples) {
		if (samples.isEmpty()) {
			return "";
		}
		Map<String, Integer> self = new HashMap<>();
		Map<String, Integer> mod = new HashMap<>();
		int inMod = 0;
		for (StackTraceElement[] s : samples) {
			if (s.length > 0) {
				self.merge(method(s[0]), 1, Integer::sum);
			}
			String m = firstMod(s);
			if (m != null) {
				inMod++;
				mod.merge(m, 1, Integer::sum);
			}
		}
		String top = best(self);
		StringBuilder sb = new StringBuilder();
		sb.append(samples.size()).append(" samples, mostly in ").append(top).append(' ').append(pct(self.get(top), samples.size()));
		if (inMod > 0) {
			String m = best(mod);
			sb.append(", mod code on the stack ").append(pct(inMod, samples.size())).append(" (").append(m).append(')');
		}
		// the caller that says the most: the deepest frame on every sample's stack below the generic loop (e.g. a level tick,
		// an autosave, a packet), found as the most common non-top frame
		return sb.toString();
	}

	private static String pct(Integer n, int of) {
		return Math.round(100.0 * (n == null ? 0 : n) / of) + "%";
	}

	private static String best(Map<String, Integer> m) {
		String best = null;
		int n = -1;
		for (Map.Entry<String, Integer> e : m.entrySet()) {
			if (e.getValue() > n) {
				n = e.getValue();
				best = e.getKey();
			}
		}
		return best;
	}

	static void summarize(StringBuilder sb, List<StackTraceElement[]> samples) {
		if (samples.isEmpty()) {
			sb.append("  (no samples: the unit ended before the sampler looked, or the sampler couldn't keep up)\n");
			return;
		}
		int total = samples.size();
		Map<String, Integer> self = new HashMap<>();
		Map<String, Integer> inclusive = new HashMap<>();
		Map<String, Integer> mod = new HashMap<>();
		Map<String, Integer> distinct = new HashMap<>();
		Map<String, StackTraceElement[]> distinctStack = new HashMap<>();
		int inMod = 0;
		for (StackTraceElement[] s : samples) {
			if (s.length == 0) {
				continue;
			}
			self.merge(method(s[0]), 1, Integer::sum);
			Set<String> seen = new LinkedHashSet<>();
			for (StackTraceElement e : s) {
				seen.add(method(e));
			}
			for (String m : seen) {
				inclusive.merge(m, 1, Integer::sum);
			}
			String m = firstMod(s);
			if (m != null) {
				inMod++;
				mod.merge(m, 1, Integer::sum);
			}
			StringBuilder key = new StringBuilder();
			for (int i = 0; i < Math.min(DEPTH, s.length); i++) {
				key.append(frame(s[i])).append('\n');
			}
			String k = key.toString();
			distinct.merge(k, 1, Integer::sum);
			distinctStack.putIfAbsent(k, s);
		}
		sb.append(String.format(Locale.ROOT, "  %d samples (about %d ms); mod code on the stack in %s of them%n", total, total * 10, pct(inMod, total)));
		sb.append("\n  where the thread was (self):\n");
		top(sb, self, total, 15);
		sb.append("\n  on the stack (inclusive: the calls that led there):\n");
		top(sb, inclusive, total, 40);
		if (!mod.isEmpty()) {
			sb.append("\n  the mod's nearest frame:\n");
			top(sb, mod, total, 15);
		}
		sb.append("\n  distinct stacks (top ").append(DEPTH).append(" frames each):\n");
		List<Map.Entry<String, Integer>> list = new ArrayList<>(distinct.entrySet());
		list.sort((a, b) -> b.getValue() - a.getValue());
		for (int i = 0; i < Math.min(8, list.size()); i++) {
			sb.append("  ---- ").append(list.get(i).getValue()).append(" samples (").append(pct(list.get(i).getValue(), total)).append(")\n");
			for (String line : list.get(i).getKey().split("\n")) {
				sb.append("    at ").append(line).append('\n');
			}
		}
	}

	private static void top(StringBuilder sb, Map<String, Integer> m, int total, int n) {
		List<Map.Entry<String, Integer>> list = new ArrayList<>(m.entrySet());
		list.sort((a, b) -> b.getValue() - a.getValue());
		for (int i = 0; i < Math.min(n, list.size()); i++) {
			sb.append(String.format(Locale.ROOT, "  %5d  %4s  %s%n", list.get(i).getValue(), pct(list.get(i).getValue(), total), list.get(i).getKey()));
		}
	}
}
