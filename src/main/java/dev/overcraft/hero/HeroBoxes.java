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
	private static final int RUN_KEPT = 3;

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

	/** {@code entity}'s body as drawn, or null: not a hero, or one whose body is Minecraft's box now. Anything lying (slept, knocked down: Held, #203) has one. */
	public static @Nullable Shape of(Entity entity) {
		if (devOff || !(entity instanceof LivingEntity living) || living.isSleeping() || living.isPassenger()) {
			return null;
		}
		if (Held.lying(living)) {
			return lain(living);
		}
		if (Boolean.TRUE.equals(living.getAttached(HeroManager.ASLEEP)) && Held.of(living) == null) {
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
		Vec3 moved = run(living);
		if (pose == Pose.CROUCHING) {
			return stances.getOrDefault("crouch", stand);
		}
		if (!living.onGround() && stances.containsKey("air")) {
			return stances.get("air");
		}
		if (moved == null) {
			return stand;
		}
		// the run leans its own way ahead, back and to each side
		Vec3 way = turn(moved, -living.getYHeadRot());
		String run = Math.abs(way.z) >= Math.abs(way.x) ? way.z > 0 ? "ahead" : "back" : way.x > 0 ? "left" : "right";
		return stances.getOrDefault(run, stand);
	}

	/** Its body lying: a hero's own, anything else's by its size (Held.shape). */
	private static Shape lain(LivingEntity e) {
		String model = model(e);
		Shape down = model == null || !Table.SHAPES.containsKey(model) ? null : Table.SHAPES.get(model).get("down");
		return down != null ? down : Held.shape(e);
	}

	/** How high it reaches above its feet at {@code now} (game time, a fraction for a frame): less, lying (#203). */
	public static double top(LivingEntity e, double now) {
		Held held = Held.of(e);
		double over = held == null ? 0 : held.over(now);
		return over <= 0 ? e.getBbHeight()
			: net.minecraft.util.Mth.lerp(over, e.getBbHeight(), lain(e).body().stream().mapToDouble(b -> b.maxY).max().orElse(e.getBbHeight()));
	}

	/**
	 * Where something that aims by itself aims on it: the middle of its box, or lying (#203) of the biggest part of its body. At a standing
	 * height a turret's shots passed over it.
	 */
	public static Vec3 middle(Entity e) {
		return up(e, 0.5);
	}

	/** The same {@code share} of its height up, standing. */
	public static Vec3 up(Entity e, double share) {
		if (!(e instanceof LivingEntity living) || !Held.lying(living)) {
			return e.position().add(0, e.getBbHeight() * share, 0);
		}
		AABB biggest = null;
		for (AABB b : lain(living).body()) {
			biggest = biggest == null || b.getXsize() * b.getYsize() * b.getZsize() > biggest.getXsize() * biggest.getYsize() * biggest.getZsize() ? b : biggest;
		}
		return biggest == null ? e.position() : world(e, biggest.getCenter());
	}

	private record Ran(Vec3 step, int tick) {
	}

	private static final Map<LivingEntity, Ran> RAN = java.util.Collections.synchronizedMap(new java.util.WeakHashMap<>());

	/**
	 * This tick's run, or null: standing. Called each tick for players too (HeroManager.tick). The server knows a player's step by their
	 * packets, and one that comes a tick late reads as standing still: their body snapped upright and back, Ana's head 0.4 m (found
	 * 2026-12-11), so a run lasts RUN_KEPT ticks past its last step.
	 */
	static @Nullable Vec3 run(LivingEntity e) {
		Vec3 moved = e instanceof net.minecraft.server.level.ServerPlayer p ? p.getKnownMovement() : e.position().subtract(e.xo, e.yo, e.zo);
		if (moved.horizontalDistance() > RUNNING) {
			RAN.put(e, new Ran(moved, e.tickCount));
			return moved;
		}
		Ran last = RAN.get(e);
		return last != null && e.tickCount - last.tick >= 0 && e.tickCount - last.tick <= RUN_KEPT ? last.step : null;
	}

	private static @Nullable String model(LivingEntity e) {
		if (e instanceof EnemyHeroEntity enemy) {
			return dev.overcraft.dva.Dva.pilot(enemy) ? "dva_pilot" : enemy.hero().id;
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

	/** Which way its body is turned: a hero's as they look, a lying mob's own (its head may be turned: LivingEntityRenderer draws the rest by this). */
	public static float yaw(Entity e) {
		return e instanceof LivingEntity living && model(living) == null ? living.yBodyRot : e.getYHeadRot();
	}

	/** A point in the world in {@code e}'s model's frame. */
	static Vec3 local(Entity e, Vec3 p) {
		return turn(p.subtract(origin(e)), -yaw(e));
	}

	static Vec3 world(Entity e, Vec3 p) {
		return turn(p, yaw(e)).add(origin(e));
	}

	/** Where its model's feet are: its place, or under it where it's drawn lower (Jetpack Cat's: HeroBody.drawDrop). */
	private static Vec3 origin(Entity e) {
		double drop = HeroBody.drawDrop(e);
		return drop == 0 ? e.position() : e.position().subtract(0, drop, 0);
	}

	/** Ahead (0, 0, 1) goes to (-sin, 0, cos), Minecraft's yaw; the hero's left (1, 0, 0) to (cos, 0, sin). */
	public static Vec3 turn(Vec3 p, float yaw) {
		double r = Math.toRadians(yaw), cos = Math.cos(r), sin = Math.sin(r);
		return new Vec3(p.x * cos - p.z * sin, p.y, p.x * sin + p.z * cos);
	}
}
