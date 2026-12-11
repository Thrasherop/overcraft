package dev.overcraft.diag;

import java.io.BufferedWriter;
import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardOpenOption;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.concurrent.ArrayBlockingQueue;
import java.util.concurrent.BlockingQueue;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicLong;
import java.util.stream.Stream;
import java.util.zip.GZIPOutputStream;

/**
 * Everything the diagnostics put on disk goes through here, on one background thread, so the game's threads never wait on
 * the disk (owner, 2026-12-05: "be careful not to hammer disk too hard").
 * <ul>
 *   <li>{@code diag-<date>.log}: one line per thing worth keeping (a minute's heartbeat, joins, hero picks, deaths, spikes,
 *   warnings). A day's file is gzipped when the next day's starts.</li>
 *   <li>{@code spike-*.txt}, {@code hang-*.txt}, {@code crash-*.txt}, {@code mark-*.txt}: one report per event, written whole.</li>
 * </ul>
 * The folder is held under {@link #CAP_BYTES}: the oldest files go first. Lines are buffered and flushed every two seconds
 * (or at once for a crash), so a quiet game writes a few kilobytes a minute.
 */
public final class DiagWriter {
	/** The whole folder's ceiling: past it the oldest reports and days go. */
	static final long CAP_BYTES = 256L * 1024 * 1024;
	/** Lines waiting for the disk: past this many (the disk stalled) new ones are counted and dropped, never blocking a game thread. */
	private static final int QUEUE = 20_000;

	private final Path dir;
	private final BlockingQueue<Object> queue = new ArrayBlockingQueue<>(QUEUE);
	private final AtomicLong dropped = new AtomicLong();
	private final Thread thread;
	private BufferedWriter out;
	private LocalDate outDate;
	private long lastFlush;
	private long lastPrune;

	/** A whole report, written to its own file. */
	private record Report(String name, String text) {
	}

	DiagWriter(Path dir) {
		this.dir = dir;
		this.thread = new Thread(this::run, "Overcraft-Diag-Writer");
		this.thread.setDaemon(true);
		this.thread.setPriority(Thread.MIN_PRIORITY);
		this.thread.start();
	}

	Path dir() {
		return dir;
	}

	/** A line for today's log (no newline). Never blocks. */
	void line(String line) {
		if (!queue.offer(line)) {
			dropped.incrementAndGet();
		}
	}

	/** A report to its own file in the folder. Never blocks. */
	void report(String name, String text) {
		if (!queue.offer(new Report(name, text))) {
			dropped.incrementAndGet();
		}
	}

	/** Work for the writer's thread (unpacking a player's log, clearing old bug reports). Never blocks. */
	void task(Runnable work) {
		if (!queue.offer(work)) {
			dropped.incrementAndGet();
		}
	}

	/**
	 * A report written now, on the calling thread, with every line still queued: for a crash, where the game may be gone a
	 * moment later. Returns the file's path, or null if it couldn't be written.
	 */
	synchronized Path reportNow(String name, String text) {
		try {
			drain(false);
			flush();
			Files.createDirectories(dir);
			Path file = dir.resolve(name);
			Files.writeString(file, text, StandardCharsets.UTF_8);
			return file;
		} catch (IOException | RuntimeException e) {
			return null;
		}
	}

	private void run() {
		while (true) {
			try {
				Object first = queue.poll(2, TimeUnit.SECONDS);
				synchronized (this) {
					if (first != null) {
						write(first);
					}
					drain(true);
					long now = System.currentTimeMillis();
					if (now - lastFlush >= 2000) {
						flush();
					}
					if (now - lastPrune >= 3_600_000L) {
						lastPrune = now;
						compressOldDays();
						prune();
					}
				}
			} catch (InterruptedException e) {
				return;
			} catch (Throwable t) {
				// the diagnostics must never take the game down: a failed write is dropped
				dropped.incrementAndGet();
			}
		}
	}

	private void drain(boolean bounded) throws IOException {
		Object next;
		int n = 0;
		while ((next = queue.poll()) != null) {
			write(next);
			if (bounded && ++n > 5000) {
				break;
			}
		}
	}

	private void write(Object o) throws IOException {
		if (o instanceof Runnable work) {
			work.run();
			return;
		}
		if (o instanceof Report r) {
			Path file = dir.resolve(r.name());
			Files.createDirectories(file.getParent());
			Files.writeString(file, r.text(), StandardCharsets.UTF_8);
			return;
		}
		BufferedWriter w = today();
		long lost = dropped.getAndSet(0);
		if (lost > 0) {
			w.write(Diag.stamp(System.currentTimeMillis()) + " [-] WRITER dropped " + lost + " lines (the disk fell behind)");
			w.newLine();
		}
		w.write((String) o);
		w.newLine();
	}

	private BufferedWriter today() throws IOException {
		LocalDate date = LocalDate.now();
		if (out == null || !date.equals(outDate)) {
			if (out != null) {
				out.close();
			}
			Files.createDirectories(dir);
			out = Files.newBufferedWriter(dir.resolve("diag-" + date + ".log"), StandardCharsets.UTF_8,
				StandardOpenOption.CREATE, StandardOpenOption.APPEND);
			outDate = date;
			// a new day's file names its time zone, so a timestamp given from it can be matched (Diag.stamp is local time)
			out.write(Diag.stamp(System.currentTimeMillis()) + " [-] FILE times are local, " + Diag.zone());
			out.newLine();
			compressOldDays();
		}
		return out;
	}

	private void flush() throws IOException {
		lastFlush = System.currentTimeMillis();
		if (out != null) {
			out.flush();
		}
	}

	/** Earlier days' logs, gzipped (a day of lines is a few hundred kilobytes; gzipped, a tenth of that). */
	private void compressOldDays() {
		String current = "diag-" + LocalDate.now() + ".log";
		try (Stream<Path> files = Files.list(dir)) {
			for (Path p : files.toList()) {
				String n = p.getFileName().toString();
				if (n.startsWith("diag-") && n.endsWith(".log") && !n.equals(current)) {
					Path gz = p.resolveSibling(n + ".gz");
					try (InputStream in = Files.newInputStream(p); OutputStream o = new GZIPOutputStream(Files.newOutputStream(gz))) {
						in.transferTo(o);
					}
					Files.delete(p);
				}
			}
		} catch (IOException | RuntimeException ignored) {
			// next hour
		}
	}

	/** Holds the folder under its cap: the oldest files go first, never today's log. */
	void prune() {
		String current = "diag-" + LocalDate.now() + ".log";
		try (Stream<Path> files = Files.list(dir)) {
			List<Path> all = new ArrayList<>(files.filter(Files::isRegularFile).toList());
			long total = 0;
			for (Path p : all) {
				total += Files.size(p);
			}
			all.sort(Comparator.comparingLong(p -> {
				try {
					return Files.getLastModifiedTime(p).toMillis();
				} catch (IOException e) {
					return 0L;
				}
			}));
			for (Path p : all) {
				if (total <= CAP_BYTES) {
					break;
				}
				if (p.getFileName().toString().equals(current)) {
					continue;
				}
				long size = Files.size(p);
				Files.delete(p);
				total -= size;
			}
		} catch (IOException | RuntimeException ignored) {
			// next hour
		}
	}
}
