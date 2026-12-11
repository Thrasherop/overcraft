package dev.overcraft.entity.enemy;

import dev.overcraft.Overcraft;
import dev.overcraft.Ow;
import dev.overcraft.dva.Dva;
import dev.overcraft.dva.DvaSounds;
import dev.overcraft.dva.FusionCannons;
import dev.overcraft.hero.Allies;
import dev.overcraft.hero.Blow;
import dev.overcraft.hero.Combat;
import dev.overcraft.hero.Effects;
import dev.overcraft.hero.Headshot;
import dev.overcraft.hero.Hero;
import dev.overcraft.hero.HeroManager;
import dev.overcraft.hero.Shields;
import dev.overcraft.hero.Sleep;
import dev.overcraft.registry.OcEntities;
import dev.overcraft.sombra.Hack;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;

import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Set;

import static dev.overcraft.dva.DvaStats.BOOSTERS_DAMAGE;
import static dev.overcraft.dva.DvaStats.BOOSTERS_HIT_AHEAD;
import static dev.overcraft.dva.DvaStats.BOOSTERS_HIT_RADIUS;
import static dev.overcraft.dva.DvaStats.BOOSTERS_HIT_UP;
import static dev.overcraft.dva.DvaStats.BOOSTERS_KNOCKBACK;
import static dev.overcraft.dva.DvaStats.BOOSTERS_KNOCKBACK_UP;
import static dev.overcraft.dva.DvaStats.BOOSTERS_SPEED;
import static dev.overcraft.dva.DvaStats.BOOSTERS_TIME;
import static dev.overcraft.dva.DvaStats.FUSION_CRIT;
import static dev.overcraft.dva.DvaStats.FUSION_DAMAGE;
import static dev.overcraft.dva.DvaStats.FUSION_FALLOFF_END;
import static dev.overcraft.dva.DvaStats.FUSION_INTERVAL;
import static dev.overcraft.dva.DvaStats.FUSION_RADIUS;
import static dev.overcraft.dva.DvaStats.FUSION_RANGE;
import static dev.overcraft.dva.DvaStats.FUSION_SLOW;
import static dev.overcraft.dva.DvaStats.FUSION_SPREAD;
import static dev.overcraft.dva.DvaStats.MECH_ARMOR;
import static dev.overcraft.dva.DvaStats.MECH_HEALTH;

/**
 * Enemy D.Va in her MEKA (#202): her Fusion Cannons' volleys (11 pellets of 2, her pattern, spread and falloff, hitscan, a volley each
 * 0.15 s, 30 % slower while she fires: DvaStats) in short bursts with pauses (ours), and her Boosters to close in on a target past her
 * range, with the collision's 25 and its throw. When the MEKA is destroyed she ejects: an {@link EnemyDvaPilot} in its place, once. No
 * Defense Matrix, Micro Missiles, Self-Destruct or new mech. Drops iron ingots (ours).
 */
public class EnemyDva extends EnemyHeroEntity {
	/** What she keeps from a target, m (ours: her falloff starts at 10). */
	private static final double NEAR = 3, FAR = 10;
	/** Volleys in a burst (ours: 0.9 s of fire, then pause()). */
	private static final int BURST = 6;
	/** She boosts at a target past this, m (ours: past FAR, so walking comes first). */
	private static final double BOOST_FROM = 12;
	/** Between two flights, s (ours: the player's is 4.3, too often for one who walks on foot). */
	private static final double BOOST_COOLDOWN = 8;
	/** A flight ends this near its target, m, if the collision hasn't ended it (ours). */
	private static final double BOOST_CLOSE = 2.5;
	/** How she climbs what she runs into in flight, m/s, and for how long before she gives up, s (ours: a ledge, not a tower). */
	private static final double BOOST_CLIMB = 6, BOOST_STUCK = 0.5;
	/** No flying on over ground further down than this, m (ours: a ravine or the void ends the flight at its edge). */
	private static final double BOOST_FLOOR = 8;
	/** When the start clip is over and the flight's begins, s (Boosters.tick). */
	private static final double BOOST_CLIP = 0.43;
	private static final Identifier SLOW = Overcraft.id("enemy_dva_fusion_slow");
	private static final Blow BOOSTERS_BLOW = Blow.ability("boosters");

	private int wait;
	private int burstLeft;
	private boolean side;
	/** Ticks into a flight (-1: none), who it has hit, and how long something has been in its way. */
	private int boost = -1;
	private final Set<Integer> boostHit = new HashSet<>();
	private int blocked;
	private int boostCooldown;
	/** From a flight's start until she stands again: that fall doesn't hurt (#35). */
	private boolean softLanding;
	private boolean ejected;

	public EnemyDva(EntityType<? extends EnemyDva> type, Level level) {
		super(type, level);
	}

	public static net.minecraft.world.entity.ai.attributes.AttributeSupplier.Builder createAttributes() {
		return attributes(MECH_HEALTH + MECH_ARMOR, dev.overcraft.hero.OwMovement.RUN_SPEED);
	}

	@Override
	public Hero hero() {
		return Hero.DVA;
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
		return Items.IRON_INGOT;
	}

	@Override
	protected @Nullable SoundEvent sound(String name) {
		return thirdPerson(DvaSounds::of, name);
	}

	@Override
	protected boolean steersItself() {
		return boost >= 0;
	}

	@Override
	public boolean causeFallDamage(double fallDistance, float damageModifier, DamageSource damageSource) {
		return !softLanding && super.causeFallDamage(fallDistance, damageModifier, damageSource);
	}

	@Override
	public void aiStep() {
		super.aiStep();
		if (!(level() instanceof ServerLevel level)) {
			return;
		}
		if (wait > 0) {
			wait--;
		}
		if (boostCooldown > 0) {
			boostCooldown--;
		}
		if (boost >= 0) {
			fly(level);
		} else if (softLanding && onGround()) {
			softLanding = false;
		}
		int state = boost >= 0 ? Dva.MODE_BOOSTING : 0;
		if (getAttachedOrElse(HeroManager.DVA_STATE, 0) != state) {
			// her thrusters' flames and roar (DvaFx and client.DvaSounds read it as they read a player's)
			setAttached(HeroManager.DVA_STATE, state);
		}
	}

	@Override
	protected void targetChanged() {
		burstLeft = 0;
	}

	@Override
	protected void fight(ServerLevel level, LivingEntity target, double distance, boolean sees) {
		if (boost >= 0) {
			return;
		}
		if (sees && distance > BOOST_FROM && boostCooldown <= 0 && onGround() && !isInWater() && !isPassenger() && !Hack.silenced(this)) {
			startBoost(level);
			return;
		}
		if (wait > 0) {
			return;
		}
		if (!sees || distance > FUSION_FALLOFF_END) {
			endBurst(level);
			return;
		}
		boolean first = burstLeft <= 0;
		if (first) {
			burstLeft = BURST;
		}
		volley(level, target, first);
		wait = Ow.ticks(FUSION_INTERVAL);
		if (--burstLeft <= 0) {
			play(level, "fusion.fire_end", getEyePosition(), 100);
			wait += pause();
		}
	}

	/** A burst cut short (its target gone out of sight): the cannons spin down. */
	private void endBurst(ServerLevel level) {
		if (burstLeft > 0) {
			burstLeft = 0;
			play(level, "fusion.fire_end", getEyePosition(), 100);
		}
	}

	/**
	 * One volley (FusionCannons.volley, cut down): the aim off by the difficulty's spread, then her 11 pellets around it, what hits one
	 * creature summed into one blow, its armor taking its own off each pellet.
	 */
	private void volley(ServerLevel level, LivingEntity target, boolean first) {
		Vec3 eye = getEyePosition();
		Vec3 look = dev.overcraft.sombra.Sombra.cone(bodyOf(target).subtract(eye).normalize(), spread(0), random);
		side = !side;
		Effects.play(level, "dva_fusion", eye, look, this, (int) Math.round(FUSION_SPREAD * 100) * 2 + (side ? 1 : 0), this);
		play(level, first ? "fusion.fire_first" : "fusion.fire", eye, 100);
		// 30 % slower while she fires: a mob's speed goes with the square of the attribute (EnemyHeroStats.speedAttribute). It runs out
		// by itself just after the last volley
		Combat.buff(this, Attributes.MOVEMENT_SPEED, SLOW, Math.sqrt(1 - FUSION_SLOW) - 1, FUSION_INTERVAL + 0.1);
		Map<LivingEntity, double[]> hits = new LinkedHashMap<>();
		Map<LivingEntity, Boolean> crits = new LinkedHashMap<>();
		Vec3 wall = null;
		for (Vec3 dir : FusionCannons.pattern(look, FUSION_SPREAD, random.nextDouble() * Math.PI * 2)) {
			Traced t = trace(level, eye, dir, FUSION_RANGE, FUSION_RADIUS, m -> FUSION_DAMAGE * FusionCannons.falloff(m));
			if (t.target() == null) {
				if (wall == null && t.block().getType() == HitResult.Type.BLOCK) {
					wall = t.at();
				}
				continue;
			}
			boolean crit = Headshot.crossed(t.target(), t.at(), dir, FUSION_RADIUS);
			double[] h = hits.computeIfAbsent(t.target(), k -> new double[2]);
			h[0] += FUSION_DAMAGE * FusionCannons.falloff(t.metres()) * (crit ? FUSION_CRIT : 1);
			h[1]++;
			crits.merge(t.target(), crit, Boolean::logicalOr);
		}
		if (wall != null) {
			play(level, "fusion.hit_block", wall, 90);
		}
		for (Map.Entry<LivingEntity, double[]> e : hits.entrySet()) {
			Shields.pellets = (int) e.getValue()[1];
			try {
				deal(e.getKey(), shotSource(null), e.getValue()[0], Blow.weapon(crits.get(e.getKey())));
			} finally {
				Shields.pellets = 1;
			}
			play(level, "fusion.hit_enemy", bodyOf(e.getKey()), 500);
		}
	}

	// ---- Boosters ----

	private void startBoost(ServerLevel level) {
		endBurst(level);
		boost = 0;
		blocked = 0;
		boostHit.clear();
		softLanding = true;
		getNavigation().stop();
		setNoGravity(true);
		Combat.animate(this, "boosters_se0");
		Vec3 at = position().add(0, 1, 0);
		play(level, "boosters.start", at, 70);
		play(level, "boosters.chirp", at, 50);
	}

	private void endBoost() {
		boost = -1;
		setNoGravity(false);
		boostCooldown = Ow.ticks(BOOST_COOLDOWN);
		if (isAlive() && !Sleep.aiHeld(this)) {
			// her thrusters stop her (ours): carried on at 12 m/s she would slide past her target, or off the edge she stopped at. Not
			// when she's held: a knock-down carries her by the push it came with
			setDeltaMovement(0, Math.min(getDeltaMovement().y, 0), 0);
			needsSync = true;
		}
		Combat.animate(this, "boosters");
	}

	/**
	 * A tick of a flight: straight at her target at her Boosters' speed, up to their 2 s. It ends when it has hit its target or reached
	 * it, at the edge of a drop, held, hacked, in water, or stuck.
	 */
	private void fly(ServerLevel level) {
		LivingEntity target = getTarget();
		if (!isAlive() || target == null || !target.isAlive() || Sleep.aiHeld(this) || Hack.silenced(this) || isPassenger() || isInWater()
			|| ++boost > Ow.ticks(BOOSTERS_TIME)) {
			endBoost();
			return;
		}
		if (boost == Ow.ticks(BOOST_CLIP)) {
			Combat.animate(this, "boosters_se1");
		}
		Vec3 to = target.position().subtract(position());
		Vec3 flat = new Vec3(to.x, 0, to.z);
		Vec3 ahead = flat.lengthSqr() < 1.0E-6 ? Vec3.directionFromRotation(0, getYRot()) : flat.normalize();
		collide(level, to.lengthSqr() < 1.0E-6 ? ahead : to.normalize(), ahead);
		blocked = horizontalCollision ? blocked + 1 : 0;
		if (boostHit.contains(target.getId()) || to.length() < BOOST_CLOSE || blocked > Ow.ticks(BOOST_STUCK)
			|| EnemyJetpackCat.floorBelow(level, this, position().add(ahead.scale(1.5)), BOOST_FLOOR) > BOOST_FLOOR) {
			endBoost();
			return;
		}
		Vec3 v = to.normalize().scale(Ow.speed(BOOSTERS_SPEED));
		setDeltaMovement(v.x, horizontalCollision ? Ow.speed(BOOST_CLIMB) : v.y, v.z);
		needsSync = true;
		resetFallDistance();
	}

	/**
	 * The collision (Boosters.hits): everyone in a 1.5 m sphere ahead of her, once a flight, thrown away from her. Through barriers, as
	 * melee is; not through a wall.
	 */
	private void collide(ServerLevel level, Vec3 look, Vec3 flat) {
		Vec3 centre = position().add(0, BOOSTERS_HIT_UP, 0).add(look.scale(BOOSTERS_HIT_AHEAD));
		for (LivingEntity e : level.getEntitiesOfClass(LivingEntity.class, new AABB(centre, centre).inflate(BOOSTERS_HIT_RADIUS + 2))) {
			if (e == this || !e.isAlive() || boostHit.contains(e.getId()) || !Allies.areaHits(this, e)
				|| e.getBoundingBox().distanceToSqr(centre) > BOOSTERS_HIT_RADIUS * BOOSTERS_HIT_RADIUS || !getSensing().hasLineOfSight(e)) {
				continue;
			}
			boostHit.add(e.getId());
			dev.overcraft.brigitte.Barrier.meleeDepth++;
			try {
				deal(e, shotSource(this), BOOSTERS_DAMAGE, BOOSTERS_BLOW);
			} finally {
				dev.overcraft.brigitte.Barrier.meleeDepth--;
			}
			if (!e.isAlive()) {
				continue;
			}
			Vec3 v = Combat.motion(e);
			if (v.y < 0) {
				// its fall cut first: the push lifts it
				e.setDeltaMovement(v.x, 0, v.z);
			}
			Vec3 away = new Vec3(e.getX() - getX(), 0, e.getZ() - getZ());
			away = away.lengthSqr() < 1.0E-4 ? flat : away.normalize();
			Combat.push(e, away.scale(Ow.speed(BOOSTERS_KNOCKBACK)).add(0, Ow.speed(BOOSTERS_KNOCKBACK_UP), 0), this, BOOSTERS_BLOW.by(hero()));
		}
	}

	// ---- the ejection ----

	/**
	 * Her MEKA destroyed: she's out of it (once). Not when it fell out of the world or was /kill-ed (ours: both damages pass
	 * invulnerability, and /kill should clear her); leaving at day is a discard and never gets here.
	 */
	@Override
	public void die(DamageSource source) {
		boolean first = !dead && !isRemoved();
		super.die(source);
		if (first && dead && !ejected && level() instanceof ServerLevel level && !source.is(DamageTypeTags.BYPASSES_INVULNERABILITY)) {
			ejected = true;
			eject(level, source);
		}
	}

	private void eject(ServerLevel level, DamageSource source) {
		play(level, "wreck", position(), 70);
		play(level, "wreck.chirp", position(), 50);
		EnemyDvaPilot pilot = OcEntities.ENEMY_DVA_PILOT.create(level, EntitySpawnReason.CONVERSION);
		if (pilot == null) {
			return;
		}
		pilot.snapTo(getX(), getY(), getZ(), getYRot(), 0);
		pilot.setYHeadRot(getYHeadRot());
		if (isPersistenceRequired()) {
			pilot.setPersistenceRequired();
		}
		if (hasCustomName()) {
			pilot.setCustomName(getCustomName());
		}
		pilot.eject(Vec3.directionFromRotation(0, getYRot()).scale(-1));
		level.addFreshEntity(pilot);
		LivingEntity target = getTarget() != null ? getTarget() : source.getEntity() instanceof LivingEntity killer ? killer : null;
		if (target != null && target.isAlive() && Allies.canHurt(pilot, target) && pilot.canAttack(target)) {
			pilot.setTarget(target);
		}
		play(level, "eject", position(), 70);
	}

	/** Loaded from a save she's not in a flight: its state isn't saved but NoGravity is (as EnemyPharah's). */
	@Override
	protected void readAdditionalSaveData(net.minecraft.world.level.storage.ValueInput input) {
		super.readAdditionalSaveData(input);
		boost = -1;
		setNoGravity(false);
	}
}
