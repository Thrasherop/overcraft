package dev.overcraft.entity.enemy;

import dev.overcraft.Ow;
import dev.overcraft.dva.DvaSounds;
import dev.overcraft.entity.LightGunShotEntity;
import dev.overcraft.hero.Allies;
import dev.overcraft.hero.Blow;
import dev.overcraft.hero.Combat;
import dev.overcraft.hero.Effects;
import dev.overcraft.hero.Headshot;
import dev.overcraft.hero.Hero;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;

import static dev.overcraft.dva.DvaStats.EJECT_BACK;
import static dev.overcraft.dva.DvaStats.EJECT_IMMUNE;
import static dev.overcraft.dva.DvaStats.EJECT_UP;
import static dev.overcraft.dva.DvaStats.LIGHT_GUN_AMMO;
import static dev.overcraft.dva.DvaStats.LIGHT_GUN_CRIT;
import static dev.overcraft.dva.DvaStats.LIGHT_GUN_DAMAGE;
import static dev.overcraft.dva.DvaStats.LIGHT_GUN_RATE;
import static dev.overcraft.dva.DvaStats.LIGHT_GUN_RELOAD;
import static dev.overcraft.dva.DvaStats.LIGHT_GUN_SPEED;
import static dev.overcraft.dva.DvaStats.PILOT_HEALTH;

/**
 * Enemy D.Va on foot (#202), out of her destroyed MEKA ({@link EnemyDva#die}): her Light Gun's rounds (her own LightGunShotEntity: 14, x2
 * on the head, 50 m/s; 7 a second, 20 to the magazine, 1.4 s to reload: DvaStats) in bursts with pauses (ours). Thrown up and back as
 * she leaves it, unhurt for her 0.4 s. She calls no new mech. Drops iron nuggets (ours).
 */
public class EnemyDvaPilot extends EnemyHeroEntity {
	/** What she keeps from a target, m (ours: further off than in the mech, she's 175 health). */
	private static final double NEAR = 5, FAR = 14;
	/** Rounds in a burst (ours: 0.7 s of fire, then pause()). */
	private static final int BURST = 5;
	/** Her gun's muzzle from her eyes (LightGun's). */
	private static final double MUZZLE_RIGHT = 0.16, MUZZLE_UP = -0.11, MUZZLE_AHEAD = 0.71;
	/** How far back an ejection carries her, m, and the deepest drop it may carry her over, m (ours: past it, straight up). */
	private static final double EJECT_REACH = 2.5, EJECT_FLOOR = 4;
	/** A throw that hasn't left the ground in this many ticks is over (ours). */
	private static final int THROW_TICKS = 4;

	private int ammo = LIGHT_GUN_AMMO;
	private double recovery;
	private int burstLeft;
	private int pauseLeft;
	private int reload = -1;
	private int immune;
	/** Ticks since she was thrown out of the mech, until she lands (-1: not): that fall doesn't hurt. */
	private int thrown = -1;

	public EnemyDvaPilot(EntityType<? extends EnemyDvaPilot> type, Level level) {
		super(type, level);
	}

	public static net.minecraft.world.entity.ai.attributes.AttributeSupplier.Builder createAttributes() {
		return attributes(PILOT_HEALTH, dev.overcraft.hero.OwMovement.RUN_SPEED);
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
		return Items.IRON_NUGGET;
	}

	@Override
	protected @Nullable SoundEvent sound(String name) {
		return thirdPerson(DvaSounds::of, name);
	}

	/** Out of the mech: up, and {@code back} (level, away from where it faced) unless that's over a drop. */
	void eject(Vec3 back) {
		immune = Ow.ticks(EJECT_IMMUNE);
		thrown = 0;
		boolean floor = EnemyJetpackCat.floorBelow(level(), this, position().add(back.scale(EJECT_REACH)), EJECT_FLOOR) <= EJECT_FLOOR;
		setDeltaMovement(back.scale(floor ? Ow.speed(EJECT_BACK) : 0).add(0, Ow.speed(EJECT_UP), 0));
		needsSync = true;
	}

	@Override
	public boolean isInvulnerableTo(ServerLevel level, DamageSource source) {
		return immune > 0 && !source.is(DamageTypeTags.BYPASSES_INVULNERABILITY) || super.isInvulnerableTo(level, source);
	}

	@Override
	public boolean causeFallDamage(double fallDistance, float damageModifier, DamageSource damageSource) {
		return thrown < 0 && super.causeFallDamage(fallDistance, damageModifier, damageSource);
	}

	@Override
	public void aiStep() {
		super.aiStep();
		if (level().isClientSide()) {
			return;
		}
		if (immune > 0) {
			immune--;
		}
		if (thrown >= 0 && ++thrown > THROW_TICKS && (onGround() || isInWater())) {
			thrown = -1;
		}
		recovery = Math.max(0, recovery - 1);
		if (reload >= 0 && ++reload >= Ow.ticks(LIGHT_GUN_RELOAD)) {
			reload = -1;
			ammo = LIGHT_GUN_AMMO;
		}
	}

	@Override
	protected void targetChanged() {
		burstLeft = 0;
	}

	@Override
	protected void fight(ServerLevel level, LivingEntity target, double distance, boolean sees) {
		if (reload >= 0) {
			return;
		}
		if (pauseLeft > 0) {
			pauseLeft--;
			return;
		}
		if (!sees) {
			burstLeft = 0;
			return;
		}
		if (recovery >= 1) {
			return;
		}
		if (burstLeft <= 0) {
			burstLeft = BURST;
		}
		round(level, target);
		ammo--;
		burstLeft--;
		// 7 a second (LIGHT_GUN_RATE), the fraction kept
		recovery += 20 / LIGHT_GUN_RATE;
		if (ammo <= 0) {
			reload = 0;
			burstLeft = 0;
			Combat.animate(this, "reload");
			play(level, "gun.reload", getEyePosition(), 45);
		} else if (burstLeft <= 0) {
			pauseLeft = pause();
		}
	}

	/** One round at {@code target}; hers has no spread: the difficulty's alone. */
	private void round(ServerLevel level, LivingEntity target) {
		Vec3 look = bodyOf(target).subtract(getEyePosition()).normalize();
		Vec3 from = fromEyes(look, MUZZLE_RIGHT, MUZZLE_UP, MUZZLE_AHEAD);
		Vec3 to = bodyOf(target).subtract(from);
		// (a target nearer than the muzzle: along her look, not backwards)
		Vec3 dir = dev.overcraft.sombra.Sombra.cone(to.dot(look) < 0.2 ? look : to.normalize(), spread(0), random);
		LightGunShotEntity shot = new LightGunShotEntity(this, level);
		shot.launch(from, dir, Ow.speed(LIGHT_GUN_SPEED));
		level.addFreshEntity(shot);
		Combat.animate(this, "fire");
		play(level, "gun.fire", from, 60);
	}

	/** One of her rounds hit {@code entity} at {@code at} (LightGunShotEntity): 14, x2 on the head. */
	public void roundHit(LightGunShotEntity shot, Entity entity, Vec3 at) {
		if (!(shot.level() instanceof ServerLevel level)) {
			return;
		}
		if (entity instanceof LivingEntity target && target.isAlive() && Allies.canHurt(this, target)) {
			boolean crit = Headshot.crossed(target, at, shot.getDeltaMovement(), shot.hitRadius());
			deal(target, shotSource(shot), LIGHT_GUN_DAMAGE * (crit ? LIGHT_GUN_CRIT : 1), Blow.weapon(crit));
			play(level, "gun.hit", at, 200);
		}
		Effects.play(level, "dva_light_hit", at, Vec3.ZERO, null, 0, this);
	}
}
