package dev.overcraft.entity.enemy;

import dev.overcraft.Ow;
import dev.overcraft.hero.Allies;
import dev.overcraft.hero.Barriers;
import dev.overcraft.hero.Blow;
import dev.overcraft.hero.Combat;
import dev.overcraft.hero.Effects;
import dev.overcraft.hero.Headshot;
import dev.overcraft.hero.Hero;
import dev.overcraft.hero.Sleep;
import dev.overcraft.illari.Illari;
import dev.overcraft.sombra.Hack;
import net.minecraft.core.particles.DustParticleOptions;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;

import static dev.overcraft.illari.IllariStats.AMMO;
import static dev.overcraft.illari.IllariStats.BEAM_HEAL;
import static dev.overcraft.illari.IllariStats.BEAM_RANGE;
import static dev.overcraft.illari.IllariStats.CHARGE_TIME;
import static dev.overcraft.illari.IllariStats.CRIT;
import static dev.overcraft.illari.IllariStats.ENERGY;
import static dev.overcraft.illari.IllariStats.ENERGY_DRAIN;
import static dev.overcraft.illari.IllariStats.ENERGY_EMPTY_DELAY;
import static dev.overcraft.illari.IllariStats.ENERGY_REGEN;
import static dev.overcraft.illari.IllariStats.ENERGY_REGEN_DELAY;
import static dev.overcraft.illari.IllariStats.MUZZLE_AHEAD;
import static dev.overcraft.illari.IllariStats.MUZZLE_RIGHT;
import static dev.overcraft.illari.IllariStats.MUZZLE_UP;
import static dev.overcraft.illari.IllariStats.OUTBURST_AT;
import static dev.overcraft.illari.IllariStats.OUTBURST_AWAY;
import static dev.overcraft.illari.IllariStats.OUTBURST_CAST;
import static dev.overcraft.illari.IllariStats.OUTBURST_COOLDOWN;
import static dev.overcraft.illari.IllariStats.OUTBURST_DAMAGE;
import static dev.overcraft.illari.IllariStats.OUTBURST_EDGE;
import static dev.overcraft.illari.IllariStats.OUTBURST_FULL;
import static dev.overcraft.illari.IllariStats.OUTBURST_RADIUS;
import static dev.overcraft.illari.IllariStats.OUTBURST_UP;
import static dev.overcraft.illari.IllariStats.RECOVERY;
import static dev.overcraft.illari.IllariStats.RELOAD;
import static dev.overcraft.illari.IllariStats.SHOT_RADIUS;

/**
 * Enemy Illari (#202): fully charged Solar Rifle shots (hitscan, 75 with her falloff, x1.5 on the head: Illari.chargedDamage), each
 * after her recovery and full charge and a pause. Outburst when its target gets close: everyone near is hurt and thrown back and she
 * leaps away, landing unhurt. Her healing beam on a hurt monster near her while her 3 s of it lasts, then back to shooting while it
 * comes back. No Healing Pylon, no Captive Sun.
 */
public class EnemyIllari extends EnemyHeroEntity {
	/** What she or he keeps from a target, m (ours). */
	private static final double NEAR = 8, FAR = 25;
	/** She holds her fire past this, m (ours, as enemy Cassidy's; hers is 200: IllariStats.SHOT_RANGE). */
	private static final double REACH = 60;
	/** Outburst once her target is this close, m (ours: a sword's reach and a couple of steps, well inside its 8 m). */
	private static final double OUTBURST_WITHIN = 5;
	/** The room her leap needs, m (ours: about what it carries a creature under Minecraft's gravity); with less she goes straight up. */
	private static final double LEAP_ROOM = 6;
	private static final Blow RIFLE_BLOW = Blow.weapon(false);
	private static final Blow OUTBURST_BLOW = Blow.ability("outburst");
	/** Her beam's dust, as the player's (Illari's own). */
	private static final DustParticleOptions BEAM_DUST = new DustParticleOptions(0xFFE7A8, 0.6f);

	private int ammo = AMMO;
	private int shotWait = Ow.ticks(CHARGE_TIME);
	private int reload = -1;
	private int outburstCooldown;
	/** Ticks into Outburst (-1: none): the blast comes 0.2 s in (IllariStats.OUTBURST_AT). */
	private int outburst = -1;
	/** Thrown up by her own Outburst: no fall damage until she lands (EnemyHeroStats.asheLaunchHeld's rule). */
	private boolean launched;
	private int launchedFor;
	private boolean launchAirborne;
	/** The healing beam: on, held by this tick's fight, whom it's on, its energy, and whether it ran dry (then not until full, as hers). */
	private boolean beaming;
	private boolean beamHeld;
	private int beamOn = -1;
	private double energy = ENERGY;
	private int energyWait;
	private boolean emptied;

	public EnemyIllari(EntityType<? extends EnemyIllari> type, Level level) {
		super(type, level);
	}

	public static net.minecraft.world.entity.ai.attributes.AttributeSupplier.Builder createAttributes() {
		return attributes(dev.overcraft.illari.IllariStats.HEALTH, dev.overcraft.hero.OwMovement.RUN_SPEED);
	}

	@Override
	public Hero hero() {
		return Hero.ILLARI;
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
		return Items.SUNFLOWER;
	}

	@Override
	protected @Nullable SoundEvent sound(String name) {
		return thirdPerson(dev.overcraft.illari.IllariSounds::of, name);
	}

	@Override
	public boolean causeFallDamage(double fallDistance, float damageModifier, DamageSource damageSource) {
		return !launched && super.causeFallDamage(fallDistance, damageModifier, damageSource);
	}

	@Override
	public void aiStep() {
		super.aiStep();
		if (!(level() instanceof ServerLevel level)) {
			return;
		}
		boolean held = !isAlive() || Sleep.aiHeld(this);
		if (outburstCooldown > 0) {
			outburstCooldown--;
		}
		if (launched) {
			launchedFor++;
			launchAirborne |= !onGround();
			launched = EnemyHeroStats.asheLaunchHeld(launchAirborne, onGround(), launchedFor);
		}
		if (reload >= 0 && ++reload >= Ow.ticks(RELOAD)) {
			reload = -1;
			ammo = AMMO;
		}
		if (outburst >= 0) {
			if (held || outburst < Ow.ticks(OUTBURST_AT) && Hack.silenced(this)) {
				// asleep, stunned or hacked before it burst: gone, its cooldown spent
				outburst = -1;
			} else if (++outburst == Ow.ticks(OUTBURST_AT)) {
				burst(level);
			} else if (outburst >= Ow.ticks(OUTBURST_CAST)) {
				outburst = -1;
			}
		}
		// her fight keeps the beam on tick by tick: one that didn't (her target gone, her AI held) lets it go
		if (beaming && (!beamHeld || held)) {
			endBeam(level);
		}
		beamHeld = false;
		if (!beaming) {
			if (energyWait > 0) {
				energyWait--;
			} else if (energy < ENERGY) {
				energy = Math.min(ENERGY, energy + ENERGY_REGEN / 20);
				emptied &= energy < ENERGY;
			}
		}
	}

	/** A new target or none: an Outburst that hasn't burst is dropped and its cooldown given back (ours, as Ashe's Coach Gun). */
	@Override
	protected void targetChanged() {
		if (outburst >= 0 && outburst < Ow.ticks(OUTBURST_AT)) {
			outburst = -1;
			outburstCooldown = 0;
		}
	}

	@Override
	protected void fight(ServerLevel level, LivingEntity target, double distance, boolean sees) {
		if (shotWait > 0) {
			shotWait--;
		}
		if (outburst >= 0) {
			return;
		}
		if (sees && distance <= OUTBURST_WITHIN && outburstCooldown <= 0 && onGround() && !isPassenger() && !Hack.silenced(this)) {
			outburst = 0;
			outburstCooldown = Ow.ticks(OUTBURST_COOLDOWN);
			Combat.animate(this, "outburst");
			play(level, "outburst", getEyePosition(), 60);
			return;
		}
		if (reload >= 0) {
			return;
		}
		LivingEntity friend = emptied || energy <= 0 ? null : hurtFriend(level, BEAM_RANGE);
		if (friend != null && friend.distanceTo(this) <= BEAM_RANGE) {
			beam(level, friend);
			return;
		}
		if (shotWait > 0 || !sees || distance > REACH) {
			return;
		}
		shot(level, target);
		ammo--;
		shotWait = Ow.ticks(RECOVERY + CHARGE_TIME) + pause();
		if (ammo <= 0) {
			reload = 0;
			Combat.animate(this, "reload");
			play(level, "reload", getEyePosition(), 30);
			Effects.play(level, "illari_reload", getEyePosition(), Vec3.ZERO, this, 0, this);
		}
	}

	/** One fully charged shot (her Illari.shot, cut down). */
	private void shot(ServerLevel level, LivingEntity target) {
		Vec3 eye = getEyePosition();
		Vec3 look = bodyOf(target).subtract(eye).normalize();
		// her rifle has no spread (IllariStats): the difficulty's alone
		Vec3 dir = dev.overcraft.sombra.Sombra.cone(look, spread(0), random);
		Traced t = trace(level, eye, dir, REACH, SHOT_RADIUS, m -> Illari.chargedDamage(1) * Illari.falloff(m));
		Combat.animate(this, "fire");
		play(level, "rifle.fire", eye, 80);
		if (t.target() != null) {
			boolean crit = Headshot.crossed(t.target(), t.at(), dir, SHOT_RADIUS);
			deal(t.target(), shotSource(null), Illari.chargedDamage(1) * Illari.falloff(t.metres()) * (crit ? CRIT : 1), RIFLE_BLOW.crit(crit));
			play(level, "rifle.hit_enemy", t.at(), 60);
		} else if (t.block().getType() == HitResult.Type.BLOCK) {
			play(level, "rifle.hit_world", t.at(), 30);
		}
		Vec3 from = fromEyes(look, MUZZLE_RIGHT, MUZZLE_UP, MUZZLE_AHEAD);
		Effects.play(level, "illari_shot", from, t.at().subtract(from), this, 0, this);
		Effects.play(level, "illari_hit", t.at(), Vec3.ZERO, null, 0, this);
	}

	// ---- Outburst ----

	/** Outburst (her Illari.outburst, cut down: no Sunburn): everyone she may hurt within 8 m is hurt and thrown back, and she leaps away. */
	private void burst(ServerLevel level) {
		Vec3 at = getBoundingBox().getCenter();
		for (LivingEntity e : level.getEntitiesOfClass(LivingEntity.class, getBoundingBox().inflate(OUTBURST_RADIUS))) {
			double d = Math.sqrt(e.getBoundingBox().distanceToSqr(at));
			if (e == this || d > OUTBURST_RADIUS || !e.isAlive() || !Allies.areaHits(this, e) || !Combat.inSight(level, at, e, this)
				|| Barriers.between(level, at, e.getBoundingBox().getCenter(), this) != null || dev.overcraft.brigitte.Barrier.shields(e, this, at)) {
				continue;
			}
			deal(e, blastSource(this), OUTBURST_DAMAGE, OUTBURST_BLOW);
			double share = Illari.share(d, OUTBURST_FULL, OUTBURST_RADIUS, OUTBURST_EDGE);
			Vec3 away = new Vec3(e.getX() - at.x, 0, e.getZ() - at.z);
			away = away.lengthSqr() < 1.0E-6 ? Vec3.ZERO : away.normalize();
			Combat.push(e, away.scale(Ow.speed(OUTBURST_AWAY * share)).add(0, Ow.speed(OUTBURST_UP * share), 0), this, OUTBURST_BLOW.by(hero()));
			if (!(e instanceof Player)) {
				// off the ground at once, or Minecraft's ground friction eats the push (as her own does)
				e.setOnGround(false);
			}
			play(level, "outburst.hit_enemy", e.getBoundingBox().getCenter(), 30);
		}
		Effects.play(level, "illari_outburst", position(), Vec3.ZERO, null, 0, this);
		// away from her target where there's room and ground to come down on, else straight up
		LivingEntity target = getTarget();
		Vec3 from = target == null ? Vec3.directionFromRotation(0, getYRot()).scale(-1) : position().subtract(target.position());
		Vec3 way = EnemySombra.bestWay(this, level, from, LEAP_ROOM, false).subtract(position());
		boolean room = way.horizontalDistance() >= LEAP_ROOM - 0.5;
		getNavigation().stop();
		Combat.launch(this, Illari.outburstVelocity(room ? way.x : 0, room ? way.z : 0, false).scale(1 / 20.0), null, OUTBURST_BLOW.by(hero()));
		setOnGround(false);
		launched = true;
		launchedFor = 0;
		launchAirborne = false;
		resetFallDistance();
	}

	// ---- the healing beam ----

	/** A tick of her beam on {@code friend}, turned to them. */
	private void beam(ServerLevel level, LivingEntity friend) {
		beamHeld = true;
		if (!beaming) {
			beaming = true;
			beamOn = -1;
			Combat.animate(this, "beam");
			play(level, "beam.start", getEyePosition(), 40);
		}
		lookAt(friend, 30, 30);
		getLookControl().setLookAt(friend, 30, 30);
		energy = Math.max(0, energy - ENERGY_DRAIN / 20);
		energyWait = Ow.ticks(ENERGY_REGEN_DELAY);
		mend(friend, BEAM_HEAL / 20);
		Vec3 to = friend.getBoundingBox().getCenter();
		if (beamOn != friend.getId()) {
			beamOn = friend.getId();
			play(level, "beam.hit", to, 30);
		}
		if (tickCount % 2 == 0) {
			Vec3 from = fromEyes(to.subtract(getEyePosition()).normalize(), MUZZLE_RIGHT, MUZZLE_UP, MUZZLE_AHEAD);
			Vec3 line = to.subtract(from);
			int n = (int) Math.clamp(line.length() / 0.6, 1, 40);
			for (int k = 1; k <= n; k++) {
				Vec3 p = from.add(line.scale(k / (double) n));
				level.sendParticles(BEAM_DUST, p.x, p.y, p.z, 1, 0, 0, 0, 0);
			}
		}
		if (energy <= 0) {
			emptied = true;
			endBeam(level);
			energyWait = Ow.ticks(ENERGY_EMPTY_DELAY);
		}
	}

	private void endBeam(ServerLevel level) {
		beaming = false;
		// (her rifle charges again from here)
		shotWait = Math.max(shotWait, Ow.ticks(CHARGE_TIME));
		Combat.animate(this, "beam_end");
		play(level, "beam.stop", getEyePosition(), 40);
	}
}
