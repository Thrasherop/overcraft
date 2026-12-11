package dev.overcraft.entity.enemy;

import dev.overcraft.Overcraft;
import dev.overcraft.Ow;
import dev.overcraft.entity.AccretionEntity;
import dev.overcraft.entity.HypersphereEntity;
import dev.overcraft.hero.Allies;
import dev.overcraft.hero.Barriers;
import dev.overcraft.hero.Blow;
import dev.overcraft.hero.Combat;
import dev.overcraft.hero.Effects;
import dev.overcraft.hero.Hero;
import dev.overcraft.hero.HeroManager;
import dev.overcraft.hero.Sleep;
import dev.overcraft.sigma.Accretion;
import dev.overcraft.sigma.Hyperspheres;
import dev.overcraft.sigma.Sigma;
import dev.overcraft.sigma.SigmaSounds;
import dev.overcraft.sombra.Hack;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;

import java.util.ArrayList;
import java.util.List;
import java.util.function.DoubleUnaryOperator;

import static dev.overcraft.sigma.SigmaStats.ACCRETION_CAST;
import static dev.overcraft.sigma.SigmaStats.ACCRETION_CAST_SLOW;
import static dev.overcraft.sigma.SigmaStats.ACCRETION_COOLDOWN;
import static dev.overcraft.sigma.SigmaStats.ACCRETION_COOLDOWN_DELAY;
import static dev.overcraft.sigma.SigmaStats.HEALTH;
import static dev.overcraft.sigma.SigmaStats.ROCK_BURST_KNOCKBACK;
import static dev.overcraft.sigma.SigmaStats.ROCK_BURST_KNOCKBACK_UP;
import static dev.overcraft.sigma.SigmaStats.ROCK_BURST_RADIUS;
import static dev.overcraft.sigma.SigmaStats.ROCK_GRAVITY;
import static dev.overcraft.sigma.SigmaStats.ROCK_IMPACT;
import static dev.overcraft.sigma.SigmaStats.ROCK_KNOCKBACK;
import static dev.overcraft.sigma.SigmaStats.ROCK_KNOCKBACK_UP;
import static dev.overcraft.sigma.SigmaStats.ROCK_KNOCKDOWN;
import static dev.overcraft.sigma.SigmaStats.ROCK_SPEED;
import static dev.overcraft.sigma.SigmaStats.SHIELDS;
import static dev.overcraft.sigma.SigmaStats.SPHERE_BURST_RADIUS;
import static dev.overcraft.sigma.SigmaStats.SPHERE_DIRECT;
import static dev.overcraft.sigma.SigmaStats.SPHERE_GRAVITY;
import static dev.overcraft.sigma.SigmaStats.SPHERE_LIFETIME;
import static dev.overcraft.sigma.SigmaStats.SPHERE_PULL;
import static dev.overcraft.sigma.SigmaStats.SPHERE_PULL_FAR;
import static dev.overcraft.sigma.SigmaStats.SPHERE_PULL_FAR_FACTOR;
import static dev.overcraft.sigma.SigmaStats.SPHERE_PULL_NEAR;
import static dev.overcraft.sigma.SigmaStats.SPHERE_PULL_NEAR_FACTOR;
import static dev.overcraft.sigma.SigmaStats.SPHERE_PULL_UP;
import static dev.overcraft.sigma.SigmaStats.SPHERE_SPEED;
import static dev.overcraft.sigma.SigmaStats.VOLLEY_GAP;
import static dev.overcraft.sigma.SigmaStats.VOLLEY_RELOAD;

/**
 * Enemy Sigma (#202): his Hyperspheres in pairs (his own HypersphereEntity: 20 to the one it touches, the 40 burst and its pull; 0.2 s
 * apart, 1.3 s before the next pair and a pause on top (ours): SigmaStats), and his Accretion on its 10 s: a 0.65 s gather, slowed,
 * then the rock (AccretionEntity: 80, knocked down 1.1 s, its 40 burst). No barrier, Kinetic Grasp or Gravitic Flux. Drops amethyst
 * shards (ours).
 */
public class EnemySigma extends EnemyHeroEntity {
	/** What he keeps from a target, m (ours: inside his spheres' 21.7). */
	private static final double NEAR = 6, FAR = 18;
	/** He throws the rock at a target this far off, m (ours: not in a sword's reach, and near enough to land). */
	private static final double ROCK_FROM = 5, ROCK_TO = 16;
	/** His first rock this long after he's here, s (ours: a fight doesn't open with a knock-down). */
	private static final double ROCK_FIRST = 4;
	private static final Identifier CAST_SLOW = Overcraft.id("enemy_sigma_accretion_cast");
	private static final Blow SPHERE_BLOW = Blow.WEAPON, ROCK_BLOW = Blow.ability("accretion");

	private int wait;
	/** Ticks to a pair's second sphere (-1: none). */
	private int secondIn = -1;
	private int volleys;
	/** Ticks of the gather left (-1: none). */
	private int cast = -1;
	private int rockCooldown = Ow.ticks(ROCK_FIRST);

	public EnemySigma(EntityType<? extends EnemySigma> type, Level level) {
		super(type, level);
	}

	public static net.minecraft.world.entity.ai.attributes.AttributeSupplier.Builder createAttributes() {
		return attributes(HEALTH + SHIELDS, dev.overcraft.hero.OwMovement.RUN_SPEED);
	}

	@Override
	public Hero hero() {
		return Hero.SIGMA;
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
		return Items.AMETHYST_SHARD;
	}

	@Override
	protected @Nullable SoundEvent sound(String name) {
		return thirdPerson(SigmaSounds::of, name);
	}

	@Override
	public void aiStep() {
		super.aiStep();
		if (level().isClientSide()) {
			return;
		}
		if (wait > 0) {
			wait--;
		}
		if (rockCooldown > 0) {
			rockCooldown--;
		}
		if (!isAlive() || Sleep.aiHeld(this)) {
			// asleep, stunned or down: the pair's second sphere is lost, and so is the gather
			secondIn = -1;
			cancelCast();
		} else if (Hack.silenced(this) || getTarget() == null) {
			cancelCast();
		}
		int state = cast >= 0 ? Sigma.MODE_GATHER : 0;
		if (getAttachedOrElse(HeroManager.SIGMA_STATE, 0) != state) {
			// the gather's look (SigmaFx reads it as it reads a player's)
			setAttached(HeroManager.SIGMA_STATE, state);
		}
	}

	/** Cut short: no rock, no cooldown (as his own, Accretion.cancel). */
	private void cancelCast() {
		if (cast >= 0) {
			cast = -1;
			Combat.buff(this, Attributes.MOVEMENT_SPEED, CAST_SLOW, 0, 0);
			Combat.animate(this, "accretion_end");
		}
	}

	@Override
	protected void targetChanged() {
		secondIn = -1;
		cancelCast();
	}

	@Override
	protected void fight(ServerLevel level, LivingEntity target, double distance, boolean sees) {
		if (cast >= 0) {
			if (--cast <= 0) {
				cast = -1;
				throwRock(level, target);
			}
			return;
		}
		if (secondIn >= 0) {
			if (--secondIn < 0) {
				sphere(level, target, true);
			}
			return;
		}
		if (wait > 0 || !sees) {
			return;
		}
		if (rockCooldown <= 0 && distance >= ROCK_FROM && distance <= ROCK_TO && !Hack.silenced(this)) {
			cast = Ow.ticks(ACCRETION_CAST);
			// 75 % slower: a mob's speed goes with the square of the attribute (EnemyHeroStats.speedAttribute)
			Combat.buff(this, Attributes.MOVEMENT_SPEED, CAST_SLOW, Math.sqrt(1 - ACCRETION_CAST_SLOW) - 1, ACCRETION_CAST);
			Combat.animate(this, "accretion_cast");
			play(level, "accretion.gather", getEyePosition(), 70);
			return;
		}
		if (distance > SPHERE_SPEED * SPHERE_LIFETIME) {
			return;
		}
		sphere(level, target, false);
		play(level, "sphere.volley", getEyePosition(), 100);
		Effects.play(level, "sigma_volley", getEyePosition(), bodyOf(target).subtract(getEyePosition()).normalize(), this, 0, this);
		Combat.animate(this, "spheres_" + volleys++ % 3);
		// (counted down past 0: the sphere leaves VOLLEY_GAP after this one)
		secondIn = Ow.ticks(VOLLEY_GAP) - 1;
		wait = Ow.ticks(VOLLEY_GAP + VOLLEY_RELOAD) + pause();
	}

	/** One sphere from his eyes, aimed over its slight drop. */
	private void sphere(ServerLevel level, LivingEntity target, boolean second) {
		Vec3 eye = getEyePosition();
		Vec3 dir = EnemyHeroStats.lob(bodyOf(target).subtract(eye), Ow.speed(SPHERE_SPEED), Ow.accel(SPHERE_GRAVITY));
		HypersphereEntity sphere = new HypersphereEntity(this, level);
		sphere.second = second;
		sphere.launch(eye, dev.overcraft.sombra.Sombra.cone(dir, spread(0), random), Ow.speed(SPHERE_SPEED));
		level.addFreshEntity(sphere);
	}

	private void throwRock(ServerLevel level, LivingEntity target) {
		Vec3 eye = getEyePosition();
		Vec3 dir = EnemyHeroStats.lob(bodyOf(target).subtract(eye), Ow.speed(ROCK_SPEED), Ow.accel(ROCK_GRAVITY));
		AccretionEntity rock = new AccretionEntity(this, level);
		rock.launch(eye, dev.overcraft.sombra.Sombra.cone(dir, spread(0), random), Ow.speed(ROCK_SPEED));
		level.addFreshEntity(rock);
		Combat.animate(this, "accretion_throw");
		play(level, "accretion.throw", eye, 70);
		rockCooldown = Ow.ticks(ACCRETION_COOLDOWN + ACCRETION_COOLDOWN_DELAY);
		wait = pause();
	}

	// ---- his projectiles' hits (HypersphereEntity, AccretionEntity) ----

	/** One of his spheres came off a block at {@code at}. */
	public void sphereBounced(HypersphereEntity sphere, Vec3 at) {
		if (sphere.level() instanceof ServerLevel level) {
			play(level, sphere.second ? "sphere.hit_block2" : "sphere.hit_block", at, 30);
		}
	}

	/**
	 * One of his spheres bursts at {@code at} (Hyperspheres.burst, without a player): {@code direct} takes the 20 first, then everyone in
	 * reach the burst and its pull.
	 */
	public void sphereBurst(HypersphereEntity sphere, Vec3 at, @Nullable Entity direct) {
		if (!(sphere.level() instanceof ServerLevel level)) {
			return;
		}
		if (direct instanceof LivingEntity target && target.isAlive() && Allies.canHurt(this, target)) {
			deal(target, shotSource(sphere), SPHERE_DIRECT, SPHERE_BLOW);
			play(level, "sphere.hit_enemy", at, 500);
		}
		for (LivingEntity e : burst(level, sphere, at, SPHERE_BURST_RADIUS, Hyperspheres::burstDamage, SPHERE_BLOW)) {
			Vec3 in = new Vec3(at.x - e.getX(), 0, at.z - e.getZ());
			in = in.lengthSqr() < 1.0E-6 ? Vec3.ZERO : in.normalize();
			double f = pullFactor(Math.sqrt(e.getBoundingBox().distanceToSqr(at)));
			Combat.push(e, in.scale(Ow.speed(SPHERE_PULL) * f).add(0, Ow.speed(SPHERE_PULL_UP) * f, 0), this, SPHERE_BLOW.by(hero()));
		}
		Effects.play(level, "sigma_burst", at, Vec3.ZERO, null, direct != null ? 1 : 0, this);
		play(level, sphere.second ? "sphere.burst2" : "sphere.burst", at, 100);
		if (direct != null) {
			play(level, "sphere.impact", at, 100);
		}
	}

	/** The pull's share at {@code d} m: Hyperspheres.pullFactor, which is its package's own. */
	static double pullFactor(double d) {
		if (d <= SPHERE_PULL_NEAR) {
			return SPHERE_PULL_NEAR_FACTOR;
		}
		double t = Math.min(1, (d - SPHERE_PULL_NEAR) / (SPHERE_PULL_FAR - SPHERE_PULL_NEAR));
		return SPHERE_PULL_NEAR_FACTOR + t * (SPHERE_PULL_FAR_FACTOR - SPHERE_PULL_NEAR_FACTOR);
	}

	/**
	 * His rock lands at {@code at} (Accretion.impact, without a player): {@code direct} takes the 80, the push along its flight and the
	 * knock-down, then everyone in reach the burst, the others pushed away from it.
	 */
	public void rockImpact(AccretionEntity rock, Vec3 at, @Nullable Entity direct, Vec3 face) {
		if (!(rock.level() instanceof ServerLevel level)) {
			return;
		}
		Vec3 flight = rock.getDeltaMovement();
		Vec3 along = new Vec3(flight.x, 0, flight.z);
		along = along.lengthSqr() < 1.0E-8 ? Vec3.ZERO : along.normalize();
		if (direct instanceof LivingEntity target && target.isAlive() && Allies.canHurt(this, target)) {
			float dealt = deal(target, shotSource(rock), ROCK_IMPACT, ROCK_BLOW);
			play(level, "accretion.hit_enemy", at, 500);
			// (a player it did nothing to, behind a raised shield or in creative, keeps their feet: as Ana's dart, ours)
			if (target.isAlive() && (dealt > 0 || !(target instanceof net.minecraft.world.entity.player.Player))) {
				Combat.push(target, along.scale(Ow.speed(ROCK_KNOCKBACK)).add(0, Ow.speed(ROCK_KNOCKBACK_UP), 0), this, ROCK_BLOW.by(hero()));
				Sleep.knockdown(target, ROCK_KNOCKDOWN);
			}
		}
		for (LivingEntity e : burst(level, rock, at, ROCK_BURST_RADIUS, Accretion::burstDamage, ROCK_BLOW)) {
			if (e == direct) {
				// (the one it hit keeps its push along the flight)
				continue;
			}
			Vec3 away = new Vec3(e.getX() - at.x, 0, e.getZ() - at.z);
			away = away.lengthSqr() < 1.0E-6 ? along : away.normalize();
			Combat.push(e, away.scale(Ow.speed(ROCK_BURST_KNOCKBACK)).add(0, Ow.speed(ROCK_BURST_KNOCKBACK_UP), 0), this, ROCK_BLOW.by(hero()));
		}
		Effects.play(level, "sigma_rock_impact", at, face, null, direct != null ? 1 : 0, this);
		play(level, "accretion.impact", at, 80);
		if (direct == null && face.lengthSqr() > 0) {
			play(level, "accretion.hit_block", at, 90);
		}
	}

	/**
	 * A burst at {@code at}, {@code damage} by the distance to the nearest point of a box: a player's barriers in reach take it, then
	 * everyone he may hurt, in sight of it and not behind one. Returns who of those is still alive, for the push.
	 */
	private List<LivingEntity> burst(ServerLevel level, Entity from, Vec3 at, double radius, DoubleUnaryOperator damage, Blow blow) {
		for (Barriers.Shape b : Barriers.enemyBarriers(level, this)) {
			Vec3 near = Barriers.nearest(b, at);
			if (near.distanceTo(at) <= radius) {
				b.barrierTake(damage.applyAsDouble(near.distanceTo(at)), near);
			}
		}
		// (a Brigitte's, once, not once for each one behind it)
		dev.overcraft.brigitte.Barrier.burst(level, this, at, radius, damage);
		List<LivingEntity> left = new ArrayList<>();
		for (LivingEntity e : level.getEntitiesOfClass(LivingEntity.class, new AABB(at, at).inflate(radius + 2))) {
			if (e == this || !e.isAlive() || !Allies.areaHits(this, e)) {
				continue;
			}
			double d = Math.sqrt(e.getBoundingBox().distanceToSqr(at));
			if (d > radius || !Combat.inSight(level, at, e, this) || Barriers.between(level, at, e.getBoundingBox().getCenter(), this) != null
				|| dev.overcraft.brigitte.Barrier.shields(e, this, at)) {
				continue;
			}
			deal(e, blastSource(from), damage.applyAsDouble(d), blow);
			if (e.isAlive()) {
				left.add(e);
			}
		}
		return left;
	}
}
