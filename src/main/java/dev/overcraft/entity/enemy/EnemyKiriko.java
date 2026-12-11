package dev.overcraft.entity.enemy;

import dev.overcraft.Ow;
import dev.overcraft.entity.KunaiEntity;
import dev.overcraft.entity.OfudaEntity;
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
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.monster.Enemy;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;

import static dev.overcraft.kiriko.KirikoStats.HEALTH;
import static dev.overcraft.kiriko.KirikoStats.KUNAI_AMMO;
import static dev.overcraft.kiriko.KirikoStats.KUNAI_CRIT;
import static dev.overcraft.kiriko.KirikoStats.KUNAI_DAMAGE;
import static dev.overcraft.kiriko.KirikoStats.KUNAI_RECOVERY;
import static dev.overcraft.kiriko.KirikoStats.KUNAI_RELOAD;
import static dev.overcraft.kiriko.KirikoStats.KUNAI_SPEED;
import static dev.overcraft.kiriko.KirikoStats.OFUDA_AMMO;
import static dev.overcraft.kiriko.KirikoStats.OFUDA_PER_THROW;
import static dev.overcraft.kiriko.KirikoStats.OFUDA_RELOAD;
import static dev.overcraft.kiriko.KirikoStats.OFUDA_SEEK_RANGE;
import static dev.overcraft.kiriko.KirikoStats.OFUDA_SPEED;
import static dev.overcraft.kiriko.KirikoStats.OFUDA_THROWS_PER_SECOND;
import static dev.overcraft.kiriko.KirikoStats.SWIFT_STEP_CAST;
import static dev.overcraft.kiriko.KirikoStats.SWIFT_STEP_COOLDOWN;
import static dev.overcraft.kiriko.KirikoStats.SWIFT_STEP_PHASED;
import static dev.overcraft.kiriko.KirikoStats.SWIFT_STEP_RANGE;

/**
 * Enemy Kiriko (#202): a kunai at a time (her own KunaiEntity: 60, x2 on the head, 90 m/s), her 0.5 s recovery and a pause after each,
 * 15 then her 1.3 s reload; and with a hurt monster in sight, all ten Healing Ofuda at it first (her own OfudaEntity homing, two a
 * throw, 7 throws a second, at half her healing: mend), one burst for each kunai. Swift Step (0.2 s cast, 7 s cooldown: KirikoStats) to
 * a badly hurt monster far from her, or away from whoever hit her from close, only where she can stand. No Suzu, no Kitsune Rush, no
 * wall climb, and her healing doesn't heal her (her Medic role left out: ours). Drops paper (ours).
 */
public class EnemyKiriko extends EnemyHeroEntity {
	/** What she keeps from a target, m (ours). */
	private static final double NEAR = 6, FAR = 16;
	/** She Swift Steps to a monster under half its health and further than this (ours: nearer, her ofuda are there in half a second). */
	private static final double STEP_TO_HURT_BELOW = 0.5, STEP_TO_FROM = 10;
	/** She Swift Steps away from one who hits her from this close (ours: a sword's reach and a little). */
	private static final double STEP_AWAY_WITHIN = 5;
	/** Away is to a monster at least this far from the attacker, or with none, that far back on her own, less when there's no room (ours). */
	private static final double STEP_AWAY = 10;
	private static final double[] STEP_BACK = {STEP_AWAY, 8, 6};
	/** The ways back she tries, degrees off straight away (ours). */
	private static final float[] STEP_BACK_TURNS = {0, 40, -40, 80, -80};
	/** With nowhere to land, she looks again this much later (s; ours). */
	private static final double STEP_RETRY = 1;
	/** Each hand's ofuda, from her eyes (as Kiriko.launchOfuda's). */
	private static final double HAND_SIDE = 0.25, HAND_UP = -0.1;

	private int kunai = KUNAI_AMMO;
	private int reload = -1;
	/** Ticks to her next throw (a little below 0: the fraction kept between ofuda). */
	private double recovery;
	/** The ofuda burst under way: at whom, and how many throws are left; the refill after one. */
	private @Nullable LivingEntity patient;
	private int throwsLeft;
	private int ofudaReload;
	/** Whose turn it is: a hurt monster's, or her target's. */
	private boolean healNext = true;
	/** Ticks left of Swift Step's cast (-1: none), to a friend or from an attacker. */
	private int stepCast = -1;
	private @Nullable LivingEntity stepTo;
	private @Nullable LivingEntity stepFrom;
	private int stepCooldown;

	public EnemyKiriko(EntityType<? extends EnemyKiriko> type, Level level) {
		super(type, level);
	}

	public static net.minecraft.world.entity.ai.attributes.AttributeSupplier.Builder createAttributes() {
		return attributes(HEALTH, dev.overcraft.hero.OwMovement.RUN_SPEED);
	}

	@Override
	public Hero hero() {
		return Hero.KIRIKO;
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
		return Items.PAPER;
	}

	@Override
	protected @Nullable SoundEvent sound(String name) {
		return thirdPerson(n -> BuiltInRegistries.SOUND_EVENT.getValue(dev.overcraft.Overcraft.id("kiriko." + n)), name);
	}

	@Override
	public void aiStep() {
		super.aiStep();
		if (!(level() instanceof ServerLevel level)) {
			return;
		}
		recovery = Math.max(-1, recovery - 1);
		if (stepCooldown > 0) {
			stepCooldown--;
		}
		if (ofudaReload > 0) {
			ofudaReload--;
		}
		if (reload >= 0 && ++reload >= Ow.ticks(KUNAI_RELOAD)) {
			reload = -1;
			kunai = KUNAI_AMMO;
		}
		if (stepCast >= 0) {
			if (!isAlive() || isPassenger() || Sleep.aiHeld(this) || Hack.silenced(this)) {
				// held, hacked or dead in the cast: it's lost, nothing spent
				stepCast = -1;
			} else if (--stepCast < 0) {
				finishStep(level);
			}
		}
	}

	@Override
	protected void fight(ServerLevel level, LivingEntity target, double distance, boolean sees) {
		// (asked every tick: it looks round twice a second)
		LivingEntity friend = hurtFriend(level, OFUDA_SEEK_RANGE);
		if (friend != null && (friend.getHealth() >= friend.getMaxHealth() || !Allies.isAlly(this, friend))) {
			friend = null;
		}
		if (stepCast >= 0) {
			return;
		}
		if (friend != null && mayStep() && distanceTo(friend) > STEP_TO_FROM && distanceTo(friend) <= SWIFT_STEP_RANGE
			&& friend.getHealth() < friend.getMaxHealth() * STEP_TO_HURT_BELOW) {
			if (beside(level, friend) != null) {
				startStep(level, friend, null);
				return;
			}
			stepCooldown = Ow.ticks(STEP_RETRY);
		}
		if (throwsLeft > 0) {
			burst(level);
			return;
		}
		if (recovery > 0 || reload >= 0) {
			return;
		}
		if (friend != null && ofudaReload <= 0 && (healNext || !sees)) {
			patient = friend;
			throwsLeft = OFUDA_AMMO / OFUDA_PER_THROW;
			recovery = 0;
			burst(level);
		} else if (sees) {
			throwKunai(level, target);
			healNext = true;
		}
	}

	/** One of her kunai at {@code target}, no spread but the difficulty's (hers have none). */
	private void throwKunai(ServerLevel level, LivingEntity target) {
		Vec3 eye = getEyePosition();
		Vec3 dir = dev.overcraft.sombra.Sombra.cone(bodyOf(target).subtract(eye).normalize(), spread(0), random);
		KunaiEntity shot = new KunaiEntity(this, level);
		shot.launch(eye, dir, Ow.speed(KUNAI_SPEED));
		level.addFreshEntity(shot);
		Combat.animate(this, "throw_kunai");
		play(level, "kunai.throw", eye, 16);
		recovery = Ow.ticks(KUNAI_RECOVERY) + pause();
		if (--kunai <= 0) {
			reload = 0;
			Combat.animate(this, "reload");
			play(level, "kunai.reload", position(), 16);
		}
	}

	/** One of her kunai hit {@code hit} (KunaiEntity): 60, x2 on the head. */
	public void kunaiHit(KunaiEntity shot, ServerLevel level, Entity hit, Vec3 at) {
		if (!(hit instanceof LivingEntity target) || !target.isAlive() || !Allies.canHurt(this, target)) {
			return;
		}
		boolean crit = Headshot.crossed(target, at, shot.getDeltaMovement(), shot.hitRadius());
		deal(target, shotSource(shot), KUNAI_DAMAGE * (crit ? KUNAI_CRIT : 1), Blow.weapon(crit));
		Effects.play(level, "kunai_hit_entity", at, this);
		play(level, "kunai.hit", at, 16);
	}

	/** The ofuda burst's next throw when it's due: a talisman from each hand, homing on {@link #patient}; none if they're gone or well. */
	private void burst(ServerLevel level) {
		LivingEntity friend = patient;
		if (friend == null || !friend.isAlive() || friend.getHealth() >= friend.getMaxHealth() || distanceTo(friend) > OFUDA_SEEK_RANGE) {
			endBurst();
			return;
		}
		lookAt(friend, 90, 90);
		getLookControl().setLookAt(friend, 90, 90);
		if (recovery > 0) {
			return;
		}
		Vec3 look = bodyOf(friend).subtract(getEyePosition()).normalize();
		for (int i = 0; i < OFUDA_PER_THROW; i++) {
			OfudaEntity ofuda = new OfudaEntity(this, level, friend);
			ofuda.launch(fromEyes(look, i == 0 ? -HAND_SIDE : HAND_SIDE, HAND_UP, 0), look, Ow.speed(OFUDA_SPEED));
			level.addFreshEntity(ofuda);
		}
		Combat.animate(this, "throw_ofuda");
		play(level, "ofuda.throw", getEyePosition(), 16);
		recovery += 20 / OFUDA_THROWS_PER_SECOND;
		if (--throwsLeft <= 0) {
			endBurst();
		}
	}

	private void endBurst() {
		throwsLeft = 0;
		patient = null;
		ofudaReload = Ow.ticks(OFUDA_RELOAD);
		recovery = pause();
		healNext = false;
	}

	// ---- Swift Step ----

	private boolean mayStep() {
		return stepCooldown <= 0 && stepCast < 0 && !isPassenger() && !Hack.silenced(this);
	}

	/** Hit from close: Swift Step away. */
	@Override
	protected void hurtBy(ServerLevel level, LivingEntity attacker) {
		if (!mayStep() || distanceTo(attacker) > STEP_AWAY_WITHIN) {
			return;
		}
		if (away(level, attacker) != null) {
			startStep(level, null, attacker);
		} else {
			stepCooldown = Ow.ticks(STEP_RETRY);
		}
	}

	private void startStep(ServerLevel level, @Nullable LivingEntity to, @Nullable LivingEntity from) {
		stepTo = to;
		stepFrom = from;
		stepCast = Ow.ticks(SWIFT_STEP_CAST);
		if (throwsLeft > 0) {
			endBurst();
		}
		Combat.animate(this, "swift_step");
		play(level, "swift_step.depart", position(), 16);
	}

	/** The cast is over: she's there, if there's still somewhere to stand (looked for again: they've both moved), else nothing's spent. */
	private void finishStep(ServerLevel level) {
		Vec3 arrive = stepTo != null ? stepTo.isAlive() && distanceTo(stepTo) <= SWIFT_STEP_RANGE + 5 ? beside(level, stepTo) : null
			: stepFrom != null ? away(level, stepFrom) : null;
		stepTo = stepFrom = null;
		if (arrive == null) {
			stepCooldown = Ow.ticks(STEP_RETRY);
			return;
		}
		Effects.play(level, "swift_step_depart", position(), this);
		teleportTo(arrive.x, arrive.y, arrive.z);
		resetFallDistance();
		setDeltaMovement(Vec3.ZERO);
		getNavigation().stop();
		Combat.phase(this, SWIFT_STEP_PHASED);
		stepCooldown = Ow.ticks(SWIFT_STEP_COOLDOWN);
		Effects.play(level, "swift_step_arrive", arrive, this);
		// (heard out to 70 m, as hers: Kiriko.finishSwiftStep)
		play(level, "swift_step.arrive", arrive, 70);
	}

	/** At {@code friend}'s side (as Kiriko.beside: her right, her left, then the side she came from), where she can stand, or null. */
	private @Nullable Vec3 beside(ServerLevel level, LivingEntity friend) {
		Vec3 toward = new Vec3(friend.getX() - getX(), 0, friend.getZ() - getZ());
		if (toward.lengthSqr() < 1.0E-4) {
			return null;
		}
		toward = toward.normalize();
		Vec3 right = new Vec3(-toward.z, 0, toward.x);
		double gap = (friend.getBbWidth() + getBbWidth()) / 2 + 0.5;
		for (Vec3 side : new Vec3[] {right, right.scale(-1), toward.scale(-1)}) {
			Vec3 spot = standing(level, friend.position().add(side.scale(gap)), 1);
			if (spot != null && dev.overcraft.kiriko.Kiriko.openBetween(friend, spot)) {
				return spot;
			}
		}
		return null;
	}

	/**
	 * Where she goes from {@code attacker}: beside the nearest monster she sees that's far enough from them; on her own (ours: the
	 * real one needs an ally), straight back or to a side, to a spot she sees. Null with neither.
	 */
	private @Nullable Vec3 away(ServerLevel level, LivingEntity attacker) {
		LivingEntity to = null;
		for (LivingEntity e : level.getEntitiesOfClass(LivingEntity.class, getBoundingBox().inflate(SWIFT_STEP_RANGE), e -> e != this && e instanceof Enemy
			&& Allies.isAlly(this, e) && e.distanceTo(attacker) >= STEP_AWAY && e.distanceTo(this) <= SWIFT_STEP_RANGE)) {
			if ((to == null || e.distanceToSqr(this) < to.distanceToSqr(this)) && hasLineOfSight(e) && beside(level, e) != null) {
				to = e;
			}
		}
		if (to != null) {
			return beside(level, to);
		}
		Vec3 back = new Vec3(getX() - attacker.getX(), 0, getZ() - attacker.getZ());
		back = back.lengthSqr() < 1.0E-4 ? new Vec3(1, 0, 0) : back.normalize();
		for (double metres : STEP_BACK) {
			for (float turn : STEP_BACK_TURNS) {
				Vec3 spot = standing(level, position().add(back.yRot((float) Math.toRadians(turn)).scale(metres)), 2);
				if (spot != null && dev.overcraft.hero.Rays.clip(level, new ClipContext(getEyePosition(), spot.add(0, getEyeHeight(), 0),
					ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, this)).getType() == HitResult.Type.MISS) {
					return spot;
				}
			}
		}
		return null;
	}

	/** {@code at}, or up to {@code blocks} above or below it: where her box is clear, with a floor within a block under it and no water or lava. */
	private @Nullable Vec3 standing(ServerLevel level, Vec3 at, int blocks) {
		for (int i = 0; i <= blocks * 2; i++) {
			Vec3 spot = at.add(0, (i + 1) / 2 * (i % 2 == 0 ? -1 : 1), 0);
			AABB box = getDimensions(getPose()).makeBoundingBox(spot);
			if (level.noCollision(this, box) && !level.noCollision(this, box.move(0, -1.05, 0)) && !level.containsAnyLiquid(box.expandTowards(0, -1.05, 0))) {
				return spot;
			}
		}
		return null;
	}
}
