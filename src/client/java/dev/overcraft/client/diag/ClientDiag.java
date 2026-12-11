package dev.overcraft.client.diag;

import dev.overcraft.client.ClientHero;
import dev.overcraft.diag.Diag;
import dev.overcraft.diag.LoopWatch;
import dev.overcraft.diag.MarkPayload;
import java.util.Locale;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayConnectionEvents;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.PlayerInfo;

/**
 * The client's side of the diagnostics (dev.overcraft.diag.Diag): each frame's clock (a frame past 300 ms is a spike, with the
 * render thread's stacks), a heartbeat line a minute, joins and leaves, and the client's half of a /lagmark. The game's own
 * tick inside a frame is timed apart from the drawing, so a spike says which it was.
 */
public final class ClientDiag {
	public static final LoopWatch FRAME = dev.overcraft.diag.Diag.loop("frame", "C", 100, 300, 120);
	private static long tickStart;
	private static long lastBeat = System.currentTimeMillis();
	private static int frames;

	private ClientDiag() {
	}

	public static void init() {
		ClientTickEvents.START_CLIENT_TICK.register(c -> tickStart = System.nanoTime());
		ClientTickEvents.END_CLIENT_TICK.register(ClientDiag::tickEnd);
		ClientPlayConnectionEvents.JOIN.register((listener, sender, client) -> Diag.line("C", "CONNECTED to "
			+ (client.isLocalServer() ? "this game's own world" : "a server") + " as " + client.getUser().getName()));
		ClientPlayConnectionEvents.DISCONNECT.register((listener, client) -> Diag.line("C", "DISCONNECTED"));
		ClientPlayNetworking.registerGlobalReceiver(MarkPayload.TYPE, (payload, context) -> mark(payload.note()));
		ClientBugReport.init();
	}

	/**
	 * Only frames in a world: the title screen's and a launch's frames compile shaders and load the pack, seconds each, at every
	 * start (found testing, 2026-12-05: four hang reports a launch); a world's join is still in a world.
	 */
	public static void frameBegin() {
		if (Minecraft.getInstance().level != null) {
			FRAME.begin();
		}
	}

	public static void frameEnd() {
		frames++;
		FRAME.end(ClientDiag::describe);
	}

	private static void tickEnd(Minecraft mc) {
		if (tickStart != 0) {
			FRAME.phase("game tick", System.nanoTime() - tickStart);
			tickStart = 0;
		}
		long now = System.currentTimeMillis();
		if (now - lastBeat >= 60_000) {
			double secs = (now - lastBeat) / 1000.0;
			lastBeat = now;
			StringBuilder sb = new StringBuilder("HB ");
			sb.append(FRAME.minuteSummary());
			sb.append(String.format(Locale.ROOT, " | fps %.0f", frames / secs));
			frames = 0;
			sb.append(" | ").append(Diag.heapLine()).append(", ").append(Diag.gcLine());
			sb.append(" | slowest parts: ").append(FRAME.minuteParts(4));
			state(mc, sb);
			Diag.line("C", sb.toString());
		}
	}

	private static void state(Minecraft mc, StringBuilder sb) {
		sb.append(" | screen ").append(mc.gui.screen() == null ? "none" : mc.gui.screen().getClass().getSimpleName());
		if (mc.level == null || mc.player == null) {
			sb.append(" | not in a world");
			return;
		}
		PlayerInfo info = mc.getConnection() == null ? null : mc.getConnection().getPlayerInfo(mc.player.getUUID());
		sb.append(" | ").append(mc.isLocalServer() ? "own world" : "server").append(", ping ").append(info == null ? "?" : info.getLatency())
			.append(" ms | ").append(mc.level.dimension().identifier().getPath()).append(' ').append(mc.player.blockPosition().toShortString())
			.append(" | ").append(mc.level.getEntityCount()).append(" entities");
		var hero = ClientHero.hero();
		sb.append(" | hero ").append(hero == null ? "none" : hero.displayName);
	}

	private static void describe(StringBuilder sb) {
		Minecraft mc = Minecraft.getInstance();
		sb.append("  fps ").append(mc.getFps());
		state(mc, sb);
		sb.append('\n');
	}

	/** The server's /lagmark reached this player: their game writes its side of the same moment. */
	private static void mark(String note) {
		Diag.report("mark", "C", snapshot("C MARK" + (note.isEmpty() ? "" : ": " + note), 120_000));
	}

	/** This game as it is now: recent frames, the state, and the last {@code ms} of events. */
	static String snapshot(String title, long ms) {
		StringBuilder sb = new StringBuilder(64 * 1024);
		Diag.headerFor(sb, title);
		sb.append("\n-- recent frames (ms, oldest first) --\n");
		FRAME.recentFrames(sb, 600);
		sb.append("\n-- state --\n");
		describe(sb);
		Diag.systemBlock(sb);
		Diag.recentBlock(sb, ms, 6000);
		return sb.toString();
	}
}
