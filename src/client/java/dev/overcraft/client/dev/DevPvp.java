package dev.overcraft.client.dev;

import com.google.gson.JsonObject;
import dev.overcraft.hero.HeroManager;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.rendering.v1.level.LevelRenderEvents;
import net.fabricmc.fabric.api.entity.event.v1.ServerLivingEntityEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.Vec3;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.Locale;
import java.util.Random;

/**
 * Dev only (DevServer's "pvp"): how far what a shooter sees is behind where the server tests the shot. A dev bot (a real ServerPlayer)
 * walks at a hero's speed; every line is on one clock, since the integrated server is in this process: where the server has the bot each
 * tick, where this screen draws it each frame, and the shooter's eye and aim on both sides. "pvp aim on" holds the crosshair on the
 * middle of the drawn bot every frame, so a miss is never the aim's.
 * "pvp walk <bot> <straight|strafe|stand> <m/s>", "pvp aim on|off", "pvp start", "pvp stop <file>", "pvp interval <ticks|0>" (players' update
 * interval; before the bot is added).
 */
final class DevPvp {
	private DevPvp() {
	}

	private static final List<String> LINES = java.util.Collections.synchronizedList(new java.util.ArrayList<>());
	private static volatile boolean recording, aiming;
	private static volatile String bot = "";
	private static volatile String mode = "stand";
	private static volatile double speed = 5.5;
	private static boolean hooked;
	private static long t0;
	private static double homeX, dir = 1;
	private static int turnIn;
	private static int lastAmmo = -1;
	private static final Random RANDOM = new Random(7);

	static void handle(Minecraft mc, String arg, JsonObject out) throws Exception {
		String[] a = arg.split(" ");
		hook();
		switch (a[0]) {
			case "walk" -> {
				bot = a[1];
				ServerPlayer b = mc.getSingleplayerServer().getPlayerList().getPlayerByName(bot);
				homeX = b.getX();
				speed = Double.parseDouble(a[3]);
				mode = a[2];
			}
			case "aim" -> aiming = a[1].equals("on");
			case "interval" -> dev.overcraft.diag.ServerDiag.devPlayerInterval = Integer.parseInt(a[1]);
			case "start" -> {
				LINES.clear();
				t0 = System.nanoTime();
				recording = true;
			}
			case "stop" -> {
				recording = false;
				Files.write(Path.of(a[1]), List.copyOf(LINES));
				out.addProperty("lines", LINES.size());
			}
			default -> out.addProperty("error", "?");
		}
		out.addProperty("ok", true);
	}

	private static void log(String format, Object... args) {
		if (recording) {
			LINES.add(String.format(Locale.ROOT, "%.3f ", (System.nanoTime() - t0) / 1e6) + String.format(Locale.ROOT, format, args));
		}
	}

	private static void hook() {
		if (hooked) {
			return;
		}
		hooked = true;
		// moved before the level ticks, as a client's move packets are handled
		ServerTickEvents.START_SERVER_TICK.register(server -> {
			ServerPlayer b = server.getPlayerList().getPlayerByName(bot);
			if (b == null) {
				return;
			}
			b.setHealth(b.getMaxHealth());
			if (mode.equals("stand")) {
				return;
			}
			if (mode.equals("strafe")) {
				// a person strafing: 0.3 to 0.7 s each way
				if (--turnIn <= 0) {
					turnIn = 6 + RANDOM.nextInt(9);
					dir = Math.abs(b.getX() - homeX) > 3 ? Math.signum(homeX - b.getX()) : -dir;
				}
			} else if (Math.abs(b.getX() - homeX) > 10) {
				dir = Math.signum(homeX - b.getX());
			}
			b.snapTo(b.getX() + dir * speed / 20, b.getY(), b.getZ(), b.getYRot(), b.getXRot());
		});
		ServerTickEvents.END_SERVER_TICK.register(server -> {
			ServerPlayer b = server.getPlayerList().getPlayerByName(bot);
			ServerPlayer me = server.getPlayerList().getPlayers().stream().filter(p -> !p.getGameProfile().name().equals(bot)).findFirst().orElse(null);
			if (b == null || me == null) {
				return;
			}
			Vec3 eye = me.getEyePosition();
			log("S %.4f %.4f %.4f %.4f %.4f %.4f %.3f %.3f", b.getX(), b.getY(), b.getZ(), eye.x, eye.y, eye.z, me.getYRot(), me.getXRot());
			var s = HeroManager.state(me);
			if (s != null) {
				if (lastAmmo >= 0 && s.primaryAmmo < lastAmmo) {
					log("SHOT");
					s.primaryAmmo = 30;
				}
				lastAmmo = s.primaryAmmo;
			}
		});
		ServerLivingEntityEvents.AFTER_DAMAGE.register((e, source, base, taken, blocked) -> {
			if (e instanceof ServerPlayer p && p.getGameProfile().name().equals(bot)) {
				log("HIT %.2f", taken);
			}
		});
		ClientTickEvents.START_CLIENT_TICK.register(mc -> log("CT"));
		LevelRenderEvents.COLLECT_SUBMITS.register(context -> {
			Minecraft mc = Minecraft.getInstance();
			if (mc.player == null || mc.level == null || !recording && !aiming) {
				return;
			}
			float partial = mc.getDeltaTracker().getGameTimeDeltaPartialTick(true);
			for (Player p : mc.level.players()) {
				if (!p.getGameProfile().name().equals(bot)) {
					continue;
				}
				Vec3 at = p.getPosition(partial), eye = mc.player.getEyePosition(partial);
				if (aiming) {
					Vec3 to = at.add(0, 1.0, 0).subtract(eye);
					mc.player.setYRot((float) Math.toDegrees(Math.atan2(-to.x, to.z)));
					mc.player.setXRot((float) -Math.toDegrees(Math.atan2(to.y, to.horizontalDistance())));
				}
				log("F %.4f %.4f %.4f %.4f %.4f %.4f %.3f %.3f", at.x, at.y, at.z, eye.x, eye.y, eye.z, mc.player.getYRot(), mc.player.getXRot());
			}
		});
	}
}
