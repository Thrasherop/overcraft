package dev.overcraft.potg;

import dev.overcraft.Overcraft;
import java.io.IOException;
import java.nio.file.AtomicMoveNotSupportedException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.util.concurrent.ExecutionException;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import net.minecraft.server.MinecraftServer;

/**
 * The mod's own small files beside the world (players.json, the highlight lists, the mobs), written on one thread of their own, in
 * order. On the game's thread a slow disk made players.json alone a 147 ms freeze (the players' server, 2026-12-10, #201). The
 * text is made by the caller, so what's saved is what was true at that moment. A stopping server writes them at once.
 */
final class SmallSaves {
	private static final ExecutorService THREAD = Executors.newSingleThreadExecutor(r -> {
		Thread t = new Thread(r, "Overcraft-Saves");
		t.setDaemon(true);
		return t;
	});

	private SmallSaves() {
	}

	/** Written whole, then moved over the old one (critique 9: a crash mid-write lost the file). */
	static void save(MinecraftServer server, Path file, String text) {
		THREAD.execute(() -> {
			try {
				Files.createDirectories(file.getParent());
				Path tmp = file.resolveSibling(file.getFileName() + ".tmp");
				Files.writeString(tmp, text);
				try {
					Files.move(tmp, file, StandardCopyOption.REPLACE_EXISTING, StandardCopyOption.ATOMIC_MOVE);
				} catch (AtomicMoveNotSupportedException e) {
					Files.move(tmp, file, StandardCopyOption.REPLACE_EXISTING);
				}
			} catch (IOException e) {
				Overcraft.LOG.warn("[POTG] couldn't save {}: {}", file.getFileName(), e.toString());
			}
		});
		if (!server.isRunning()) {
			drain();
		}
	}

	/** Everything asked for is on the disk: before one of the files is read again, and as the server stops. */
	static void drain() {
		try {
			THREAD.submit(() -> { }).get();
		} catch (InterruptedException e) {
			Thread.currentThread().interrupt();
		} catch (ExecutionException e) {
			throw new IllegalStateException(e);
		}
	}
}
