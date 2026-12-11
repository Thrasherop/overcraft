package dev.overcraft.client.diag;

import dev.overcraft.diag.BugLog;
import dev.overcraft.diag.BugReportLogPayload;
import dev.overcraft.diag.BugReportOpenPayload;
import dev.overcraft.diag.BugReportTextPayload;
import dev.overcraft.diag.Diag;
import java.io.IOException;
import java.util.ArrayDeque;
import java.util.Arrays;
import java.util.Queue;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayConnectionEvents;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.minecraft.client.Minecraft;

/**
 * The player's side of /bugreport: their game's log is taken as the command lands, before the book opens, and sent to the server
 * by itself ({@link BugLog#redact}: without their computer's account name or any network address), a piece a tick so it never
 * holds up the game's own packets.
 */
public final class ClientBugReport {
	/** The recorder's last minutes, and the disk's (which outlive a crash and a restart). */
	private static final long EVENTS_MS = 5 * 60_000, DISK_MS = 30 * 60_000;
	private static final Queue<net.minecraft.network.protocol.common.custom.CustomPacketPayload> SENDING = new ArrayDeque<>();
	/** Changes on every disconnect: a log still being packed then is for a server that's gone. */
	private static int session;

	private ClientBugReport() {
	}

	public static void init() {
		ClientPlayNetworking.registerGlobalReceiver(BugReportOpenPayload.TYPE, (payload, context) -> open(context.client(), payload));
		ClientPlayConnectionEvents.DISCONNECT.register((listener, client) -> client.execute(() -> {
			session++;
			SENDING.clear();
		}));
		ClientTickEvents.END_CLIENT_TICK.register(mc -> {
			if (!SENDING.isEmpty() && mc.getConnection() != null) {
				ClientPlayNetworking.send(SENDING.poll());
			}
		});
	}

	private static void open(Minecraft mc, BugReportOpenPayload payload) {
		if (payload.sendLog()) {
			String now = ClientDiag.snapshot("C BUG REPORT", EVENTS_MS);
			int from = session;
			Thread thread = new Thread(() -> pack(mc, payload.id(), now, from), "Overcraft-Bug-Report");
			thread.setDaemon(true);
			thread.setPriority(Thread.MIN_PRIORITY);
			thread.start();
		}
		if (payload.book()) {
			BugShots.begin(mc, payload.sendLog());
			mc.gui.setScreen(new BugReportScreen(payload.id()));
		}
	}

	private static void pack(Minecraft mc, int id, String now, int from) {
		byte[] packed;
		try {
			packed = BugLog.pack(BugLog.redact(now + Diag.fromDisk(DISK_MS, "C")));
			if (packed.length > BugLog.MAX_PACKED) {
				packed = BugLog.pack(BugLog.redact(now.substring(0, Math.min(now.length(), 1_000_000))));
			}
		} catch (IOException e) {
			Diag.line("C", "BUGREPORT couldn't pack the log: " + e);
			return;
		}
		byte[] all = packed;
		mc.execute(() -> {
			if (from != session) {
				return;
			}
			int pieces = Math.ceilDiv(all.length, BugReportLogPayload.PIECE);
			for (int i = 0; i < pieces; i++) {
				int at = i * BugReportLogPayload.PIECE;
				SENDING.add(new BugReportLogPayload(id, i, i == pieces - 1, Arrays.copyOfRange(all, at, Math.min(all.length, at + BugReportLogPayload.PIECE))));
			}
			Diag.line("C", "BUGREPORT sending this game's log: " + all.length / 1024 + " KB in " + pieces + " pieces");
		});
	}

	/** The book's Send or Cancel, with the screenshots picked: packed off the render thread, then sent after the log, a piece a tick. */
	static void sendText(int id, boolean cancelled, String text) {
		Minecraft mc = Minecraft.getInstance();
		java.util.List<BugShots.Shot> shots = cancelled ? java.util.List.of() : BugShots.picked();
		if (mc.getConnection() != null) {
			ClientPlayNetworking.send(new BugReportTextPayload(id, cancelled, text));
			if (!shots.isEmpty()) {
				int from = session;
				Thread thread = new Thread(() -> packShots(mc, id, shots, from), "Overcraft-Bug-Screenshots");
				thread.setDaemon(true);
				thread.setPriority(Thread.MIN_PRIORITY);
				thread.start();
			}
		}
		BugShots.clear(mc);
	}

	private static void packShots(Minecraft mc, int id, java.util.List<BugShots.Shot> shots, int from) {
		for (int n = 0; n < shots.size(); n++) {
			int shot = n + 1;
			byte[] all = BugShots.jpeg(shots.get(n));
			mc.execute(() -> {
				if (from != session) {
					return;
				}
				int pieces = Math.max(1, Math.ceilDiv(all.length, BugReportLogPayload.PIECE));
				for (int i = 0; i < pieces; i++) {
					int at = i * BugReportLogPayload.PIECE;
					SENDING.add(new dev.overcraft.diag.BugReportShotPayload(id, shot, shots.size(), i, i == pieces - 1,
						Arrays.copyOfRange(all, at, Math.min(all.length, at + BugReportLogPayload.PIECE))));
				}
				Diag.line("C", "BUGREPORT sending screenshot " + shot + ": " + all.length / 1024 + " KB");
			});
		}
	}
}
