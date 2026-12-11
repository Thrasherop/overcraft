package dev.overcraft.hero;

import io.netty.buffer.ByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.AABB;
import org.jspecify.annotations.Nullable;

/**
 * How a slept, knocked down or stunned creature looks (#203: "Stunned enemies should show it"), synced with it (HeroManager.HELD) so every
 * client draws the same fall: the shared crowd-control script's animations (224E, decomp_224E.txt), in game time.
 * <ul>
 * <li><b>Sleep</b>: falls over 1.13 s (#181, alias 0x64), lies (#177, 0x65), gets up over the last second (#179, 0x66, v36580 = 1: #389), or
 * over the 0.5 s a hit's waking takes.</li>
 * <li><b>Knock-down</b>: falls over min(1.13 s, half of it) (#161, v10269: #268), lies (#165), gets up over min(1 s, half of it) (#163, v12782: #392).</li>
 * <li><b>Stun</b>: stays on its feet and reels, once (#60, alias 0x70), for the stun less 0.2 s, at most 2 s.</li>
 * </ul>
 * {@code down}: when it's flat; {@code rise}: when it starts up; {@code until}: when it's free.
 */
public record Held(int kind, long since, long down, long rise, long until) {
	public static final int SLEEP = 0, KNOCKDOWN = 1, STUN = 2;
	/** Which of the animations it's in. */
	public static final int FALLING = 0, LYING = 1, RISING = 2, REELING = 3;

	/** Ticks: 1.13 s and 1 s (224E, above). */
	private static final int FALL = 23, RISE = 20, REEL_LESS = 4, REEL_MOST = 40;
	/** A body that died lying stays so: it never gets up. */
	private static final long NEVER = Long.MAX_VALUE / 4;

	public static final StreamCodec<ByteBuf, Held> CODEC = StreamCodec.composite(ByteBufCodecs.VAR_INT, Held::kind, ByteBufCodecs.VAR_LONG, Held::since,
		ByteBufCodecs.VAR_LONG, Held::down, ByteBufCodecs.VAR_LONG, Held::rise, ByteBufCodecs.VAR_LONG, Held::until, Held::new);

	/** The look of {@code hold}, begun or changed at {@code now}, over {@code old}: what's already down stays down. */
	static Held of(@Nullable Held old, Holds.Hold hold, long now) {
		if (hold.stun() && !hold.slides()) {
			return new Held(STUN, hold.since(), hold.since(), hold.since(), hold.until());
		}
		long total = hold.until() - now;
		int kind = hold.stun() ? KNOCKDOWN : SLEEP;
		boolean isDown = old != null && old.kind != STUN && now < old.rise;
		if (hold.waking()) {
			return new Held(kind, old == null ? hold.since() : old.since, Math.min(now, old == null ? now : old.down), now, hold.until());
		}
		long half = kind == SLEEP ? Math.max(1, total - RISE) : Math.max(1, total / 2);
		long rise = hold.until() - Math.min(RISE, kind == SLEEP ? total / 2 : half);
		return isDown ? new Held(kind, old.since, old.down, Math.max(rise, old.down), hold.until())
			: new Held(kind, now, now + Math.min(FALL, half), rise, hold.until());
	}

	/** It died held: it stays lying, or (getting up, or only stunned) null. */
	@Nullable Held dead(long now) {
		return kind != STUN && now < rise ? new Held(kind, since, down, NEVER, NEVER) : null;
	}

	/** What it's doing at {@code now} (game time, a fraction for a frame). */
	public int phase(double now) {
		return kind == STUN ? REELING : now < down ? FALLING : now < rise ? LYING : RISING;
	}

	/** How far through that (0-1); lying, the seconds it has lain. */
	public float through(double now) {
		return (float) switch (phase(now)) {
			case FALLING -> Math.clamp((now - since) / Math.max(1, down - since), 0, 1);
			case LYING -> (now - down) / 20;
			case RISING -> Math.clamp((now - rise) / Math.max(1, until - rise), 0, 1);
			default -> Math.clamp((now - since) / Math.clamp(until - since - REEL_LESS, 2, REEL_MOST), 0, 1);
		};
	}

	/**
	 * How far over a creature with no clips of its own is (0 standing, 1 flat), in step with the heroes' clips: off its feet from 0.2 of the
	 * fall, down by 0.55 (Cassidy's 1P Camera bone in the shared fall: 0 to -0.84 m between 0.39 and 0.53), up between 0.35 and
	 * 0.6 of the get-up.
	 */
	public float over(double now) {
		float t = through(now);
		return switch (phase(now)) {
			case FALLING -> {
				float f = Math.clamp((t - 0.15F) / 0.4F, 0, 1);
				yield f * f;
			}
			case LYING -> 1;
			case RISING -> {
				float f = Math.clamp((t - 0.3F) / 0.4F, 0, 1);
				yield 1 - f * f * (3 - 2 * f);
			}
			default -> 0;
		};
	}

	/** {@code entity}'s now, or null: not held, or riding (it can't fall off what carries it: ours). */
	public static @Nullable Held of(Entity entity) {
		return entity instanceof LivingEntity && !entity.isPassenger() ? entity.getAttached(HeroManager.HELD) : null;
	}

	/** On the ground now, as shots find it (HeroBoxes). */
	static boolean lying(Entity entity) {
		Held held = of(entity);
		return held != null && held.over(entity.level().getGameTime()) >= 0.5F;
	}

	/** How a creature with no clips lies (ours: Overwatch has no animals). */
	public enum Way {
		/** Upright ones, on their back, as the heroes' clips (W Status effect: "lie on ground face up"). */
		BACK,
		/** Four-legged ones, on their side. */
		SIDE,
		/** Low, wide ones (a spider, a turtle), legs up. */
		OVER
	}

	public static Way way(LivingEntity e) {
		return e.getBbWidth() > e.getBbHeight() * 1.2F ? Way.OVER : Headshot.plan(e) == Headshot.Plan.FRONT ? Way.SIDE : Way.BACK;
	}

	/** Its back's height off the ground, of its width: under a lying zombie's head and shoulders (ours). */
	private static final double BACK_LIFT = 0.35;

	/** How far it is lifted and moved as it goes over, so that flat it lies on the ground, centred on its spot, as the heroes do: {aside, up, ahead}. */
	public static double[] shift(Way way, double width, double height, double over) {
		return switch (way) {
			case BACK -> new double[] {0, width * BACK_LIFT * over, height / 2 * over};
			case SIDE -> new double[] {height / 2 * over, width / 2 * over, 0};
			case OVER -> new double[] {0, height * over, 0};
		};
	}

	/** A standing box of a creature facing +z, feet at 0, as it lies. */
	static AABB lain(AABB b, Way way, double width, double height) {
		double[] s = shift(way, width, height, 1);
		return switch (way) {
			// up goes back, ahead goes up
			case BACK -> new AABB(b.minX, b.minZ, -b.maxY, b.maxX, b.maxZ, -b.minY).move(s[0], s[1], s[2]);
			// up goes to its right, its left goes up
			case SIDE -> new AABB(-b.maxY, b.minX, b.minZ, -b.minY, b.maxX, b.maxZ).move(s[0], s[1], s[2]);
			case OVER -> new AABB(-b.maxX, -b.maxY, b.minZ, -b.minX, -b.minY, b.maxZ).move(s[0], s[1], s[2]);
		};
	}

	/** A lying creature's body and head, for shots. */
	static HeroBoxes.Shape shape(LivingEntity e) {
		double w = e.getBbWidth(), h = e.getBbHeight();
		Way way = way(e);
		AABB head = Headshot.head(Headshot.plan(e), 0, 0, 0, w, h, e.getEyeHeight(), 0);
		// on its back its body ends where its head begins, or a shot at the head from the side met the body first
		AABB body = new AABB(-w / 2, 0, -w / 2, w / 2, way == Way.BACK && head.minY > h / 4 ? head.minY : h, w / 2);
		AABB flat = lain(body, way, w, h);
		// (no thinner than half its width, nor sunk: a shot at what's drawn meets it)
		return new HeroBoxes.Shape(java.util.List.of(new AABB(flat.minX, 0, flat.minZ, flat.maxX, Math.max(flat.maxY, w / 2), flat.maxZ)), lain(head, way, w, h));
	}

	/** Dev only ("ocdiagtest heldlook false"): nothing shown, as before #203. */
	public static volatile boolean devOff;
}
