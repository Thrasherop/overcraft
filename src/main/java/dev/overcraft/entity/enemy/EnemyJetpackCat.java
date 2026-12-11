package dev.overcraft.entity.enemy;

import dev.overcraft.Overcraft;
import dev.overcraft.Ow;
import dev.overcraft.entity.PawEntity;
import dev.overcraft.hero.Allies;
import dev.overcraft.hero.Blow;
import dev.overcraft.hero.Combat;
import dev.overcraft.hero.Effects;
import dev.overcraft.hero.Headshot;
import dev.overcraft.hero.Hero;
import dev.overcraft.hero.Sleep;
import dev.overcraft.sombra.Hack;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.tags.FluidTags;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.monster.Enemy;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;

import static dev.overcraft.jetpackcat.JetpackCatStats.AMMO;
import static dev.overcraft.jetpackcat.JetpackCatStats.FLY_SPEED;
import static dev.overcraft.jetpackcat.JetpackCatStats.HEALTH;
import static dev.overcraft.jetpackcat.JetpackCatStats.PAW_CRIT;
import static dev.overcraft.jetpackcat.JetpackCatStats.PAW_SPREAD_FAR;
import static dev.overcraft.jetpackcat.JetpackCatStats.PAW_SPREAD_NEAR;
import static dev.overcraft.jetpackcat.JetpackCatStats.PROJECTILE_SPEED;
import static dev.overcraft.jetpackcat.JetpackCatStats.PURR_COOLDOWN;
import static dev.overcraft.jetpackcat.JetpackCatStats.PURR_HEAL;
import static dev.overcraft.jetpackcat.JetpackCatStats.PURR_PULSES;
import static dev.overcraft.jetpackcat.JetpackCatStats.PURR_PULSE_GAP;
import static dev.overcraft.jetpackcat.JetpackCatStats.PURR_RADIUS;
import static dev.overcraft.jetpackcat.JetpackCatStats.PURR_SELF_HEAL;
import static dev.overcraft.jetpackcat.JetpackCatStats.RANGE;
import static dev.overcraft.jetpackcat.JetpackCatStats.RELOAD;
import static dev.overcraft.jetpackcat.JetpackCatStats.VOLLEY_TIME;

/**
 * Enemy Jetpack Cat (#202): her Biotic Pawjectiles (her own PawEntity: four paws of 4 and the centre's 8, 60 m/s, a volley each 1/4.48 s,
 * 24 then her 1.25 s reload: JetpackCatStats) in bursts with pauses (ours), hurting who she fights and mending a monster in the way. She
 * flies in a fight, about 3.5 m up, then comes down to rest on the ground, in a sword's reach (the times ours). Purr when a monster near
 * her is hurt, or she is: its four pulses heal (EnemyHeroStats.HEAL_SHARE of it), without the cast's damage and push (ours). No Lifeline,
 * Frenetic Flight or Catnapper. Drops cod (ours).
 */
public class EnemyJetpackCat extends EnemyHeroEntity {
	/** What she keeps from a target, m (ours). */
	private static final double NEAR = 5, FAR = 14;
	/** Volleys in a burst (ours: 0.9 s of fire, then pause()). */
	private static final int BURST = 4;
	/** How high over the ground she flies, m, and how fast she climbs and comes down, m/s (ours). */
	private static final double HEIGHT = 3.5, CLIMB = 3, DESCENT = 3;
	/** How hard she eases back to that height (a share of the gap a tick: EnemyPharah's), and how fast she circles in range, m/s (ours). */
	private static final double HEIGHT_EASE = 0.15, CIRCLE = 2;
	/** In the air this long, then on the ground this long, s (ours: a player with a sword gets a turn). */
	private static final double FLY_TIME = 9, REST_TIME = 4;
	/** Her target out of sight this long and she comes down to walk to it, s (ours: the ground has a path, the air doesn't). */
	private static final double LOST_TIME = 2;
	/** She flies over nothing deeper than this, m (ours): at a ravine or the void she turns back. */
	private static final double FLOOR = 8;
	/** She purrs for herself under this share of her health (ours). */
	private static final double PURR_SELF_UNDER = 0.6;
	/** Her paws from her eyes: to the side and down, m (JetpackCat.volley's). */
	private static final double PAW_SIDE = 0.25, PAW_DOWN = 0.25;

	private static final int GROUND = 0, HOVER = 1, DOWN = 2;

	private int flight = GROUND;
	private int flightTicks;
	private int groundTicks = Ow.ticks(REST_TIME);
	private int unseen;
	private int circle = 1;
	/** The last place in the air with ground under it: where she turns back to. */
	private @Nullable Vec3 overFloor;

	private int ammo = AMMO;
	private double recovery;
	private int burstLeft;
	private int pauseLeft;
	private int reload = -1;
	private boolean rightPaw;
	/** Ticks into a Purr (-1: none). */
	private int purr = -1;
	private int purrCooldown;
	/** When one of her shots' hits was last heard (game time). */
	private long heardAt;

	public EnemyJetpackCat(EntityType<? extends EnemyJetpackCat> type, Level level) {
		super(type, level);
	}

	public static net.minecraft.world.entity.ai.attributes.AttributeSupplier.Builder createAttributes() {
		return attributes(HEALTH, dev.overcraft.hero.OwMovement.RUN_SPEED);
	}

	@Override
	public Hero hero() {
		return Hero.JETPACK_CAT;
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
		return Items.COD;
	}

	/** (Her sounds have no lookup by name of their own: OcSounds registers them as "jetpack_cat." + name.) */
	@Override
	protected @Nullable SoundEvent sound(String name) {
		return thirdPerson(n -> BuiltInRegistries.SOUND_EVENT.getValue(Overcraft.id("jetpack_cat." + n)), name);
	}

	@Override
	protected boolean steersItself() {
		return flight != GROUND;
	}

	/** No fall hurts her (ours): she has a jetpack, and drops out of the air when she's held. */
	@Override
	public boolean causeFallDamage(double fallDistance, float damageModifier, DamageSource damageSource) {
		return false;
	}

	@Override
	public void aiStep() {
		super.aiStep();
		if (!(level() instanceof ServerLevel level)) {
			return;
		}
		recovery = Math.max(0, recovery - 1);
		if (purrCooldown > 0) {
			purrCooldown--;
		}
		if (reload >= 0 && ++reload >= Ow.ticks(RELOAD)) {
			reload = -1;
			ammo = AMMO;
		}
		purr(level);
		fly();
	}

	// ---- flying ----

	/** Her flight's tick: up when rested and fighting, down when her time is up, her target gone or unseen, or in water. */
	private void fly() {
		if (flight != GROUND && (!isAlive() || Sleep.aiHeld(this) || isPassenger())) {
			// held or dead her jetpack is off: her gravity is back, and she's on the ground when she wakes
			land();
			return;
		}
		LivingEntity target = getTarget();
		boolean fighting = target != null && target.isAlive();
		switch (flight) {
			case GROUND -> {
				groundTicks++;
				if (fighting && unseen == 0 && groundTicks >= Ow.ticks(REST_TIME) && onGround() && !isInWater() && !isPassenger()
					&& !Sleep.aiHeld(this)) {
					flight = HOVER;
					flightTicks = 0;
					overFloor = position();
					setNoGravity(true);
				}
			}
			case HOVER -> {
				if (++flightTicks >= Ow.ticks(FLY_TIME) || !fighting || unseen >= Ow.ticks(LOST_TIME) || isInWater()) {
					flight = DOWN;
				}
				steer(target, flight == DOWN);
			}
			case DOWN -> {
				if (onGround() || isInWater()) {
					land();
				} else {
					steer(target, true);
				}
			}
			default -> {
			}
		}
	}

	private void land() {
		flight = GROUND;
		groundTicks = 0;
		setNoGravity(false);
	}

	/**
	 * Her speed for the next tick in the air: to her height (or {@code down}), toward her target or back to keep her range, else
	 * circling it. Only where there's ground under her: knocked out past it, she goes back to where there was.
	 */
	private void steer(@Nullable LivingEntity target, boolean down) {
		double height = floorBelow(level(), this, position(), FLOOR);
		Vec3 flat = Vec3.ZERO;
		double up;
		if (height > FLOOR && overFloor != null) {
			Vec3 back = new Vec3(overFloor.x - getX(), 0, overFloor.z - getZ());
			if (back.lengthSqr() > 0.1) {
				flat = back.normalize().scale(Ow.speed(FLY_SPEED));
				up = Math.clamp((overFloor.y - getY()) * HEIGHT_EASE, 0, Ow.speed(CLIMB));
			} else {
				// there, and the ground is gone (dug away): down, to whatever there is
				up = -Ow.speed(DESCENT);
			}
		} else {
			overFloor = position();
			up = down ? -Ow.speed(DESCENT) : Math.clamp((HEIGHT - height) * HEIGHT_EASE, -Ow.speed(DESCENT), Ow.speed(CLIMB));
			if (!down && target != null) {
				flat = drift(target);
				if (flat.lengthSqr() > 0 && floorBelow(level(), this, position().add(flat.normalize().scale(1.5)), FLOOR) > FLOOR) {
					flat = Vec3.ZERO;
					circle = -circle;
				}
			}
		}
		setDeltaMovement(flat.x, up, flat.z);
		needsSync = true;
		resetFallDistance();
	}

	private Vec3 drift(LivingEntity target) {
		Vec3 to = new Vec3(target.getX() - getX(), 0, target.getZ() - getZ());
		double d = to.length();
		if (d < 1.0E-3) {
			return Vec3.ZERO;
		}
		to = to.scale(1 / d);
		if (d > FAR || unseen > 0) {
			return to.scale(Ow.speed(FLY_SPEED));
		}
		if (d < NEAR) {
			return to.scale(-Ow.speed(FLY_SPEED));
		}
		if (horizontalCollision) {
			circle = -circle;
		}
		return new Vec3(-to.z, 0, to.x).scale(circle * Ow.speed(CIRCLE));
	}

	/**
	 * How far {@code at} (feet) is over something to stand on or swim in, m, looking {@code reach} down; infinite when there's nothing
	 * there, or lava. (EnemyDva's Boosters and the pilot's ejection ask too.)
	 */
	static double floorBelow(Level level, Entity who, Vec3 at, double reach) {
		BlockHitResult hit = dev.overcraft.hero.Rays.clip(level, new ClipContext(at.add(0, 0.1, 0), at.add(0, -reach - 0.1, 0),
			ClipContext.Block.COLLIDER, ClipContext.Fluid.ANY, who));
		if (hit.getType() == HitResult.Type.MISS || level.getFluidState(hit.getBlockPos()).is(FluidTags.LAVA)) {
			return Double.POSITIVE_INFINITY;
		}
		// (0.1 over the feet to 0.1 past the reach: a floor just there still counts)
		return Math.min(reach, at.y - hit.getLocation().y);
	}

	/** Loaded from a save she's on the ground: her flight isn't saved but NoGravity is (EnemyPharah's lesson). */
	@Override
	protected void readAdditionalSaveData(net.minecraft.world.level.storage.ValueInput input) {
		super.readAdditionalSaveData(input);
		flight = GROUND;
		setNoGravity(false);
	}

	// ---- her pawjectiles ----

	@Override
	protected void targetChanged() {
		burstLeft = 0;
		unseen = 0;
	}

	@Override
	protected void fight(ServerLevel level, LivingEntity target, double distance, boolean sees) {
		unseen = sees ? 0 : unseen + 1;
		// (asked every tick, so it's never one from before her cooldown)
		LivingEntity hurt = hurtFriend(level, PURR_RADIUS);
		if (purr < 0 && purrCooldown <= 0 && !Hack.silenced(this) && (hurt != null || getHealth() < getMaxHealth() * PURR_SELF_UNDER)) {
			startPurr(level);
		}
		if (reload >= 0) {
			return;
		}
		if (pauseLeft > 0) {
			pauseLeft--;
			return;
		}
		if (!sees || distance > RANGE) {
			burstLeft = 0;
			return;
		}
		if (recovery >= 1) {
			return;
		}
		if (burstLeft <= 0) {
			burstLeft = BURST;
		}
		volley(level, target);
		ammo--;
		burstLeft--;
		// 4.48 a second (VOLLEY_TIME), the fraction kept
		recovery += 20 * VOLLEY_TIME;
		if (ammo <= 0) {
			reload = 0;
			burstLeft = 0;
			Combat.animate(this, "reload");
			play(level, "reload", getEyePosition(), 16);
		} else if (burstLeft <= 0) {
			pauseLeft = pause();
		}
	}

	/** A volley (JetpackCat.volley): four paws in an arc over the aim and the centre shot under it, from one paw, then the other. */
	private void volley(ServerLevel level, LivingEntity target) {
		rightPaw = !rightPaw;
		Vec3 eye = getEyePosition();
		// the whole volley off by the difficulty's spread, not each shot by its own
		Vec3 aim = dev.overcraft.sombra.Sombra.cone(bodyOf(target).subtract(eye).normalize(), spread(0), random);
		Vec3 side = aim.cross(new Vec3(0, 1, 0));
		side = side.lengthSqr() < 1.0E-6 ? new Vec3(1, 0, 0) : side.normalize();
		Vec3 up = side.cross(aim).normalize();
		Vec3 from = eye.add(side.scale(rightPaw ? PAW_SIDE : -PAW_SIDE)).add(0, -PAW_DOWN, 0);
		double near = Math.tan(Math.toRadians(PAW_SPREAD_NEAR)), far = Math.tan(Math.toRadians(PAW_SPREAD_FAR));
		double[][] arc = {{-far, near}, {-near, far}, {near, far}, {far, near}};
		for (double[] a : arc) {
			paw(level, from, aim.add(side.scale(a[0])).add(up.scale(a[1])), false);
		}
		paw(level, from, aim.add(up.scale(-near)), true);
		play(level, "paw.fire", eye, 38);
		Combat.animate(this, "fire");
	}

	private void paw(ServerLevel level, Vec3 from, Vec3 dir, boolean centre) {
		PawEntity paw = new PawEntity(this, level, centre);
		paw.launch(from, dir, Ow.speed(PROJECTILE_SPEED));
		level.addFreshEntity(paw);
	}

	/**
	 * One of her shots hit {@code entity} at {@code at} (PawEntity): a monster is mended by what it would deal, anyone else is hurt, x2 on
	 * the head but the centre's.
	 */
	public void pawHit(PawEntity paw, Entity entity, Vec3 at) {
		if (!(paw.level() instanceof ServerLevel level) || !(entity instanceof LivingEntity target) || !target.isAlive()) {
			return;
		}
		boolean heals = Allies.isAlly(this, target);
		if (!heals && !Allies.canHurt(this, target)) {
			return;
		}
		// what this shot deals (4, the centre's 8)
		double amount = paw.barrierDamage();
		// a volley's five shots in one tick are heard once
		boolean first = heardAt != level.getGameTime();
		heardAt = level.getGameTime();
		if (first) {
			play(level, "paw.hit", at, 16);
		}
		if (heals) {
			mend(target, amount);
			if (first) {
				play(level, "paw.heal", at, 16);
			}
			Effects.play(level, paw.centre() ? "paw_heal_centre" : "paw_heal", at, paw.getDeltaMovement(), null, 0, this);
			return;
		}
		boolean crit = !paw.centre() && Headshot.crossed(target, at, paw.getDeltaMovement(), paw.hitRadius());
		deal(target, shotSource(paw), amount * (crit ? PAW_CRIT : 1), Blow.weapon(crit));
		Effects.play(level, paw.centre() ? "paw_hit_centre" : "paw_hit", at, paw.getDeltaMovement(), null, 0, this);
	}

	// ---- Purr ----

	private void startPurr(ServerLevel level) {
		purr = 0;
		Combat.animate(this, "purr");
		// (dx 1: no range wall on the clients, as with her "Hide Purr Range Ring")
		Effects.play(level, "purr", position(), new Vec3(1, 0, 0), this, getId(), this);
	}

	/** Its four pulses 0.95 s apart, pulse n healing its n times at once (hers are n waves a moment apart: ours, simpler). */
	private void purr(ServerLevel level) {
		if (purr < 0) {
			return;
		}
		if (!isAlive() || Sleep.aiHeld(this) || Hack.silenced(this)) {
			// cut short it still costs its cooldown, as hers
			endPurr();
			return;
		}
		purr++;
		for (int n = 1; n <= PURR_PULSES.length; n++) {
			if (purr == Ow.ticks(PURR_PULSE_GAP * n)) {
				pulse(level, PURR_PULSES[n - 1]);
			}
		}
		if (purr >= Ow.ticks(PURR_PULSE_GAP * PURR_PULSES.length)) {
			endPurr();
		}
	}

	private void endPurr() {
		purr = -1;
		purrCooldown = Ow.ticks(PURR_COOLDOWN);
	}

	private void pulse(ServerLevel level, int waves) {
		mend(this, PURR_SELF_HEAL * waves);
		for (LivingEntity e : level.getEntitiesOfClass(LivingEntity.class, getBoundingBox().inflate(PURR_RADIUS), e -> e != this && e.isAlive()
			&& e instanceof Enemy && !(e instanceof Player) && e.distanceTo(this) <= PURR_RADIUS)) {
			if (mend(e, PURR_HEAL * waves) > 0) {
				Effects.play(level, "purr_heal", e.position().add(0, e.getBbHeight() * 0.6, 0), this);
				play(level, "purr.heal", e.position(), 16);
			}
		}
		Effects.play(level, "purr_wave", position(), this);
	}
}
