package dev.overcraft.entity.enemy;

import dev.overcraft.Ow;
import dev.overcraft.entity.BlossomEntity;
import dev.overcraft.entity.ThornEntity;
import dev.overcraft.hero.Allies;
import dev.overcraft.hero.Blow;
import dev.overcraft.hero.Combat;
import dev.overcraft.hero.Effects;
import dev.overcraft.hero.Headshot;
import dev.overcraft.hero.Hero;
import dev.overcraft.hero.HeroManager;
import dev.overcraft.hero.HeroSounds;
import dev.overcraft.hero.Sleep;
import dev.overcraft.lifeweaver.Lifeweaver;
import dev.overcraft.lifeweaver.LifeweaverStats;
import dev.overcraft.registry.OcSounds;
import dev.overcraft.sombra.Hack;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;

import java.util.ArrayList;
import java.util.List;

import static dev.overcraft.lifeweaver.LifeweaverStats.BLOSSOM_AMMO;
import static dev.overcraft.lifeweaver.LifeweaverStats.BLOSSOM_RECOVERY;
import static dev.overcraft.lifeweaver.LifeweaverStats.BLOSSOM_RELOAD;
import static dev.overcraft.lifeweaver.LifeweaverStats.CHARGE_TIME;
import static dev.overcraft.lifeweaver.LifeweaverStats.DASH_COOLDOWN;
import static dev.overcraft.lifeweaver.LifeweaverStats.DASH_HEAL;
import static dev.overcraft.lifeweaver.LifeweaverStats.DASH_SPEED;
import static dev.overcraft.lifeweaver.LifeweaverStats.DASH_TIME;
import static dev.overcraft.lifeweaver.LifeweaverStats.DRAW_DELAY;
import static dev.overcraft.lifeweaver.LifeweaverStats.HEALTH;
import static dev.overcraft.lifeweaver.LifeweaverStats.HOLSTER_RELOAD;
import static dev.overcraft.lifeweaver.LifeweaverStats.SHIELDS;
import static dev.overcraft.lifeweaver.LifeweaverStats.SPREAD_A_MAX;
import static dev.overcraft.lifeweaver.LifeweaverStats.SPREAD_B_MAX;
import static dev.overcraft.lifeweaver.LifeweaverStats.SPREAD_B_MIN;
import static dev.overcraft.lifeweaver.LifeweaverStats.SPREAD_DECAY;
import static dev.overcraft.lifeweaver.LifeweaverStats.SPREAD_VOLLEYS;
import static dev.overcraft.lifeweaver.LifeweaverStats.SWAP;
import static dev.overcraft.lifeweaver.LifeweaverStats.TARGET_RANGE;
import static dev.overcraft.lifeweaver.LifeweaverStats.THORN_AMMO;
import static dev.overcraft.lifeweaver.LifeweaverStats.THORN_AMMO_PER_VOLLEY;
import static dev.overcraft.lifeweaver.LifeweaverStats.THORN_CRIT;
import static dev.overcraft.lifeweaver.LifeweaverStats.THORN_DAMAGE;
import static dev.overcraft.lifeweaver.LifeweaverStats.THORN_RELOAD;
import static dev.overcraft.lifeweaver.LifeweaverStats.THORN_SPEED;
import static dev.overcraft.lifeweaver.LifeweaverStats.VOLLEYS_PER_SECOND;

/**
 * Enemy Lifeweaver (#202): Thorn Volley (his own ThornEntity: 6, x2 on the head, two a volley, 11 volleys a second, his growing
 * spread) in bursts of 6 volleys, 100 ammo then his 1.5 s reload; and with a hurt monster within 30 m and in sight, a Healing Blossom
 * charged in full (1.15 s) to it first (his own BlossomEntity, 90 at half: mend, over its 0.3 s), one for each burst. Hit, he dashes
 * aside (Rejuvenating Dash: 28.9 m/s for 0.25 s, healing him 55, 5 s cooldown from its end), only along clear ground. What he holds,
 * his charge and his dash are HeroManager.LIFEWEAVER, as a player's, so the client draws him the same. No Petal Platform, Life Grip
 * or Tree of Life, and his healing doesn't heal him (ours). Drops pink petals (ours).
 */
public class EnemyLifeweaver extends EnemyHeroEntity {
	/** What he keeps from a target, m (ours). */
	private static final double NEAR = 6, FAR = 16;
	/** Volleys in a burst (ours: about half a second of them, 72 if every thorn hits). */
	private static final int BURST = 6;
	/** A dash with less clear ground than this isn't made, and he looks again this much later (m, s; ours). */
	private static final double DASH_LEAST = 3, DASH_RETRY = 1;
	/** How finely the ground along a dash is looked at, m (ours: less than his half width). */
	private static final double DASH_LOOK = 0.25;
	/** Clear ground kept past a dash's end, m (ours: he slides about 0.6 out of it). */
	private static final double DASH_PAST = 0.75;
	/** The most he goes down along a dash, m (ours: a step, not a ledge). */
	private static final double DASH_DROP = 1;
	/** Where his thorns and blossoms leave from his eyes (as Lifeweaver's hand). */
	private static final double HAND_RIGHT = 0.22, HAND_UP = -0.2, HAND_AHEAD = 0.55;

	private boolean thornsOut;
	private int swap;
	private int holstered;
	private int thorns = THORN_AMMO;
	private int blossoms = BLOSSOM_AMMO;
	/** The reload of what he holds (-1: none). */
	private int reload = -1;
	/** Ticks to his next volley or charge. */
	private double wait;
	private int burstLeft;
	private double thornSpread;
	/** A blossom charging (ticks; -1: none), and for whom. */
	private int charge = -1;
	private @Nullable LivingEntity patient;
	/** Whose turn it is: a hurt monster's, or his target's. */
	private boolean healNext = true;
	/** Ticks left of a dash (0: none), and its way (blocks a tick). */
	private int dash;
	private int dashCooldown;
	private Vec3 dashWay = Vec3.ZERO;
	/** The last tick he fought: with no fight (no target, asleep, stunned) his charge and his volleys stop. */
	private int foughtAt = -10;

	/** A blossom's heal landing: Overwatch points a tick, ticks left. */
	private record Bloom(LivingEntity target, double perTick, int ticks) {
	}

	private List<Bloom> blooms = new ArrayList<>();

	public EnemyLifeweaver(EntityType<? extends EnemyLifeweaver> type, Level level) {
		super(type, level);
	}

	public static net.minecraft.world.entity.ai.attributes.AttributeSupplier.Builder createAttributes() {
		return attributes(HEALTH + SHIELDS, dev.overcraft.hero.OwMovement.RUN_SPEED);
	}

	@Override
	public Hero hero() {
		return Hero.LIFEWEAVER;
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
		return Items.PINK_PETALS;
	}

	@Override
	protected @Nullable SoundEvent sound(String name) {
		return thirdPerson(n -> BuiltInRegistries.SOUND_EVENT.getValue(dev.overcraft.Overcraft.id("lifeweaver." + n)), name);
	}

	/** Dashing, his feet don't walk him. */
	@Override
	protected boolean steersItself() {
		return dash > 0;
	}

	@Override
	public void tick() {
		super.tick();
		if (level().isClientSide()) {
			return;
		}
		if (tickCount - foughtAt > 1) {
			charge = -1;
			patient = null;
			burstLeft = 0;
		}
		List<Bloom> next = new ArrayList<>();
		for (Bloom b : blooms) {
			if (b.target.isAlive()) {
				mend(b.target, b.perTick);
				if (b.ticks > 1) {
					next.add(new Bloom(b.target, b.perTick, b.ticks - 1));
				}
			}
		}
		blooms = next;
		publish();
	}

	/** What every client draws him by (Lifeweaver.publish's list): his flags, his charge, and nobody picked or gripped. */
	private void publish() {
		int flags = (thornsOut ? Lifeweaver.FLAG_THORNS : 0) | (charge >= 0 ? Lifeweaver.FLAG_CHARGING : 0) | (swap > 0 ? Lifeweaver.FLAG_SWAP : 0)
			| (dash > 0 ? Lifeweaver.FLAG_DASH : 0) | (burstLeft > 0 ? Lifeweaver.FLAG_FIRING : 0);
		List<Integer> state = List.of(flags, charge < 0 ? 0 : (int) Math.round(charged() * 100), -1, -1);
		if (!state.equals(getAttached(HeroManager.LIFEWEAVER))) {
			setAttached(HeroManager.LIFEWEAVER, state);
		}
	}

	private double charged() {
		return Math.min(1, charge / (double) Ow.ticks(CHARGE_TIME));
	}

	@Override
	public void aiStep() {
		if (dash > 0 && !level().isClientSide()) {
			if (!isAlive() || isPassenger() || Sleep.aiHeld(this) || Hack.silenced(this)) {
				// asleep, stunned, carried or hacked: it's over (held, he keeps the push a knock-down came with, as D.Va's Boosters)
				endDash(Sleep.aiHeld(this) ? getDeltaMovement() : Vec3.ZERO);
			} else {
				// its speed, whatever his feet or a knock were doing (a sword's knock comes after the hit that set it off, with a hop), kept low
				setDeltaMovement(dashWay.x, Math.min(getDeltaMovement().y, 0), dashWay.z);
			}
		}
		super.aiStep();
		if (level().isClientSide()) {
			return;
		}
		wait = Math.max(-1, wait - 1);
		if (swap > 0) {
			swap--;
		}
		if (burstLeft <= 0) {
			thornSpread = Math.max(0, thornSpread - SPREAD_DECAY / 20);
		}
		// what he put away fills again after 2 s (LifeweaverStats.HOLSTER_RELOAD)
		if (++holstered >= Ow.ticks(HOLSTER_RELOAD)) {
			if (thornsOut) {
				blossoms = BLOSSOM_AMMO;
			} else {
				thorns = THORN_AMMO;
			}
		}
		if (reload >= 0 && ++reload >= Ow.ticks(thornsOut ? THORN_RELOAD : BLOSSOM_RELOAD)) {
			reload = -1;
			if (thornsOut) {
				thorns = THORN_AMMO;
			} else {
				blossoms = BLOSSOM_AMMO;
			}
		}
		if (dashCooldown > 0) {
			dashCooldown--;
		}
		if (dash > 0) {
			// its share of the heal; over in its time, or at a wall
			Combat.heal(this, DASH_HEAL / Ow.ticks(DASH_TIME));
			if (--dash <= 0 || horizontalCollision) {
				// out of it at a walk, not sliding on at its speed
				double walk = Ow.speed(dev.overcraft.hero.OwMovement.RUN_SPEED);
				endDash(dashWay.lengthSqr() > walk * walk ? dashWay.normalize().scale(walk) : dashWay);
			}
			needsSync = true;
		}
	}

	@Override
	protected void fight(ServerLevel level, LivingEntity target, double distance, boolean sees) {
		foughtAt = tickCount;
		// (asked every tick: it looks round twice a second)
		LivingEntity friend = hurtFriend(level, TARGET_RANGE);
		if (friend != null && (friend.getHealth() >= friend.getMaxHealth() || !Allies.isAlly(this, friend))) {
			friend = null;
		}
		if (dash > 0) {
			return;
		}
		if (charge >= 0) {
			charge(level);
			return;
		}
		if (burstLeft > 0) {
			if (sees) {
				volleys(level, target);
			} else {
				endBurst();
			}
			return;
		}
		boolean heal = friend != null && (healNext || !sees);
		if (reload >= 0 || wait > 0 || !heal && !sees) {
			return;
		}
		hold(!heal);
		if (swap > 0) {
			return;
		}
		if (heal) {
			patient = friend;
			charge = 0;
			Combat.animate(this, "charge");
			play(level, "blossom.charge.start", getEyePosition(), 45);
		} else {
			burstLeft = BURST;
			wait = 0;
			play(level, "thorn.fire_start", getEyePosition(), 100);
			volleys(level, target);
		}
	}

	/** Thorn Volley or Healing Blossom in his hand (LifeweaverStats.SWAP, DRAW_DELAY); one puts the other away. */
	private void hold(boolean thorn) {
		if (thornsOut == thorn) {
			return;
		}
		thornsOut = thorn;
		swap = Ow.ticks(Math.max(SWAP, DRAW_DELAY));
		holstered = 0;
		Combat.animate(this, thorn ? "draw_thorn" : "draw");
	}

	// ---- Healing Blossom ----

	/** One more tick of its charge, facing whom it's for, and off it goes full; let go if they're dead, well or out of reach. */
	private void charge(ServerLevel level) {
		LivingEntity friend = patient;
		if (friend == null || !friend.isAlive() || friend.getHealth() >= friend.getMaxHealth() || distanceTo(friend) > TARGET_RANGE) {
			charge = -1;
			patient = null;
			healNext = false;
			return;
		}
		lookAt(friend, 90, 90);
		getLookControl().setLookAt(friend, 90, 90);
		if (++charge < Ow.ticks(CHARGE_TIME)) {
			return;
		}
		double full = charged();
		Vec3 look = BlossomEntity.chest(friend).subtract(getEyePosition()).normalize();
		Vec3 from = fromEyes(look, HAND_RIGHT, HAND_UP, HAND_AHEAD);
		BlossomEntity blossom = new BlossomEntity(this, level, friend, full, LifeweaverStats.heal(full));
		blossom.launch(from, look, Ow.speed(LifeweaverStats.blossomSpeed(full)));
		level.addFreshEntity(blossom);
		Combat.animate(this, "release");
		Effects.play(level, "lifeweaver_blossom_throw", from, Vec3.ZERO, this, (int) Math.round(full * 100), this);
		HeroSounds.at(level, OcSounds.byCharge(OcSounds.LW_CHARGE_END_3P, full), from, 45);
		play(level, "blossom.throw", from, 45);
		charge = -1;
		patient = null;
		healNext = false;
		wait = Ow.ticks(BLOSSOM_RECOVERY);
		if (--blossoms <= 0) {
			reload = 0;
			Combat.animate(this, "reload");
			play(level, "blossom.reload", getEyePosition(), 45);
		}
	}

	/** One of his blossoms reached {@code target} (BlossomEntity): its heal lands over {@code over} s, at once if he's gone. */
	public void blossomHeals(LivingEntity target, double heal, double over) {
		if (isRemoved()) {
			mend(target, heal);
			return;
		}
		int ticks = Math.max(1, Ow.ticks(over));
		blooms.add(new Bloom(target, heal / ticks, ticks));
	}

	// ---- Thorn Volley ----

	/** The burst's volleys that are due, at {@code target}. */
	private void volleys(ServerLevel level, LivingEntity target) {
		if (wait > 0) {
			return;
		}
		wait += 20 / VOLLEYS_PER_SECOND;
		double t = Math.min(1, thornSpread / SPREAD_VOLLEYS);
		thornSpread = Math.min(SPREAD_VOLLEYS, thornSpread + 1);
		Vec3 look = bodyOf(target).subtract(getEyePosition()).normalize();
		Vec3 from = fromEyes(look, HAND_RIGHT, HAND_UP, HAND_AHEAD);
		Vec3 aim = bodyOf(target).subtract(from).normalize();
		for (double own : new double[] {SPREAD_A_MAX * t, SPREAD_B_MIN + (SPREAD_B_MAX - SPREAD_B_MIN) * t}) {
			ThornEntity thorn = new ThornEntity(this, level);
			thorn.launch(from, dev.overcraft.sombra.Sombra.cone(aim, spread(own), random), Ow.speed(THORN_SPEED));
			level.addFreshEntity(thorn);
		}
		Combat.animate(this, "fire_thorn");
		Effects.play(level, "lifeweaver_thorn_fire", from, aim, this, 0, this);
		play(level, "thorn.fire", getEyePosition(), 100);
		play(level, "thorn.shot", from, 60);
		thorns -= THORN_AMMO_PER_VOLLEY;
		burstLeft--;
		if (thorns < THORN_AMMO_PER_VOLLEY) {
			endBurst();
			reload = 0;
			Combat.animate(this, "reload_thorn");
			play(level, "thorn.reload", getEyePosition(), 45);
		} else if (burstLeft <= 0) {
			endBurst();
		}
	}

	private void endBurst() {
		burstLeft = 0;
		wait = pause();
		healNext = true;
	}

	/** One of his thorns hit {@code hit} (ThornEntity): 6, x2 on the head. */
	public void thornHit(ThornEntity shot, ServerLevel level, Entity hit, Vec3 at) {
		if (!(hit instanceof LivingEntity target) || !target.isAlive() || !Allies.canHurt(this, target)) {
			return;
		}
		boolean crit = Headshot.crossed(target, at, shot.getDeltaMovement(), shot.hitRadius());
		deal(target, shotSource(shot), THORN_DAMAGE * (crit ? THORN_CRIT : 1), Blow.weapon(crit));
		Effects.play(level, "lifeweaver_thorn_hit", at, shot.getDeltaMovement(), null, 0, this);
		play(level, "thorn.hit", at, 12);
	}

	// ---- Rejuvenating Dash ----

	/** Hit: Rejuvenating Dash to whichever side of the attacker has the more clear ground (either when both do). */
	@Override
	protected void hurtBy(ServerLevel level, LivingEntity attacker) {
		if (dashCooldown > 0 || dash > 0 || !onGround() || isPassenger()) {
			return;
		}
		Vec3 toward = new Vec3(attacker.getX() - getX(), 0, attacker.getZ() - getZ());
		if (toward.lengthSqr() < 1.0E-6) {
			return;
		}
		Vec3 side = new Vec3(-toward.z, 0, toward.x).normalize();
		if (random.nextBoolean()) {
			side = side.scale(-1);
		}
		double full = DASH_SPEED * DASH_TIME;
		double here = clear(level, side, full + DASH_PAST) - DASH_PAST, there = clear(level, side.scale(-1), full + DASH_PAST) - DASH_PAST;
		if (there > here) {
			side = side.scale(-1);
			here = there;
		}
		if (here < DASH_LEAST) {
			dashCooldown = Ow.ticks(DASH_RETRY);
			return;
		}
		// (a shorter way: the same time, slower, so he stops where it ends)
		dash = Ow.ticks(DASH_TIME);
		dashWay = side.scale(here / dash);
		setDeltaMovement(dashWay);
		needsSync = true;
		getNavigation().stop();
		resetFallDistance();
		Combat.animate(this, "dash");
		play(level, "dash", position(), 50);
		Effects.play(level, "lifeweaver_dash", position(), Vec3.ZERO, this, 0, this);
	}

	private void endDash(Vec3 out) {
		dash = 0;
		dashCooldown = Ow.ticks(DASH_COOLDOWN);
		setDeltaMovement(out.x, getDeltaMovement().y, out.z);
		needsSync = true;
	}

	/** How far along {@code way} (a unit, flat) he can go, up to {@code metres}: his box clear, a floor within a block under it, no water or lava. */
	private double clear(ServerLevel level, Vec3 way, double metres) {
		// (a little up: the floor he's on isn't in the way)
		AABB box = getBoundingBox().move(0, 0.05, 0);
		double got = 0;
		for (double d = DASH_LOOK; d <= metres + 1.0E-6; d += DASH_LOOK) {
			AABB at = box.move(way.scale(d));
			AABB under = at.move(0, -DASH_DROP - 0.1, 0);
			if (!level.noCollision(this, at) || level.noCollision(this, under) || level.containsAnyLiquid(at.minmax(under))) {
				break;
			}
			got = d;
		}
		return got;
	}
}
