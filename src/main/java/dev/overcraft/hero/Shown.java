package dev.overcraft.hero;

import dev.overcraft.net.HeroViewPayload;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.boss.enderdragon.EnderDragon;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

import java.util.ArrayList;
import java.util.List;

/**
 * A shot hits what its shooter saw (#194, owner: PvP "just feels very latency bound"). Minecraft's screen draws everyone where the
 * server had them 130 ms earlier, with no ping at all (measured: techniques/minecraft/pvp_latency.md), and a shot used to be tested
 * against where they are now: a perfect aim at a running player hit 3 times in 120.
 *
 * <p>So with each press, and each tick a button is held, a client says what it was drawing (HeroViewPayload), and while that player's
 * weapon, melee or ability runs here ({@link #during}) the creatures they said are put where they were drawn, then put back. Every
 * kind of hit test goes through it at once: hitscan, melee, beams, lock-ons, a mob's drawn head. Nobody else sees them move.
 * Walls, range, sides and cooldowns are still the server's. There is no anticheat (owner, 2026-12-10), so the client is believed,
 * within {@link #MOST_SHIFT}.
 *
 * <p>The price is Overwatch's own: you can be hit for a moment after stepping behind a wall on your own screen.
 */
public final class Shown {
	/** Ours: a creature drawn further than this from where the server has it isn't moved: 250 ms at 24 m/s (a teleport, a lost packet). */
	static final double MOST_SHIFT = 6;
	/** Ours: how old what they saw may be, in ticks, and still be used: their buttons tell the server each tick, so a few lost or late. */
	static final int FRESH_TICKS = 4;

	/** Dev only (/ocdiagtest shown false): tested against the present, as before, to show the difference. */
	public static volatile boolean devOff;

	/** What a player last said they saw, and when it came (game time). */
	record View(HeroViewPayload seen, long tick) {
	}

	private record Moved(Entity entity, Vec3 was, Vec3 shown) {
	}

	private Shown() {
	}

	public static void received(ServerPlayer player, HeroViewPayload seen) {
		HeroState s = HeroManager.state(player);
		if (s == null || !Float.isFinite(seen.yaw()) || !Float.isFinite(seen.pitch())) {
			return;
		}
		if (!Double.isFinite(seen.eye().x) || !Double.isFinite(seen.eye().y) || !Double.isFinite(seen.eye().z)) {
			return;
		}
		for (float f : seen.rel()) {
			if (!Float.isFinite(f)) {
				return;
			}
		}
		View view = new View(seen, player.level().getGameTime());
		if (seen.click()) {
			s.shownClick = view;
		} else {
			s.shown = view;
		}
	}

	/** {@code player}'s hero has run for this tick: the next shot of a held button is aimed by what they see then, not by the click. */
	static void ticked(HeroState s) {
		s.shownClick = null;
	}

	/** Runs {@code what}, {@code shooter}'s own doing, with their aim and the creatures round it as they saw them. */
	static void during(ServerPlayer shooter, HeroState s, Runnable what) {
		during(shooter, s, shooter.getEyePosition(), what);
	}

	/** The same for a shot that leaves from {@code eye} (Sojourn's Charged Shot: Railgun). */
	static void during(ServerPlayer shooter, HeroState s, Vec3 eye, Runnable what) {
		View view = s.shownClick != null ? s.shownClick : s.shown;
		if (view == null || devOff || shooter.level().getGameTime() - view.tick > FRESH_TICKS) {
			what.run();
			return;
		}
		float yaw = shooter.getYRot(), pitch = shooter.getXRot(), head = shooter.getYHeadRot();
		float seenYaw = view.seen.yaw(), seenPitch = Math.clamp(view.seen.pitch(), -90f, 90f);
		turn(shooter, seenYaw, seenPitch, seenYaw);
		List<Moved> moved = place(shooter, eye, view.seen);
		try {
			what.run();
		} finally {
			for (Moved m : moved) {
				putBack(m);
			}
			if (shooter.getYRot() == seenYaw && shooter.getXRot() == seenPitch) {
				turn(shooter, yaw, pitch, head);
			}
		}
	}

	/** Ours: slower than this (m a tick), it isn't flying at anyone: it lies, hangs or sticks (a mine, a trap, a bomb on someone). */
	private static final double FLYING = 0.1;

	/**
	 * A hero's projectile's tick: what a player fired flies among the creatures as that player sees them (idea 4 of pvp_latency.md).
	 * They lead by what's on their screen; tested against the present, the same throw passed ahead of or behind a runner by 0.6 m and
	 * their ping. Its steering, its hit and its blast are all in the one view, so a homing one meets who it's after. Traps, mines and
	 * stuck bombs go by where everyone is.
	 */
	public static void flying(dev.overcraft.entity.OwProjectile projectile, Runnable tick) {
		HeroState s = !devOff && projectile.getOwner() instanceof ServerPlayer p && p.level() == projectile.level() ? HeroManager.state(p) : null;
		if (s == null || s.shown == null || projectile.level().getGameTime() - s.shown.tick > FRESH_TICKS
			|| projectile.getDeltaMovement().lengthSqr() < FLYING * FLYING) {
			tick.run();
			return;
		}
		List<Moved> moved = place((ServerPlayer) projectile.getOwner(), s.shown.seen.eye(), s.shown.seen);
		try {
			tick.run();
		} finally {
			for (Moved m : moved) {
				putBack(m);
			}
		}
	}

	private static void turn(ServerPlayer p, float yaw, float pitch, float head) {
		p.setYRot(yaw);
		p.setXRot(pitch);
		p.setYHeadRot(head);
	}

	private static List<Moved> place(ServerPlayer shooter, Vec3 eye, HeroViewPayload seen) {
		List<Moved> moved = new ArrayList<>(seen.ids().length);
		for (int i = 0; i < seen.ids().length; i++) {
			Entity e = shooter.level().getEntity(seen.ids()[i]);
			// (the dragon is its parts, which stay put: it's 16 m wide, and its own place hits nothing)
			if (!(e instanceof LivingEntity living) || !living.isAlive() || e == shooter || e instanceof EnderDragon || e.isPassengerOfSameVehicle(shooter)) {
				continue;
			}
			Vec3 at = eye.add(seen.rel()[i * 3], seen.rel()[i * 3 + 1], seen.rel()[i * 3 + 2]), now = e.position();
			if (at.distanceToSqr(now) > MOST_SHIFT * MOST_SHIFT || at.distanceToSqr(now) < 1.0E-6) {
				continue;
			}
			put(e, at);
			moved.add(new Moved(e, now, at));
		}
		return moved;
	}

	/** Its place and box only: not Entity.setPos, which would also tell the level's entity lists. */
	private static void put(Entity e, Vec3 at) {
		AABB box = e.getBoundingBox().move(at.subtract(e.position()));
		((dev.overcraft.mixin.EntityPlaceAccessor) e).overcraft$setPosition(at);
		e.setBoundingBox(box);
	}

	private static void putBack(Moved m) {
		Vec3 by = m.entity.position().subtract(m.shown);
		if (by.equals(Vec3.ZERO)) {
			put(m.entity, m.was);
		} else if (by.lengthSqr() < 1) {
			// the ability moved it a step (a pull): the same step from where it really is
			m.entity.setPos(m.was.add(by));
		}
		// (anything further put it somewhere of its own, a swap or a tow: it stays there)
	}
}
