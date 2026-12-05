package dev.overcraft.diag;

import java.nio.file.Path;
import net.minecraft.CrashReport;

/**
 * Any crash report Minecraft saves (the server's, the watchdog's, the client's): a crash report of the diagnostics' own is
 * written beside it at once (every thread's stack, the state, the last two minutes of events), and the game's crash report
 * gets a section naming that file with the last events in it, so the one file a player sends already says what led up to it.
 */
public final class CrashDiag {
	private static volatile CrashReport last;

	private CrashDiag() {
	}

	/** CrashReportDiagMixin: before a crash report is saved. */
	public static void saving(CrashReport report) {
		if (report == last) {
			return;
		}
		last = report;
		try {
			String thread = Thread.currentThread().getName();
			String side = thread.startsWith("Server") ? "S" : "C";
			Throwable t = report.getException();
			Diag.line(side, "CRASH " + report.getTitle() + ": " + t + (t != null && t.getStackTrace().length > 0
				? " at " + Stacks.frame(t.getStackTrace()[0]) : ""));
			StringBuilder sb = new StringBuilder(128 * 1024);
			Diag.header(sb, side + " CRASH: " + report.getTitle());
			sb.append("\n-- the exception --\n");
			for (Throwable c = t; c != null; c = c.getCause()) {
				sb.append(c == t ? "  " : "  caused by ").append(c).append('\n');
				for (StackTraceElement e : c.getStackTrace()) {
					sb.append("      at ").append(Stacks.frame(e)).append('\n');
				}
			}
			if (side.equals("S") && ServerDiag.onServerThread()) {
				sb.append("\n-- state --\n");
				try {
					ServerDiag.describe(sb);
				} catch (Throwable e) {
					sb.append("  (couldn't read the state: ").append(e).append(")\n");
				}
				sb.append("\n-- recent ticks (ms) --\n");
				ServerDiag.TICK.recentTo(sb, 200);
			}
			Diag.system(sb);
			Diag.allThreads(sb);
			Diag.recentEvents(sb, 120_000, 6000);
			Path file = Diag.reportNow("crash", side, sb.toString());
			String recent = Diag.recent(30_000, 60);
			report.getSystemReport().setDetail("Overcraft diagnostics",
				(file == null ? "(the diagnostics report couldn't be written)" : "full report: logs/overcraft/" + file.getFileName())
					+ "\nThe last 30 s of events:\n" + recent);
		} catch (Throwable ignored) {
			// a crash report must still be saved, whatever the diagnostics do
		}
	}
}
