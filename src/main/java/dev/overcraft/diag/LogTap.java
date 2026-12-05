package dev.overcraft.diag;

import java.util.HashMap;
import java.util.Map;
import org.apache.logging.log4j.Level;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.core.LogEvent;
import org.apache.logging.log4j.core.LoggerContext;
import org.apache.logging.log4j.core.appender.AbstractAppender;
import org.apache.logging.log4j.core.config.Configuration;
import org.apache.logging.log4j.core.config.Property;

/**
 * Copies the game's own log into the diagnostics: every warning and error (any mod's, Minecraft's "Can't keep up!", a "moved too
 * quickly") and everything the mod itself logs, into the flight recorder; warnings and errors into the day's log too, with a
 * repeat of the same message within 10 s counted rather than written again.
 */
final class LogTap extends AbstractAppender {
	private static final long REPEAT_MS = 10_000;
	private final Map<String, long[]> lastSeen = new HashMap<>();
	private final ThreadLocal<Boolean> inside = ThreadLocal.withInitial(() -> false);

	private LogTap() {
		super("OvercraftDiagTap", null, null, true, Property.EMPTY_ARRAY);
	}

	static void install() {
		try {
			if (!(LogManager.getContext(false) instanceof LoggerContext ctx)) {
				return;
			}
			LogTap tap = new LogTap();
			tap.start();
			Configuration cfg = ctx.getConfiguration();
			cfg.addAppender(tap);
			cfg.getRootLogger().addAppender(tap, Level.ALL, null);
			ctx.updateLoggers();
		} catch (Throwable t) {
			Diag.line("-", "LOGTAP couldn't attach to the game's log: " + t);
		}
	}

	@Override
	public void append(LogEvent e) {
		if (inside.get()) {
			return;
		}
		inside.set(true);
		try {
			boolean warn = e.getLevel().isMoreSpecificThan(Level.WARN);
			String logger = e.getLoggerName() == null ? "" : e.getLoggerName();
			boolean ours = logger.equals("Overcraft") || logger.startsWith("dev.overcraft");
			if (!warn && !ours) {
				return;
			}
			String msg = e.getMessage() == null ? "" : e.getMessage().getFormattedMessage();
			if (msg.length() > 600) {
				msg = msg.substring(0, 600) + "...";
			}
			String short_ = logger.substring(logger.lastIndexOf('.') + 1);
			String text = "LOG " + e.getLevel() + " [" + e.getThreadName() + "] " + short_ + ": " + msg;
			Throwable t = e.getThrown();
			if (t != null) {
				StringBuilder sb = new StringBuilder(text).append(" | ").append(t);
				StackTraceElement[] st = t.getStackTrace();
				for (int i = 0; i < Math.min(8, st.length); i++) {
					sb.append(" <- ").append(Stacks.frame(st[i]));
				}
				text = sb.toString();
			}
			// a pack without every sound warns once per missing sound at each start: hundreds of lines, nothing to do with lag
			if (!warn || msg.startsWith("Missing sound for event")) {
				Diag.event("-", text);
				return;
			}
			// the same warning over and over (a "moved too quickly" each tick): written once per 10 s, with the count
			long now = System.currentTimeMillis();
			String key = short_ + ":" + (msg.length() > 60 ? msg.substring(0, 60) : msg);
			long[] seen;
			synchronized (lastSeen) {
				seen = lastSeen.get(key);
				if (seen == null) {
					if (lastSeen.size() > 2000) {
						lastSeen.clear();
					}
					seen = new long[] {0, 0};
					lastSeen.put(key, seen);
				}
				if (now - seen[0] < REPEAT_MS) {
					seen[1]++;
					Diag.event("-", text);
					return;
				}
				if (seen[1] > 0) {
					text += " (and " + seen[1] + " more like it in the last " + (now - seen[0]) / 1000 + " s)";
				}
				seen[0] = now;
				seen[1] = 0;
			}
			Diag.line("-", text);
		} catch (Throwable ignored) {
			// a log line must never fail because of the tap
		} finally {
			inside.set(false);
		}
	}
}
