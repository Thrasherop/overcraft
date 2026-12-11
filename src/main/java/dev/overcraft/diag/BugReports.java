package dev.overcraft.diag;

import com.mojang.brigadier.CommandDispatcher;
import com.mojang.brigadier.arguments.StringArgumentType;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.stream.Stream;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;

/**
 * /bugreport (owner, 2026-12-10: "creates a client and server side log, and then presents a book UI to type an explanation";
 * "low friction"). Each report is a folder on the server, {@code logs/overcraft/bugreports/<time>-<player>/}:
 * <ul>
 *   <li>{@code report.txt}: who, where, as which hero, when, and what they wrote;</li>
 *   <li>{@code server.txt}: the server's side, taken the moment they ran the command (not once they've finished typing);</li>
 *   <li>{@code client.txt}: their game's side, taken then too and sent by itself;</li>
 *   <li>{@code screenshot-1.jpg} and on: the ones they picked in the book, if any (#193).</li>
 * </ul>
 * The logs are kept whether or not an explanation ever comes. Server thread only; the files go through DiagWriter's thread.
 */
public final class BugReports {
	public static final int MAX_TEXT = 2000;
	/** Screenshots in one report, and one's bytes. */
	public static final int MAX_SHOTS = 6, MAX_SHOT = 1536 * 1024;
	/** One player's reports at least this far apart. */
	private static final long COOLDOWN = 30_000;
	/** An unfinished report (the book closed by a death, a disconnect or Escape) is picked up again for this long. */
	private static final long RESUME = 5 * 60_000;
	/** The folder's ceiling: past it the oldest reports lose their logs and screenshots, never what the player wrote. */
	private static final long CAP_BYTES = 256L * 1024 * 1024;
	private static final String FOLDER = "bugreports/";

	private static final Map<UUID, Report> LATEST = new HashMap<>();
	private static int nextId = (int) (System.currentTimeMillis() / 1000) & 0xFFFFFF;

	private static final class Report {
		int id;
		long at;
		String folder;
		/** report.txt's first lines: who, where and when, as it was when they ran the command. */
		String about;
		String text;
		boolean cancelled;
		ByteArrayOutputStream log = new ByteArrayOutputStream();
		int nextPiece;
		String logStatus = "on its way (if this still says so, the player left before it arrived)";
		/** Screenshots coming (-1: none yet), come so far, and the one coming now. */
		int shots = -1, shotsDone, shotsSaved, shotPiece;
		ByteArrayOutputStream shot = new ByteArrayOutputStream();
	}

	private BugReports() {
	}

	public static void register(CommandDispatcher<CommandSourceStack> dispatcher) {
		dispatcher.register(Commands.literal("bugreport")
			.executes(c -> run(c.getSource(), null))
			.then(Commands.argument("what happened", StringArgumentType.greedyString())
				.executes(c -> run(c.getSource(), StringArgumentType.getString(c, "what happened")))));
	}

	private static int run(CommandSourceStack source, String text) {
		ServerPlayer p = source.getPlayer();
		if (p == null) {
			source.sendFailure(Component.literal("Only a player can send a bug report."));
			return 0;
		}
		boolean modded = ServerPlayNetworking.canSend(p, BugReportOpenPayload.TYPE);
		if (text == null && !modded) {
			source.sendFailure(Component.literal("Your game doesn't have this version of the mod. Type it after the command: /bugreport what happened"));
			return 0;
		}
		long now = System.currentTimeMillis();
		Report r = LATEST.get(p.getUUID());
		long age = r == null ? Long.MAX_VALUE : now - r.at;
		boolean resume = r != null && r.text == null && age < (r.cancelled ? COOLDOWN : RESUME);
		if (!resume && age < COOLDOWN) {
			source.sendFailure(Component.literal("You sent a bug report a moment ago: wait a few seconds."));
			return 0;
		}
		if (!resume) {
			r = create(p, now, modded);
		}
		r.cancelled = false;
		if (modded) {
			ServerPlayNetworking.send(p, new BugReportOpenPayload(r.id, text == null, !resume));
		}
		if (text != null) {
			finish(p, r, text);
			if (modded) {
				p.sendSystemMessage(Component.literal("To send screenshots too, type /bugreport by itself next time."));
			}
		}
		return 1;
	}

	private static Report create(ServerPlayer p, long now, boolean modded) {
		Report r = new Report();
		r.id = nextId++;
		r.at = now;
		String name = p.getGameProfile().name();
		r.folder = FOLDER + Diag.fileStamp(now) + "-" + name.replaceAll("[^A-Za-z0-9_]", "_") + "/";
		if (!modded) {
			r.logStatus = "none (their game doesn't have this version of the mod)";
		}
		StringBuilder sb = new StringBuilder();
		sb.append("=== Bug report by ").append(name).append(" ===\n");
		sb.append("time    ").append(Diag.stamp(now)).append(" (").append(Diag.zone()).append(")\n");
		ServerDiag.reporter(sb, p);
		r.about = sb.toString();
		LATEST.put(p.getUUID(), r);
		write(r);
		Diag.file(r.folder + "server.txt", ServerDiag.snapshot("S BUG REPORT by " + name, 5 * 60_000));
		Diag.line("S", "BUGREPORT " + name + " started " + r.folder);
		Diag.task(BugReports::prune);
		return r;
	}

	/** The book's Send or Cancel. */
	public static void text(ServerPlayer p, BugReportTextPayload payload) {
		Report r = LATEST.get(p.getUUID());
		if (r == null || r.id != payload.id() || r.text != null) {
			return;
		}
		if (payload.cancelled()) {
			r.cancelled = true;
			write(r);
			return;
		}
		finish(p, r, payload.text());
	}

	private static void finish(ServerPlayer p, Report r, String text) {
		text = text.strip();
		r.text = text.length() > MAX_TEXT ? text.substring(0, MAX_TEXT) : text;
		write(r);
		String line = r.text.replaceAll("\\s+", " ");
		// the console too, so whoever runs the server sees it come in
		dev.overcraft.Overcraft.LOG.info("[bug report] {}: {} ({})", p.getGameProfile().name(), line.isEmpty() ? "(no explanation)" : line, r.folder);
		Diag.line("S", "BUGREPORT " + p.getGameProfile().name() + ": " + (line.isEmpty() ? "(no explanation)" : line));
		p.sendSystemMessage(Component.literal("Bug report sent. Thank you!"));
	}

	/** A piece of a screenshot they picked. Only for their own latest report, once it's sent, in order, and no more than was said. */
	public static void shot(ServerPlayer p, BugReportShotPayload payload) {
		Report r = LATEST.get(p.getUUID());
		if (r == null || r.id != payload.id() || r.text == null) {
			return;
		}
		if (r.shots < 0) {
			r.shots = Math.clamp(payload.shots(), 0, MAX_SHOTS);
			write(r);
		}
		if (r.shotsDone >= r.shots) {
			return;
		}
		if (payload.shot() != r.shotsDone + 1 || payload.index() != r.shotPiece || r.shot.size() + payload.data().length > MAX_SHOT) {
			r.shots = r.shotsDone;
			r.shot.reset();
			write(r);
			return;
		}
		r.shotPiece++;
		r.shot.writeBytes(payload.data());
		if (!payload.last()) {
			return;
		}
		byte[] jpeg = r.shot.toByteArray();
		r.shot.reset();
		r.shotPiece = 0;
		r.shotsDone++;
		// a JPEG or nothing
		if (jpeg.length > 3 && (jpeg[0] & 0xFF) == 0xFF && (jpeg[1] & 0xFF) == 0xD8 && (jpeg[2] & 0xFF) == 0xFF) {
			String path = r.folder + "screenshot-" + ++r.shotsSaved + ".jpg";
			Diag.task(() -> {
				Path dir = Diag.dir();
				if (dir != null) {
					try {
						Files.createDirectories(dir.resolve(path).getParent());
						Files.write(dir.resolve(path), jpeg);
					} catch (IOException e) {
						Diag.line("S", "BUGREPORT couldn't save " + path + ": " + e);
					}
				}
			});
		}
		write(r);
		if (r.shotsDone == r.shots) {
			p.sendSystemMessage(Component.literal(r.shotsSaved == r.shots ? r.shots == 1 ? "Screenshot sent." : "All " + r.shots + " screenshots sent."
				: r.shotsSaved + " of " + r.shots + " screenshots sent: the others couldn't be read."));
			Diag.task(BugReports::prune);
		}
	}

	/** A piece of the player's log. Only for their own latest report, in order, and no more than the ceiling. */
	public static void log(ServerPlayer p, BugReportLogPayload payload) {
		Report r = LATEST.get(p.getUUID());
		if (r == null || r.id != payload.id() || r.log == null) {
			return;
		}
		if (payload.index() != r.nextPiece || r.log.size() + payload.data().length > BugLog.MAX_PACKED) {
			r.log = null;
			r.logStatus = "refused (out of order or too big)";
			write(r);
			return;
		}
		r.nextPiece++;
		r.log.writeBytes(payload.data());
		if (!payload.last()) {
			return;
		}
		byte[] packed = r.log.toByteArray();
		r.log = null;
		r.logStatus = "client.txt";
		write(r);
		String folder = r.folder;
		Diag.task(() -> {
			String text;
			try {
				text = BugLog.unpack(packed, BugLog.MAX_TEXT);
			} catch (IOException e) {
				text = "(couldn't unpack the player's log: " + e + ")\n";
			}
			Diag.file(folder + "client.txt", text);
		});
	}

	private static void write(Report r) {
		String said = r.text == null ? r.cancelled ? "(cancelled: no explanation)" : "(no explanation yet: the book wasn't sent)"
			: r.text.isEmpty() ? "(sent without an explanation)" : r.text;
		Diag.file(r.folder + "report.txt", r.about + "server  server.txt\nclient  " + r.logStatus + "\nscreenshots  " + (r.shots <= 0 ? "none" : r.shotsSaved + " of " + r.shots)
			+ "\n\n-- what happened --\n" + said + "\n");
	}

	/** On the writer's thread. */
	private static void prune() {
		Path dir = Diag.dir();
		if (dir == null || !Files.isDirectory(dir.resolve(FOLDER))) {
			return;
		}
		try (Stream<Path> folders = Files.list(dir.resolve(FOLDER))) {
			// named by their time: sorted is oldest first
			List<Path> logs = new ArrayList<>();
			long total = 0;
			for (Path folder : folders.filter(Files::isDirectory).sorted().toList()) {
				try (Stream<Path> files = Files.list(folder)) {
					for (Path file : files.filter(f -> !f.getFileName().toString().equals("report.txt")).sorted().toList()) {
						logs.add(file);
						total += Files.size(file);
					}
				}
			}
			for (Path file : logs) {
				if (total <= CAP_BYTES) {
					break;
				}
				total -= Files.size(file);
				Files.delete(file);
			}
		} catch (IOException ignored) {
			// next report
		}
	}
}
