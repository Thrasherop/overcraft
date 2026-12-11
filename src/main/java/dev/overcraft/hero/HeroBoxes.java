package dev.overcraft.hero;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import dev.overcraft.entity.enemy.EnemyHeroEntity;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Pose;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;

import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

/**
 * A hero's body as shots see it: their own model's, not Minecraft's 0.6 x 1.8 box (owner, 2026-12-10: "especially the hitbox being so
 * bad. The hitbox should be based on the actual hero model, right?"). A fifth to a half of the drawn body was outside that box (a
 * running Ana's head is 0.43 m ahead of it), and up to 60% of the box was air. The shapes are measured from the models
 * (tools/hero_boxes.py, hero_boxes.json): for each stance a stack of boxes 0.2 m tall, as wide and as deep as the body is there, and
 * the head. They turn with the hero's aim, as the model does (HeroAnimator.facing).
 *
 * <p>For shots only (Combat.clipEntity, and the heroes' projectiles through ProjectileUtilHeadsMixin): walking, doors, mobs and
 * Minecraft's own weapons keep Minecraft's box, and so does a hero lying, swimming, riding or out of hero mode.
 */
public final class HeroBoxes {
	/** Dev only (/ocdiagtest heroboxes false): Minecraft's box, to show the difference. */
	public static volatile boolean devOff;

	/** Ours: faster than this along the ground (m a tick) is the run, as drawn. */
	private static final double RUNNING = 0.05;

	/** One stance: the body's boxes and the head's, in the model's frame (metres, feet at 0, x to the hero's left, z ahead). */
	public record Shape(List<AABB> body, @Nullable AABB head) {
	}

	private static final class Table {
		static final Map<String, Map<String, Shape>> SHAPES = load();
	}

	private HeroBoxes() {
	}

	private static Map<String, Map<String, Shape>> load() {
		Map<String, Map<String, Shape>> all = new HashMap<>();
		try (var in = HeroBoxes.class.getResourceAsStream("/overcraft/hero_boxes.json")) {
			if (in == null) {
				return all;
			}
			JsonObject root = JsonParser.parseReader(new InputStreamReader(in, StandardCharsets.UTF_8)).getAsJsonObject();
			for (var hero : root.entrySet()) {
				Map<String, Shape> stances = new HashMap<>();
				for (var stance : hero.getValue().getAsJsonObject().entrySet()) {
					JsonObject o = stance.getValue().getAsJsonObject();
					List<AABB> body = new ArrayList<>();
					for (JsonElement b : o.getAsJsonArray("body")) {
						body.add(box(b.getAsJsonArray()));
					}
					stances.put(stance.getKey(), new Shape(List.copyOf(body), o.has("head") ? box(o.getAsJsonArray("head")) : null));
				}
				all.put(hero.getKey(), stances);
			}
		} catch (Exception e) {
			dev.overcraft.Overcraft.LOG.warn("Couldn't read the heroes' bodies: {}", e.toString());
		}
		return all;
	}

	private static AABB box(JsonArray a) {
		return new AABB(a.get(0).getAsDouble(), a.get(1).getAsDouble(), a.get(2).getAsDouble(), a.get(3).getAsDouble(), a.get(4).getAsDouble(), a.get(5).getAsDouble());
	}

	/** {@code entity}'s body as drawn, or null: not a hero, or one whose body is Minecraft's box now. */
	public static @Nullable Shape of(Entity entity) {
		if (devOff || !(entity instanceof LivingEntity living) || living.isSleeping() || living.isPassenger()
			|| Boolean.TRUE.equals(living.getAttached(HeroManager.ASLEEP))) {
			return null;
		}
		Pose pose = living.getPose();
		if (pose != Pose.STANDING && pose != Pose.CROUCHING) {
			return null;
		}
		String model = model(living);
		Map<String, Shape> stances = model == null ? null : Table.SHAPES.get(model);
		if (stances == null) {
			return null;
		}
		Shape stand = stances.get("stand");
		Vec3 moved = living instanceof Player p ? p.getKnownMovement() : living.position().subtract(living.xo, living.yo, living.zo);
		boolean running = moved.horizontalDistance() > RUNNING;
		if (pose == Pose.CROUCHING) {
			return stances.getOrDefault("crouch", stand);
		}
		if (!living.onGround() && stances.containsKey("air")) {
			return stances.get("air");
		}
		return running ? stances.getOrDefault("run", stand) : stand;
	}

	private static @Nullable String model(LivingEntity e) {
		if (e instanceof EnemyHeroEntity enemy) {
			return enemy.hero().id;
		}
		if (!(e instanceof Player player) || player.isSpectator() || !HeroManager.heroMode(player)) {
			return null;
		}
		String hero = player.getAttached(HeroManager.HERO);
		if (!Hero.DVA.id.equals(hero)) {
			return hero;
		}
		return dev.overcraft.dva.Dva.mechBody(player) ? hero : dev.overcraft.dva.Dva.pilotBody(player) ? "dva_pilot" : null;
	}

	/** Where a shot from {@code from} to {@code to}, {@code radius} thick, first meets this body of {@code e}'s. */
	public static Optional<Vec3> clip(Entity e, Shape shape, double radius, Vec3 from, Vec3 to) {
		Vec3 a = local(e, from), b = local(e, to);
		Vec3 best = null;
		for (AABB box : shape.body) {
			best = nearer(a, best, Combat.clipFrom(box.inflate(radius), a, b));
		}
		if (shape.head != null) {
			best = nearer(a, best, Combat.clipFrom(shape.head.inflate(radius), a, b));
		}
		return best == null ? Optional.empty() : Optional.of(world(e, best));
	}

	private static @Nullable Vec3 nearer(Vec3 from, @Nullable Vec3 best, Optional<Vec3> other) {
		return other.isPresent() && (best == null || other.get().distanceToSqr(from) < best.distanceToSqr(from)) ? other.get() : best;
	}

	/** A point in the world in {@code e}'s model's frame. */
	static Vec3 local(Entity e, Vec3 p) {
		return turn(p.subtract(e.position()), -e.getYHeadRot());
	}

	static Vec3 world(Entity e, Vec3 p) {
		return turn(p, e.getYHeadRot()).add(e.position());
	}

	/** Ahead (0, 0, 1) goes to (-sin, 0, cos), Minecraft's yaw; the hero's left (1, 0, 0) to (cos, 0, sin). */
	static Vec3 turn(Vec3 p, float yaw) {
		double r = Math.toRadians(yaw), cos = Math.cos(r), sin = Math.sin(r);
		return new Vec3(p.x * cos - p.z * sin, p.y, p.x * sin + p.z * cos);
	}
}
