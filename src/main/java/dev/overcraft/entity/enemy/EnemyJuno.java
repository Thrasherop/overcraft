package dev.overcraft.entity.enemy;

import dev.overcraft.Ow;
import dev.overcraft.hero.Allies;
import dev.overcraft.hero.Barriers;
import dev.overcraft.hero.Blow;
import dev.overcraft.hero.Combat;
import dev.overcraft.hero.Effects;
import dev.overcraft.hero.Headshot;
import dev.overcraft.hero.Hero;
import dev.overcraft.hero.Rays;
import dev.overcraft.hero.Sleep;
import dev.overcraft.sombra.Hack;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

import static dev.overcraft.juno.JunoStats.ENEMY_LAUNCH;
import static dev.overcraft.juno.JunoStats.FALLOFF_END;
import static dev.overcraft.juno.JunoStats.FALLOFF_MIN;
import static dev.overcraft.juno.JunoStats.FALLOFF_START;
import static dev.overcraft.juno.JunoStats.LOCK_MAX;
import static dev.overcraft.juno.JunoStats.LOCK_MIN;
import static dev.overcraft.juno.JunoStats.LOCK_RANGE;
import static dev.overcraft.juno.JunoStats.LOCK_WINDOW;
import static dev.overcraft.juno.JunoStats.MEDIBLASTER_AMMO;
import static dev.overcraft.juno.JunoStats.RANGE;
import static dev.overcraft.juno.JunoStats.RELOAD;
import static dev.overcraft.juno.JunoStats.ROUND_CRIT;
import static dev.overcraft.juno.JunoStats.ROUND_DAMAGE;
import static dev.overcraft.juno.JunoStats.ROUND_HEAL;
import static dev.overcraft.juno.JunoStats.ROUND_RADIUS_ALLY;
import static dev.overcraft.juno.JunoStats.ROUND_RADIUS_ENEMY;
import static dev.overcraft.juno.JunoStats.SPREAD;
import static dev.overcraft.juno.JunoStats.TORPEDO_COOLDOWN;
import static dev.overcraft.juno.JunoStats.TORPEDO_COOLDOWN_NONE;
import static dev.overcraft.juno.JunoStats.TORPEDO_DAMAGE;
import static dev.overcraft.juno.JunoStats.TORPEDO_LIFE;
import static dev.overcraft.juno.JunoStats.TORPEDO_SPEED;
import static dev.overcraft.juno.JunoStats.VOLLEY;
import static dev.overcraft.juno.JunoStats.VOLLEY_RATE;
import static dev.overcraft.juno.JunoStats.VOLLEY_RECOVERY;

/**
 * Enemy Juno (#202): Mediblaster volleys (12 rounds at 34 a second, 7.5 each with their falloff, x1.5 on the head: JunoStats), each
 * at a hurt monster in her sight to heal it, else at her target, then her recovery and a pause. Pulsar Torpedoes on their cooldown:
 * her lock on the target in her sight, then one homing torpedo of 85, stopped by blocks and barriers. No double jump, no Glide
 * Boost, no Hyper Ring, no Orbital Ray.
 */
public class EnemyJuno extends EnemyHeroEntity {
	/** What she or he keeps from a target, m (ours). */
	private static final double NEAR = 6, FAR = 18;
	/** A torpedo only at a target at least this far off, m (ours: nearer, there's no time to get a block in its way). */
	private static final double TORPEDO_FROM = 8;
	/** Seconds before the first torpedo of her life can go (ours: it isn't what she opens with). */
	private static final double TORPEDO_FIRST = 3;
	/** A torpedo this near its target's middle has hit, m (Torpedoes.tickAll's own). */
	private static final double TORPEDO_TOUCH = 0.6;
	private static final Blow TORPEDO_BLOW = Blow.ability("pulsar_torpedoes");

	private int ammo = MEDIBLASTER_AMMO;
	/** Whose turn it is: a hurt monster's, or her target's. */
	private boolean healNext = true;
	private int reload = -1;
	private int shotWait;
	/** Rounds left in this volley, how many are due (a part of one carried over), and who it's for when it heals (null: her target). */
	private int volley;
	private double volleyClock;
	private @Nullable LivingEntity volleyFriend;
	private int torpedoCooldown = Ow.ticks(TORPEDO_FIRST);
	/** Ticks since a lock began (-1: none), and how many of them filled it (in her sight). */
	private int lock = -1;
	private int lockFilled;
	private final List<Torpedo> torpedoes = new ArrayList<>();

	/** Torpedoes still flying when her body went (a second after her death): they fly on, as a shot already fired does. Per server tick. */
	private static final java.util.Map<EnemyJuno, List<Torpedo>> ADRIFT = new java.util.LinkedHashMap<>();

	/** Each server tick: the torpedoes of those who are gone. */
	public static void tickAdrift() {
		ADRIFT.entrySet().removeIf(e -> {
			e.getValue().removeIf(t -> !(e.getKey().level() instanceof ServerLevel level) || e.getKey().fly(level, t));
			return e.getValue().isEmpty();
		});
	}

	public static void clearAdrift() {
		ADRIFT.clear();
	}

	@Override
	public void remove(RemovalReason reason) {
		// (not when only her chunk is unloaded: she comes back without them)
		if (reason.shouldDestroy() && !torpedoes.isEmpty() && level() instanceof ServerLevel) {
			ADRIFT.put(this, new ArrayList<>(torpedoes));
			torpedoes.clear();
		}
		super.remove(reason);
	}

	private static final class Torpedo {
		final LivingEntity target;
		Vec3 at;
		int age;

		Torpedo(LivingEntity target, Vec3 at) {
			this.target = target;
			this.at = at;
		}
	}

	public EnemyJuno(EntityType<? extends EnemyJuno> type, Level level) {
		super(type, level);
	}

	public static net.minecraft.world.entity.ai.attributes.AttributeSupplier.Builder createAttributes() {
		return attributes(dev.overcraft.juno.JunoStats.HEALTH + dev.overcraft.juno.JunoStats.SHIELDS, dev.overcraft.hero.OwMovement.RUN_SPEED);
	}

	@Override
	public Hero hero() {
		return Hero.JUNO;
	}

	@Override
	protected double near() {
		return NEAR;
	}

	@Override
	protected double far() {
		return FAR;
	}

	@Override
	protected Item dropItem() {
		return Items.LAPIS_LAZULI;
	}

	@Override
	protected @Nullable SoundEvent sound(String name) {
		return thirdPerson(dev.overcraft.juno.JunoSounds::of, name);
	}

	@Override
	public void tick() {
		super.tick();
		if (level() instanceof ServerLevel level) {
			// already out, they fly on whatever happens to her (and once her body is gone: tickAdrift)
			torpedoes.removeIf(t -> fly(level, t));
		}
	}

	@Override
	public void aiStep() {
		super.aiStep();
		if (level().isClientSide()) {
			return;
		}
		if (torpedoCooldown > 0) {
			torpedoCooldown--;
		}
		if (reload >= 0 && ++reload >= Ow.ticks(RELOAD)) {
			reload = -1;
			ammo = MEDIBLASTER_AMMO;
		}
		if (!isAlive() || Sleep.aiHeld(this)) {
			volley = 0;
			cancelLock();
		} else if (Hack.silenced(this)) {
			cancelLock();
		}
	}

	/** A new target or none: a lock and a volley at the old one end. */
	@Override
	protected void targetChanged() {
		cancelLock();
		if (volleyFriend == null) {
			volley = 0;
		}
	}

	@Override
	protected void fight(ServerLevel level, LivingEntity target, double distance, boolean sees) {
		if (shotWait > 0) {
			shotWait--;
		}
		if (lock >= 0) {
			lockOn(level, target, distance, sees);
			return;
		}
		if (volley > 0) {
			volley(level, target);
			return;
		}
		if (reload >= 0 || shotWait > 0) {
			return;
		}
		if (torpedoCooldown <= 0 && sees && distance >= TORPEDO_FROM && distance <= LOCK_RANGE && !Hack.silenced(this) && Allies.lockOn(this, target)) {
			lock = 0;
			lockFilled = 0;
			Combat.animate(this, "torpedo_lock");
			return;
		}
		LivingEntity friend = hurtFriend(level, FALLOFF_START);
		boolean mayShoot = sees && distance <= FALLOFF_END;
		if (friend == null && !mayShoot) {
			return;
		}
		if (!healNext && mayShoot) {
			// (a hurt monster and her target in turn, or with one always hurt she'd never shoot: ours)
			friend = null;
		}
		healNext = friend == null;
		volleyFriend = friend;
		volley = VOLLEY;
		// the first round at once
		volleyClock = 1;
		Combat.animate(this, "fire");
		play(level, "mediblaster.volley", getEyePosition(), 150);
		play(level, "mediblaster.projectile", getEyePosition(), 60);
		volley(level, target);
	}

	// ---- the Mediblaster ----

	/** A tick of a volley: the rounds due now. */
	private void volley(ServerLevel level, LivingEntity target) {
		LivingEntity at = volleyFriend == null ? target : volleyFriend;
		if (volleyFriend != null) {
			lookAt(volleyFriend, 30, 30);
			getLookControl().setLookAt(volleyFriend, 30, 30);
		}
		while (volleyClock >= 1 && volley > 0 && ammo > 0 && at.isAlive()) {
			volleyClock--;
			volley--;
			ammo--;
			round(level, at, volleyFriend != null);
		}
		volleyClock += VOLLEY_RATE / 20;
		if (volley > 0 && ammo > 0 && at.isAlive()) {
			return;
		}
		volley = 0;
		volleyFriend = null;
		shotWait = Ow.ticks(VOLLEY_RECOVERY) + pause();
		play(level, "mediblaster.volley_end", getEyePosition(), 150);
		if (ammo <= 0) {
			reload = 0;
			Combat.animate(this, "reload");
			play(level, "mediblaster.reload", getEyePosition(), 45);
		}
	}

	/**
	 * One round at {@code at} (her Mediblaster.round, cut down): a friend it reaches before anything else is healed, else the first one
	 * she may hurt on its way is hurt.
	 */
	private void round(ServerLevel level, LivingEntity at, boolean friendly) {
		Vec3 eye = getEyePosition();
		// the difficulty's extra spread only on what hurts
		Vec3 dir = dev.overcraft.sombra.Sombra.cone(bodyOf(at).subtract(eye).normalize(), friendly ? SPREAD : spread(SPREAD), random);
		Optional<Vec3> on = friendly ? Combat.clipEntity(at, ROUND_RADIUS_ALLY, eye, eye.add(dir.scale(RANGE))) : Optional.empty();
		double range = on.map(eye::distanceTo).orElse(RANGE);
		Traced t = trace(level, eye, dir, range, ROUND_RADIUS_ENEMY, m -> ROUND_DAMAGE * falloff(m));
		boolean healed = on.isPresent() && t.target() == null && t.metres() >= range - 1.0E-3;
		Effects.play(level, "juno_round", eye, t.at().subtract(eye), this, healed ? 1 : t.target() != null ? 2 : 0, this);
		if (healed) {
			mend(at, ROUND_HEAL * falloff(range));
		} else if (t.target() != null) {
			boolean crit = Headshot.crossed(t.target(), t.at(), dir, ROUND_RADIUS_ENEMY);
			play(level, "mediblaster.hit_enemy", t.at(), 500);
			deal(t.target(), shotSource(null), ROUND_DAMAGE * falloff(t.metres()) * (crit ? ROUND_CRIT : 1), Blow.weapon(crit));
		} else if (t.block().getType() == HitResult.Type.BLOCK && t.at().distanceToSqr(t.block().getLocation()) < 1.0E-6) {
			Effects.play(level, "juno_round_block", t.at(), Vec3.atLowerCornerOf(t.block().getDirection().getUnitVec3i()), null, 0, this);
			play(level, "mediblaster.hit_block", t.at(), 90);
		}
	}

	/** Her rounds' falloff (JunoStats), as Mediblaster.round works it out. */
	private static double falloff(double metres) {
		return metres <= FALLOFF_START ? 1 : metres >= FALLOFF_END ? FALLOFF_MIN
			: 1 - (1 - FALLOFF_MIN) * (metres - FALLOFF_START) / (FALLOFF_END - FALLOFF_START);
	}

	// ---- Pulsar Torpedoes ----

	/** How long a lock takes at {@code metres}, s (Torpedoes.track's: 0.35 at 5 m or nearer, 1 at 40 m). */
	private static double lockTime(double metres) {
		return Math.clamp(LOCK_MAX - (LOCK_MAX - LOCK_MIN) * (40 - metres) / 35, LOCK_MIN, LOCK_MAX);
	}

	/** A tick of her lock: it fills while she sees the target, waits while she doesn't, and goes after 4 s with nothing. */
	private void lockOn(ServerLevel level, LivingEntity target, double distance, boolean sees) {
		lock++;
		if (sees && distance <= LOCK_RANGE && Allies.lockOn(this, target)) {
			lockFilled++;
		}
		if (lockFilled >= Ow.ticks(lockTime(distance))) {
			lock = -1;
			torpedoCooldown = Ow.ticks(TORPEDO_COOLDOWN);
			shotWait = pause();
			Combat.animate(this, "torpedo_fire");
			play(level, "torpedo.fire", getEyePosition(), 70);
			// from the pod on her back (Torpedoes.launch: 1.35 m up, 0.19 m behind)
			Vec3 from = position().add(0, 1.35, 0).subtract(Vec3.directionFromRotation(0, getYRot()).scale(0.19));
			torpedoes.add(new Torpedo(target, from));
			Effects.play(level, "juno_torpedo", from, Vec3.ZERO, target, 0, this);
			play(level, "torpedo.launch", from, 70);
		} else if (lock >= Ow.ticks(LOCK_WINDOW)) {
			cancelLock();
		}
	}

	/** The lock ends with nothing sent: the clip that puts its pose away, and her short cooldown. */
	private void cancelLock() {
		if (lock >= 0) {
			lock = -1;
			torpedoCooldown = Math.max(torpedoCooldown, Ow.ticks(TORPEDO_COOLDOWN_NONE));
			Combat.animate(this, "torpedo_cancel");
		}
	}

	/** A tick of a torpedo's flight (Torpedoes.tickAll's at an enemy: slow off the pod, up to its 24 m/s in 0.3 s). True once it's over. */
	private boolean fly(ServerLevel level, Torpedo t) {
		if (!t.target.isAlive() || t.target.level() != level || t.age > Ow.ticks(TORPEDO_LIFE)) {
			return true;
		}
		Vec3 aim = bodyOf(t.target);
		double step = Ow.speed(TORPEDO_SPEED * Math.min(1, ENEMY_LAUNCH + (1 - ENEMY_LAUNCH) * t.age / Ow.ticks(0.3)));
		t.age++;
		Vec3 to = aim.subtract(t.at);
		Vec3 next = to.length() <= step ? aim : t.at.add(to.normalize().scale(step));
		BlockHitResult wall = Rays.clip(level, new ClipContext(t.at, next, ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, this));
		boolean blocked = wall.getType() != HitResult.Type.MISS;
		if (blocked) {
			next = wall.getLocation();
		}
		Barriers.Shape barrier = Barriers.between(level, t.at, next, this);
		Vec3 on = barrier == null ? null : Barriers.crossing(barrier, t.at, next);
		if (on != null) {
			// a player's barrier takes it
			barrier.barrierTake(TORPEDO_DAMAGE, on);
			Effects.play(level, "juno_torpedo_wall", on, t.at.subtract(on).normalize(), t.target, 0, this);
			return true;
		}
		if (blocked) {
			Effects.play(level, "juno_torpedo_wall", next, Vec3.atLowerCornerOf(wall.getDirection().getUnitVec3i()), t.target, 0, this);
			play(level, "torpedo.hit_block", next, 90);
			return true;
		}
		t.at = next;
		if (next.distanceTo(aim) > TORPEDO_TOUCH) {
			return false;
		}
		deal(t.target, shotSource(null), TORPEDO_DAMAGE, TORPEDO_BLOW);
		play(level, "torpedo.hit", next, 500);
		Effects.play(level, "juno_torpedo_hit", next, Vec3.ZERO, t.target, 0, this);
		return true;
	}
}
