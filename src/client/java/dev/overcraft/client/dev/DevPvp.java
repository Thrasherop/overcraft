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
	private static volatile boolean recording, aiming, aimHead, aimMob;
	private static volatile String bot = "";
	private static volatile String mode = "stand";
	private static volatile double speed = 5.5;
	private static volatile double lead;
	private static volatile boolean dodging;
	private static Vec3 drawnWas = Vec3.ZERO, drawnStep = Vec3.ZERO;
	private static double drawnAt;
	private static boolean hooked;
	private static long t0;
	private static double homeX, dir = 1;
	private static int turnIn;
	private static boolean aimMiddle;
	private static String mobPart = "";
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
			// "aim on": her middle; "aim middle": where a turret aims (HeroBoxes.middle), her or the nearest mob with "mobmiddle"; "aim head": her drawn head (HeroBoxes); "aim mob": the nearest mob
			case "aim" -> {
				aiming = !a[1].equals("off");
				aimHead = a[1].equals("head");
				aimMiddle = a[1].equals("middle");
				aimMob = a[1].startsWith("mob");
				mobPart = a[1];
			}
			// "lead <m/s>": the aim leads by what's on screen, for a projectile this fast; 0: on it
			case "lead" -> lead = Double.parseDouble(a[1]);
			// "dodge on": the shooter strafes too, 0.7 s each way
			case "ownshots" -> {
				if (a[1].equals("stats")) {
					dev.overcraft.Overcraft.LOG.info("OWNSHOTS {}", dev.overcraft.client.ClientShots.stats());
					break;
				}
				dev.overcraft.client.ClientShots.on = !a[1].equals("off");
				dev.overcraft.client.ClientShots.trace = a[1].equals("trace");
				dev.overcraft.client.ClientShots.clearStats();
			}
			case "dodge" -> {
				dodging = a[1].equals("on");
				strafe(false, false);
			}
			case "interval" -> dev.overcraft.diag.ServerDiag.devPlayerInterval = Integer.parseInt(a[1]);
			// "poses start", then "poses <file>": what every hero in view is drawn as, 25 times a second (tools/hero_boxes.py)
			case "poses" -> {
				if (a[1].equals("start")) {
					POSES.clear();
					LAST_POSE.clear();
					dev.overcraft.client.model.HeroModelRenderer.DEV_POSES = DevPvp::posed;
				} else {
					dev.overcraft.client.model.HeroModelRenderer.DEV_POSES = null;
					try (var file = new java.io.DataOutputStream(new java.io.BufferedOutputStream(Files.newOutputStream(Path.of(a[1]))))) {
						for (Posed p : POSES) {
							file.writeUTF(p.model);
							file.writeFloat(p.scale);
							file.writeInt(p.skin.length);
							for (float f : p.skin) {
								file.writeFloat(f);
							}
						}
					}
					out.addProperty("poses", POSES.size());
					POSES.clear();
				}
			}
			// "all <stand|ahead|back|left|right|crouch|air> [m/s]": every bot named B_... at once, each along its own facing
			case "all" -> {
				allSpeed = a.length > 2 ? Double.parseDouble(a[2]) : 5.5;
				allTick = 0;
				all = a[1];
			}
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

	private record Posed(String model, float scale, float[] skin) {
	}

	private static final List<Posed> POSES = new java.util.ArrayList<>();
	private static final java.util.Map<Integer, Float> LAST_POSE = new java.util.HashMap<>();
	private static volatile String all = "";
	private static volatile double allSpeed;
	private static int allTick;

	private static void posed(dev.overcraft.client.model.HeroModelRenderer.DevPose pose) {
		if (!(pose.entity() instanceof Player p) || p == Minecraft.getInstance().player || pose.now() - LAST_POSE.getOrDefault(p.getId(), -1F) < 0.04) {
			return;
		}
		LAST_POSE.put(p.getId(), pose.now());
		String hero = p.getAttached(HeroManager.HERO);
		float[] skin = new float[pose.skin().length * 16];
		for (int i = 0; i < pose.skin().length; i++) {
			pose.skin()[i].get(skin, i * 16);
		}
		POSES.add(new Posed(dev.overcraft.dva.Dva.pilotBody(p) ? "dva_pilot" : hero, pose.scale(), skin));
	}

	private static void moveAll(net.minecraft.server.MinecraftServer server) {
		if (all.isEmpty()) {
			return;
		}
		allTick++;
		for (ServerPlayer b : server.getPlayerList().getPlayers()) {
			if (!b.getGameProfile().name().startsWith("B_")) {
				continue;
			}
			b.setShiftKeyDown(all.equals("crouch"));
			double yaw = Math.toRadians(b.getYHeadRot() + switch (all) {
				case "back" -> 180;
				case "left" -> -90;
				case "right" -> 90;
				default -> 0;
			});
			boolean moves = List.of("ahead", "back", "left", "right").contains(all);
			Vec3 step = moves ? new Vec3(-Math.sin(yaw), 0, Math.cos(yaw)).scale(allSpeed / 20) : Vec3.ZERO;
			double y = b.getY();
			if (all.equals("air")) {
				// a jump over and over, a metre off the ground so it never lands
				double t = (allTick % 16) / 20.0;
				y = -59 + Math.max(0, 7.0 * t - 8.75 * t * t);
				b.setDeltaMovement(Vec3.ZERO);
			}
			b.snapTo(b.getX() + step.x, y, b.getZ() + step.z, b.getYRot(), b.getXRot());
			b.setKnownMovement(step);
			b.setOnGround(!all.equals("air"));
		}
	}

	/** By the keys themselves, A and D: hero mode has its own mappings on them. */
	private static void strafe(boolean left, boolean right) {
		net.minecraft.client.KeyMapping.set(com.mojang.blaze3d.platform.InputConstants.getKey("key.keyboard.a"), left);
		net.minecraft.client.KeyMapping.set(com.mojang.blaze3d.platform.InputConstants.getKey("key.keyboard.d"), right);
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
			moveAll(server);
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
			b.setKnownMovement(new Vec3(dir * speed / 20, 0, 0));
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
		ServerLivingEntityEvents.ALLOW_DEATH.register((e, source, amount) -> {
			if (!(e instanceof ServerPlayer p) || !p.getGameProfile().name().equals(bot)) {
				return true;
			}
			log("KILL %.2f", amount);
			p.setHealth(p.getMaxHealth());
			return false;
		});
		ServerLivingEntityEvents.AFTER_DAMAGE.register((e, source, base, taken, blocked) -> {
			if (e instanceof ServerPlayer p && p.getGameProfile().name().equals(bot) || aimMob && source.getEntity() instanceof ServerPlayer) {
				log("HIT %.2f", taken);
			}
		});
		ClientTickEvents.START_CLIENT_TICK.register(mc -> {
			log("CT");
			if (dodging && mc.level != null) {
				boolean left = mc.level.getGameTime() / 14 % 2 == 0;
				strafe(left, !left);
			}
		});
		LevelRenderEvents.COLLECT_SUBMITS.register(context -> {
			Minecraft mc = Minecraft.getInstance();
			if (mc.player == null || mc.level == null || !recording && !aiming) {
				return;
			}
			float partial = mc.getDeltaTracker().getGameTimeDeltaPartialTick(true);
			if (aimMob) {
				net.minecraft.world.entity.Mob near = null;
				for (net.minecraft.world.entity.Entity e : mc.level.entitiesForRendering()) {
					if (e instanceof net.minecraft.world.entity.Mob m && m.isAlive() && (near == null || m.distanceToSqr(mc.player) < near.distanceToSqr(mc.player))) {
						near = m;
					}
				}
				if (near != null) {
					Vec3 to = near.getPosition(partial).add(0, near.getBbHeight() * 0.6, 0).subtract(mc.player.getEyePosition(partial));
					var real = mc.getSingleplayerServer().getLevel(mc.level.dimension()).getEntity(near.getId());
					dev.overcraft.hero.HeroBoxes.Shape shape = real == null ? null : dev.overcraft.hero.HeroBoxes.of(real);
					if (mobPart.equals("mobmiddle") && real != null) {
						to = dev.overcraft.hero.HeroBoxes.middle(real).subtract(mc.player.getEyePosition(partial));
					} else if (mobPart.equals("mobhead") && shape != null && shape.head() != null) {
						to = real.position().add(dev.overcraft.hero.HeroBoxes.turn(shape.head().getCenter(), dev.overcraft.hero.HeroBoxes.yaw(real))).subtract(mc.player.getEyePosition(partial));
					}
					mc.player.setYRot((float) Math.toDegrees(Math.atan2(-to.x, to.z)));
					mc.player.setXRot((float) -Math.toDegrees(Math.atan2(to.y, to.horizontalDistance())));
				}
				return;
			}
			for (Player p : mc.level.players()) {
				if (!p.getGameProfile().name().equals(bot)) {
					continue;
				}
				Vec3 at = p.getPosition(partial), eye = mc.player.getEyePosition(partial);
				if (aiming) {
					Vec3 to = at.add(0, 1.0, 0).subtract(eye);
					ServerPlayer real = aimHead ? mc.getSingleplayerServer().getPlayerList().getPlayerByName(bot) : null;
					dev.overcraft.hero.HeroBoxes.Shape shape = real == null ? null : dev.overcraft.hero.HeroBoxes.of(real);
					if (shape != null && shape.head() != null) {
						to = at.add(dev.overcraft.hero.HeroBoxes.turn(shape.head().getCenter(), p.getYHeadRot())).subtract(eye);
					}
					if (aimMiddle && mc.getSingleplayerServer().getPlayerList().getPlayerByName(bot) != null) {
						to = dev.overcraft.hero.HeroBoxes.middle(mc.getSingleplayerServer().getPlayerList().getPlayerByName(bot)).subtract(eye);
					}
					if (lead > 0) {
						// its speed as drawn, smoothed a little, as an eye does
						double t = System.nanoTime() / 1e9;
						if (t > drawnAt && t - drawnAt < 0.2) {
							drawnStep = drawnStep.lerp(at.subtract(drawnWas).scale(1 / (t - drawnAt)), 0.25);
						}
						drawnWas = at;
						drawnAt = t;
						to = to.add(drawnStep.scale(to.length() / lead));
					}
					mc.player.setYRot((float) Math.toDegrees(Math.atan2(-to.x, to.z)));
					mc.player.setXRot((float) -Math.toDegrees(Math.atan2(to.y, to.horizontalDistance())));
				}
				log("F %.4f %.4f %.4f %.4f %.4f %.4f %.3f %.3f", at.x, at.y, at.z, eye.x, eye.y, eye.z, mc.player.getYRot(), mc.player.getXRot());
			}
		});
	}
}
