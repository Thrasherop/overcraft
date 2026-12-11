package dev.overcraft.entity.enemy;

import dev.overcraft.Ow;
import dev.overcraft.entity.BlasterShotEntity;
import dev.overcraft.hero.Allies;
import dev.overcraft.hero.Blow;
import dev.overcraft.hero.Combat;
import dev.overcraft.hero.Effects;
import dev.overcraft.hero.Headshot;
import dev.overcraft.hero.Hero;
import dev.overcraft.hero.HeroManager;
import dev.overcraft.mercy.Mercy;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.pathfinder.Path;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;

import java.util.List;

import static dev.overcraft.mercy.MercyStats.BEAM_LINGER;
import static dev.overcraft.mercy.MercyStats.BEAM_RANGE;
import static dev.overcraft.mercy.MercyStats.BLASTER_AMMO;
import static dev.overcraft.mercy.MercyStats.BLASTER_CRIT;
import static dev.overcraft.mercy.MercyStats.BLASTER_DAMAGE;
import static dev.overcraft.mercy.MercyStats.BLASTER_HOLSTER_RELOAD;
import static dev.overcraft.mercy.MercyStats.BLASTER_RATE;
import static dev.overcraft.mercy.MercyStats.BLASTER_RELOAD;
import static dev.overcraft.mercy.MercyStats.BLASTER_SPEED;
import static dev.overcraft.mercy.MercyStats.HEALTH;
import static dev.overcraft.mercy.MercyStats.HEAL_PER_SECOND;
import static dev.overcraft.mercy.MercyStats.SWAP;

/**
 * Enemy Mercy (#202): with a hurt monster within her beam's 15 m and in sight, the Caduceus Staff's healing beam on it (55 a second at
 * half: mend) until it's well, walking after it; else the Caduceus Blaster (her own BlasterShotEntity: 20, x2 on the head, 50 m/s) in
 * bursts of 5 at her 5 a second, 25 then her 1.4 s reload, refilled while put away (MercyStats). What she holds and whom her beam is on
 * are HeroManager.MERCY, as a player's, so the client draws, animates and sounds her the same (HeroAnimator, MercyFx, MercySounds). No
 * Guardian Angel, damage boost, Resurrect, Flash Heal or Valkyrie, and her healing doesn't heal her (ours). Drops feathers (ours).
 */
public class EnemyMercy extends EnemyHeroEntity {
	/** What she keeps from a target, m (ours). */
	private static final double NEAR = 6, FAR = 16;
	/** Her beam starts on a monster under this share of its health (ours: hurtFriend's own line; it goes on until full). */
	private static final double HEAL_BELOW = 0.9;
	/** She walks after whom she heals once they're further than the first, until within the second, m (ours: well inside the beam's 15). */
	private static final double FOLLOW_PAST = 9, FOLLOW_TO = 5;
	/** How often she finds her way to them again, ticks (ours). */
	private static final int FOLLOW_EVERY = 10;
	/** Blaster shots in a burst (ours: 1 s of them). */
	private static final int BURST = 5;
	/** Where her rounds leave from her eyes (as Mercy.shoot's). */
	private static final double MUZZLE_RIGHT = 0.16, MUZZLE_UP = -0.11, MUZZLE_AHEAD = 0.71;

	private boolean blasterOut;
	private int swap;
	private int holstered;
	private int ammo = BLASTER_AMMO;
	private int reload = -1;
	private int wait;
	private int burstLeft;
	/** Whom her beam is on, how long they've been out of its sight or reach, and the way to them. */
	private @Nullable LivingEntity beamOn;
	private int lost;
	private boolean following;
	private boolean steers;
	private @Nullable Path way;
	/** The last tick she fought: with no fight (no target, asleep, stunned) her beam ends. */
	private int foughtAt = -10;

	public EnemyMercy(EntityType<? extends EnemyMercy> type, Level level) {
		super(type, level);
	}

	public static net.minecraft.world.entity.ai.attributes.AttributeSupplier.Builder createAttributes() {
		return attributes(HEALTH, dev.overcraft.hero.OwMovement.RUN_SPEED);
	}

	@Override
	public Hero hero() {
		return Hero.MERCY;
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
		return Items.FEATHER;
	}

	@Override
	protected @Nullable SoundEvent sound(String name) {
		return thirdPerson(n -> BuiltInRegistries.SOUND_EVENT.getValue(dev.overcraft.Overcraft.id("mercy." + n)), name);
	}

	/** Healing, and they're far off or her target is: she goes after them (or stands), not after her target. */
	@Override
	protected boolean steersItself() {
		return steers;
	}

	@Override
	public void tick() {
		super.tick();
		if (level() instanceof ServerLevel level) {
			if (beamOn != null && tickCount - foughtAt > 1) {
				endBeam(level);
			}
			publish();
		}
	}

	/** What every client draws her by (Mercy.publish's list): her weapon, no Guardian Angel, her beam and whom it's on. */
	private void publish() {
		List<Integer> state = List.of((blasterOut ? Mercy.FLAG_BLASTER : 0) | (swap > 0 ? Mercy.FLAG_SWAP : 0), -1, 0, 0, 0,
			beamOn == null ? Mercy.BEAM_NONE : Mercy.BEAM_HEAL, beamOn == null ? -1 : beamOn.getId());
		if (!state.equals(getAttached(HeroManager.MERCY))) {
			setAttached(HeroManager.MERCY, state);
		}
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
		if (swap > 0) {
			swap--;
		}
		if (blasterOut) {
			holstered = 0;
		} else if (ammo < BLASTER_AMMO && ++holstered >= Ow.ticks(BLASTER_HOLSTER_RELOAD)) {
			ammo = BLASTER_AMMO;
		}
		if (reload >= 0 && ++reload >= Ow.ticks(BLASTER_RELOAD)) {
			reload = -1;
			ammo = BLASTER_AMMO;
		}
	}

	@Override
	protected void fight(ServerLevel level, LivingEntity target, double distance, boolean sees) {
		foughtAt = tickCount;
		LivingEntity friend = patient(level);
		if (friend != null) {
			hold(level, false);
			lookAt(friend, 90, 90);
			getLookControl().setLookAt(friend, 90, 90);
			if (swap <= 0) {
				beam(level, friend);
			}
			stay(friend, distance <= FAR && sees);
			return;
		}
		hold(level, true);
		if (swap > 0 || reload >= 0 || wait > 0 || !sees) {
			return;
		}
		if (burstLeft <= 0) {
			burstLeft = BURST;
		}
		shoot(level, target);
		wait = --burstLeft > 0 ? Ow.ticks(1 / BLASTER_RATE) : pause();
		if (--ammo <= 0) {
			reload = 0;
			burstLeft = 0;
			Combat.animate(this, "reload_blaster");
			play(level, "blaster.reload", getEyePosition(), 16);
		}
	}

	/** Whom she heals: whoever her beam is on until they're well or 1 s out of its reach or sight (MercyStats.BEAM_LINGER), else the most hurt near. */
	private @Nullable LivingEntity patient(ServerLevel level) {
		// (asked every tick: it looks round twice a second)
		LivingEntity hurt = hurtFriend(level, BEAM_RANGE);
		if (beamOn != null) {
			lost = distanceTo(beamOn) <= BEAM_RANGE && getSensing().hasLineOfSight(beamOn) ? 0 : lost + 1;
			if (beamOn.isAlive() && beamOn.getHealth() < beamOn.getMaxHealth() && Allies.isAlly(this, beamOn) && lost <= Ow.ticks(BEAM_LINGER)) {
				return beamOn;
			}
			endBeam(level);
		}
		return hurt != null && hurt.getHealth() < hurt.getMaxHealth() * HEAL_BELOW && Allies.isAlly(this, hurt) ? hurt : null;
	}

	private void beam(ServerLevel level, LivingEntity friend) {
		if (beamOn == null) {
			play(level, "beam.heal.start", getEyePosition(), 16);
			lost = 0;
		}
		beamOn = friend;
		mend(friend, HEAL_PER_SECOND / 20);
	}

	private void endBeam(ServerLevel level) {
		beamOn = null;
		following = steers = false;
		way = null;
		play(level, "beam.heal.end", getEyePosition(), 16);
	}

	/** Keeps near {@code friend}: after them once they're far; near them, she fights on as always while her target's in range, else stands by. */
	private void stay(LivingEntity friend, boolean targetInRange) {
		following = distanceTo(friend) > (following ? FOLLOW_TO : FOLLOW_PAST);
		steers = beamOn != null && (following || !targetInRange);
		if (!following || beamOn == null) {
			way = null;
			return;
		}
		if (way == null || way.isDone() || tickCount % FOLLOW_EVERY == 0) {
			Path fresh = getNavigation().createPath(friend, 2);
			way = fresh != null ? fresh : way;
		}
		// (the fight's goal stops her walk each tick: the same way taken up again where she is on it)
		if (way != null) {
			getNavigation().moveTo(way, 1.0);
		}
	}

	/** The blaster in her hand, or the staff: 0.35 s to change (MercyStats.SWAP), a reload under way lost with the blaster put away. */
	private void hold(ServerLevel level, boolean blaster) {
		if (blasterOut == blaster) {
			return;
		}
		blasterOut = blaster;
		swap = Ow.ticks(SWAP);
		reload = -1;
		burstLeft = 0;
		Combat.animate(this, blaster ? "draw_blaster" : "draw");
		play(level, blaster ? "swap.blaster" : "swap.staff", getEyePosition(), 16);
	}

	/** One blaster round at {@code target}, no spread but the difficulty's (hers has none). */
	private void shoot(ServerLevel level, LivingEntity target) {
		Vec3 look = bodyOf(target).subtract(getEyePosition()).normalize();
		Vec3 from = fromEyes(look, MUZZLE_RIGHT, MUZZLE_UP, MUZZLE_AHEAD);
		Vec3 dir = dev.overcraft.sombra.Sombra.cone(bodyOf(target).subtract(from).normalize(), spread(0), random);
		BlasterShotEntity shot = new BlasterShotEntity(this, level);
		shot.launch(from, dir, Ow.speed(BLASTER_SPEED));
		level.addFreshEntity(shot);
		Combat.animate(this, "fire_blaster");
		play(level, "blaster.fire", getEyePosition(), 16);
	}

	/** One of her rounds hit {@code hit} (BlasterShotEntity): 20, x2 on the head. */
	public void shotHit(BlasterShotEntity shot, ServerLevel level, Entity hit, Vec3 at) {
		if (!(hit instanceof LivingEntity target) || !target.isAlive() || !Allies.canHurt(this, target)) {
			return;
		}
		boolean crit = Headshot.crossed(target, at, shot.getDeltaMovement(), shot.hitRadius());
		deal(target, shotSource(shot), BLASTER_DAMAGE * (crit ? BLASTER_CRIT : 1), Blow.weapon(crit));
		Effects.play(level, "blaster_hit", at, shot.getDeltaMovement(), null, 0, this);
		play(level, "blaster.hit", at, 16);
	}
}
