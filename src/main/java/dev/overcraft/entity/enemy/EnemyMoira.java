package dev.overcraft.entity.enemy;

import dev.overcraft.Ow;
import dev.overcraft.entity.BioticOrbEntity;
import dev.overcraft.hero.Allies;
import dev.overcraft.hero.Barriers;
import dev.overcraft.hero.Blow;
import dev.overcraft.hero.Combat;
import dev.overcraft.hero.Effects;
import dev.overcraft.hero.Hero;
import dev.overcraft.hero.HeroManager;
import dev.overcraft.hero.OwMovement;
import dev.overcraft.hero.Sleep;
import dev.overcraft.moira.Moira;
import dev.overcraft.sombra.Hack;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.protocol.game.ClientboundStopSoundPacket;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;

import java.util.HashMap;
import java.util.Map;

import static dev.overcraft.moira.MoiraStats.BEAM_DAMAGE;
import static dev.overcraft.moira.MoiraStats.BEAM_LOCK;
import static dev.overcraft.moira.MoiraStats.BEAM_RANGE;
import static dev.overcraft.moira.MoiraStats.FADE_COOLDOWN;
import static dev.overcraft.moira.MoiraStats.FADE_TIME;
import static dev.overcraft.moira.MoiraStats.HAND_AHEAD;
import static dev.overcraft.moira.MoiraStats.HAND_RIGHT;
import static dev.overcraft.moira.MoiraStats.HAND_UP;
import static dev.overcraft.moira.MoiraStats.ORB_COOLDOWN;
import static dev.overcraft.moira.MoiraStats.ORB_DAMAGE;
import static dev.overcraft.moira.MoiraStats.ORB_DAMAGE_RADIUS;
import static dev.overcraft.moira.MoiraStats.ORB_SPEED;
import static dev.overcraft.moira.MoiraStats.ORB_THROW;
import static dev.overcraft.moira.MoiraStats.SPRAY_HEAL;
import static dev.overcraft.moira.MoiraStats.SPRAY_HOT;
import static dev.overcraft.moira.MoiraStats.SPRAY_HOT_DELAY;
import static dev.overcraft.moira.MoiraStats.SPRAY_HOT_TIME;
import static dev.overcraft.moira.MoiraStats.SPRAY_RANGE;
import static dev.overcraft.moira.MoiraStats.SPRAY_RATE;

/**
 * Enemy Moira (#202): Biotic Grasp's beam on her target while it's within 19.3 m and in sight (65 a second, a twentieth each tick, as
 * the player's), held 2.5 s and then let go for a pause. The damage Biotic Orb on its cooldown (BioticOrbEntity, her own numbers).
 * Her spray on a hurt monster in front of her. Hit from close, Fade: 0.75 s unseen and untouchable, away at x3.5 her run. Nothing
 * heals herself (ours: her beam's and Medic's healing back would only make her last longer), no Coalescence.
 */
public class EnemyMoira extends EnemyHeroEntity {
	/** What she or he keeps from a target, m (ours). */
	private static final double NEAR = 5, FAR = 15;
	/** The beam is held this long, s, then a pause (ours: hers never stops, and a lock-on can't be dodged). */
	private static final double BEAM_STRETCH = 2.5;
	/** The orb goes out at a target within this, m (ours: under a second away at its 20 m/s). */
	private static final double ORB_WITHIN = 14;
	/** A spray this long, s, and this long before the next (ours: in place of her energy, which runs dry in 8 s and comes back with her beam). */
	private static final double SPRAY_STRETCH = 1.5, SPRAY_EVERY = 6;
	/** The spray reaches a friend no further than this from where she's looking, degrees (ours: its 0.75 m rounds as one cone). */
	private static final double SPRAY_AIM = 20;
	/** Fade when hit by someone this close, m (ours: about a sword's fight). */
	private static final double FADE_WITHIN = 5;
	/** She fades only with at least this much clear ground to go to, m (ours). */
	private static final double FADE_LEAST = 4;
	private static final Blow BEAM_BLOW = Blow.weapon("biotic_grasp", false);
	private static final Blow ORB_BLOW = Blow.ability("biotic_orb");

	/** The beam's ticks left in this stretch (0: off), whom the clients draw it to (an id, -1: no one), and the pause after it. */
	private int beam;
	private int beamOn = -1;
	private int beamWait;
	/** The spray's ticks left (0: off) and those before the next. */
	private int spray;
	private int sprayWait;
	/** This tick's fight held the beam or the spray. */
	private boolean held;
	private int orbCooldown;
	/** Ticks of the orb's throw left: no weapon meanwhile. */
	private int throwing;
	/** Whom her spray is healing over time, and the ticks since its last round on them. */
	private final Map<LivingEntity, Integer> sprayed = new HashMap<>();
	private int fadeCooldown;
	/** Ticks into Fade (-1: none), its way (level, unit) and how far she may still go, m. */
	private int fade = -1;
	private Vec3 fadeWay = Vec3.ZERO;
	private double fadeRoom;

	public EnemyMoira(EntityType<? extends EnemyMoira> type, Level level) {
		super(type, level);
	}

	public static net.minecraft.world.entity.ai.attributes.AttributeSupplier.Builder createAttributes() {
		return attributes(dev.overcraft.moira.MoiraStats.HEALTH, dev.overcraft.hero.OwMovement.RUN_SPEED);
	}

	@Override
	public Hero hero() {
		return Hero.MOIRA;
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
		return Items.FERMENTED_SPIDER_EYE;
	}

	@Override
	protected @Nullable SoundEvent sound(String name) {
		return thirdPerson(dev.overcraft.moira.MoiraSounds::of, name);
	}

	/** In Fade she carries herself. */
	@Override
	protected boolean steersItself() {
		return fade >= 0;
	}

	@Override
	public void aiStep() {
		super.aiStep();
		if (!(level() instanceof ServerLevel level)) {
			return;
		}
		if (orbCooldown > 0) {
			orbCooldown--;
		}
		if (fadeCooldown > 0) {
			fadeCooldown--;
		}
		if (sprayWait > 0) {
			sprayWait--;
		}
		if (throwing > 0) {
			throwing--;
		}
		boolean out = !isAlive() || Sleep.aiHeld(this);
		// her fight holds the beam and the spray tick by tick: one that didn't (no target, her AI held) lets them go
		if (!held || out) {
			endBeam(level);
			endSpray(level);
		}
		held = false;
		sprayHeals();
		if (fade >= 0) {
			fadeTick(level, out);
		}
		look();
	}

	/** What every client draws of her (ClientMoira reads it as a player Moira's): the spray, Fade, and whom the beam is on. */
	private void look() {
		int look = (spray > 0 ? Moira.LOOK_SPRAY : 0) | (fade >= 0 ? Moira.LOOK_FADE : 0) | (beam > 0 ? (beamOn + 1) << Moira.LOOK_TARGET_SHIFT : 0);
		if (!Integer.valueOf(look).equals(getAttached(HeroManager.MOIRA_LOOK))) {
			setAttached(HeroManager.MOIRA_LOOK, look);
		}
	}

	/** A new target or none: the beam was the old one's. */
	@Override
	protected void targetChanged() {
		if (level() instanceof ServerLevel level) {
			endBeam(level);
		}
	}

	@Override
	public void remove(RemovalReason reason) {
		if (level() instanceof ServerLevel level) {
			// gone mid-beam (the day, a dev command): its sounds don't play on without her
			if (beam > 0) {
				stop(level, "beam.loop");
			}
			if (spray > 0) {
				stop(level, "grasp.spray_loop");
			}
		}
		super.remove(reason);
	}

	@Override
	protected void fight(ServerLevel level, LivingEntity target, double distance, boolean sees) {
		if (beamWait > 0) {
			beamWait--;
		}
		if (fade >= 0 || throwing > 0) {
			return;
		}
		if (spray > 0 || sprayWait <= 0 && beam <= 0) {
			LivingEntity friend = hurtFriend(level, SPRAY_RANGE);
			if (friend != null && friend.distanceTo(this) <= SPRAY_RANGE) {
				spray(level, friend);
				return;
			}
			endSpray(level);
		}
		if (orbCooldown <= 0 && beam <= 0 && sees && distance <= ORB_WITHIN && !Hack.silenced(this)) {
			throwOrb(level, target);
			return;
		}
		if (beam > 0 || beamWait <= 0 && sees && distance <= BEAM_RANGE) {
			beam(level, target, distance, sees);
		}
	}

	// ---- Biotic Grasp: the beam ----

	/** A tick of the beam on her target: the first creature she may hurt, or a player's barrier, along the line to it takes it. */
	private void beam(ServerLevel level, LivingEntity target, double distance, boolean sees) {
		if (!sees || distance > BEAM_RANGE) {
			endBeam(level);
			return;
		}
		held = true;
		if (beam <= 0) {
			beam = Ow.ticks(BEAM_STRETCH);
			Combat.animate(this, "beam");
			play(level, "beam.start", getEyePosition(), 30);
			play(level, "beam.loop", getEyePosition(), 30);
		}
		Vec3 eye = getEyePosition();
		Traced t = trace(level, eye, bodyOf(target).subtract(eye).normalize(), BEAM_RANGE, BEAM_LOCK, m -> BEAM_DAMAGE / 20);
		beamOn = t.target() == null ? -1 : t.target().getId();
		if (t.target() != null) {
			deal(t.target(), shotSource(null), BEAM_DAMAGE / 20, BEAM_BLOW);
		}
		if (beam > 1) {
			beam--;
		} else {
			endBeam(level);
		}
	}

	private void endBeam(ServerLevel level) {
		if (beam <= 0) {
			return;
		}
		beam = 0;
		beamOn = -1;
		beamWait = pause();
		Combat.animate(this, "beam_end");
		stop(level, "beam.loop");
		play(level, "beam.stop", getEyePosition(), 30);
	}

	/** Stops a loop of hers for everyone here (as MoiraSounds.stop: by its name, so another Moira's goes too). */
	private void stop(ServerLevel level, String name) {
		SoundEvent loop = sound(name);
		if (loop == null) {
			return;
		}
		for (ServerPlayer listener : level.players()) {
			listener.connection.send(new ClientboundStopSoundPacket(loop.location(), SoundSource.PLAYERS));
		}
	}

	// ---- Biotic Grasp: the spray ----

	/** A tick of the spray on {@code friend}, turned to them: 4 a round at her rate once they're in front of her, and its heal over time. */
	private void spray(ServerLevel level, LivingEntity friend) {
		held = true;
		if (spray <= 0) {
			spray = Ow.ticks(SPRAY_STRETCH);
			Combat.animate(this, "spray");
			play(level, "grasp.spray_start", getEyePosition(), 30);
			play(level, "grasp.spray_loop", getEyePosition(), 30);
		}
		lookAt(friend, 30, 30);
		getLookControl().setLookAt(friend, 30, 30);
		Vec3 centre = friend.getBoundingBox().getCenter();
		if (centre.subtract(getEyePosition()).normalize().dot(getViewVector(1)) >= Math.cos(Math.toRadians(SPRAY_AIM))) {
			mend(friend, SPRAY_HEAL * SPRAY_RATE / 20);
			sprayed.put(friend, 0);
			Effects.play(level, "moira_spray_hit", centre, Vec3.ZERO, friend, 0, this);
		}
		if (spray > 1) {
			spray--;
		} else {
			endSpray(level);
		}
	}

	private void endSpray(ServerLevel level) {
		if (spray <= 0) {
			return;
		}
		spray = 0;
		sprayWait = Ow.ticks(SPRAY_EVERY);
		Combat.animate(this, "spray_end");
		stop(level, "grasp.spray_loop");
	}

	/** The spray's heal over time (51 over 3 s, from 0.2 s after its last round: MoiraStats), a tick of it on each. */
	private void sprayHeals() {
		sprayed.entrySet().removeIf(e -> {
			int t = e.getValue() + 1;
			e.setValue(t);
			if (!e.getKey().isAlive() || t > Ow.ticks(SPRAY_HOT_DELAY + SPRAY_HOT_TIME)) {
				return true;
			}
			if (t > Ow.ticks(SPRAY_HOT_DELAY)) {
				mend(e.getKey(), SPRAY_HOT / Ow.ticks(SPRAY_HOT_TIME));
			}
			return false;
		});
	}

	// ---- Biotic Orb ----

	private void throwOrb(ServerLevel level, LivingEntity target) {
		orbCooldown = Ow.ticks(ORB_COOLDOWN);
		throwing = Ow.ticks(ORB_THROW);
		Vec3 aim = bodyOf(target);
		// from her left hand
		Vec3 from = fromEyes(aim.subtract(getEyePosition()).normalize(), -HAND_RIGHT, HAND_UP, HAND_AHEAD);
		BioticOrbEntity orb = new BioticOrbEntity(this, level, false);
		orb.launch(from, aim.subtract(from), Ow.speed(ORB_SPEED));
		level.addFreshEntity(orb);
		Combat.animate(this, "orb_throw_damage");
		play(level, "orb.throw_damage", from, 40);
		SoundEvent loop = sound("orb.loop_damage");
		if (loop != null) {
			level.playSound(null, orb, BuiltInRegistries.SOUND_EVENT.wrapAsHolder(loop), SoundSource.PLAYERS, 1, 1);
		}
	}

	/**
	 * Every tick of a damage orb of hers (BioticOrbEntity), she alive or not: everyone she may hurt within 4 m and in its sight takes a
	 * twentieth of its 60 a second, off its pool (Moira.orbTick's damage, cut down: no energy, no dragon). The pool pays the orb's own
	 * damage, not the difficulty's share of it, so it lasts as long as the player's.
	 */
	public void orbTick(BioticOrbEntity orb) {
		ServerLevel level = (ServerLevel) orb.level();
		Vec3 at = orb.getBoundingBox().getCenter();
		boolean any = false;
		for (LivingEntity e : level.getEntitiesOfClass(LivingEntity.class, new AABB(at, at).inflate(ORB_DAMAGE_RADIUS + 1))) {
			if (!e.isAlive() || Math.sqrt(e.getBoundingBox().distanceToSqr(at)) > ORB_DAMAGE_RADIUS || !Allies.areaHits(this, e)
				|| !Combat.inSight(level, at, e, orb) || Barriers.between(level, at, e.getBoundingBox().getCenter(), this) != null) {
				continue;
			}
			any = true;
			double give = Math.min(orb.pool, ORB_DAMAGE / 20);
			if (deal(e, shotSource(null), give, ORB_BLOW) > 0) {
				orb.pool -= give;
			}
			if (orb.pool <= 1.0E-6) {
				break;
			}
		}
		orb.slowed = any;
		if (orb.pool <= 1.0E-6) {
			orb.discard();
		}
	}

	/** Her orb's bounce off a block, or its end, heard. */
	public void orbHeard(BioticOrbEntity orb, boolean end) {
		play((ServerLevel) orb.level(), end ? "orb.end_damage" : "orb.bounce_damage", orb.position(), 30);
	}

	// ---- Fade ----

	/** Hit from close: Fade away from them, if there's clear ground to go to. */
	@Override
	protected void hurtBy(ServerLevel level, LivingEntity attacker) {
		if (fadeCooldown > 0 || fade >= 0 || distanceTo(attacker) > FADE_WITHIN || !onGround() || isPassenger()) {
			return;
		}
		double most = OwMovement.RUN_SPEED * Moira.fadeSpeedScale(Moira.LOOK_FADE) * FADE_TIME;
		Vec3 way = EnemySombra.bestWay(this, level, position().subtract(attacker.position()), most, false).subtract(position());
		if (way.horizontalDistance() < FADE_LEAST) {
			return;
		}
		endBeam(level);
		endSpray(level);
		throwing = 0;
		fade = 0;
		fadeRoom = way.horizontalDistance();
		fadeWay = new Vec3(way.x, 0, way.z).normalize();
		getNavigation().stop();
		// nothing hits or pushes her for its time (the phase), and no one sees her
		Combat.phase(this, FADE_TIME);
		setInvisible(true);
		resetFallDistance();
		Combat.animate(this, "fade");
		play(level, "fade.in", position(), 40);
		Effects.play(level, "moira_fade_start", position(), Vec3.ZERO, this, 0, this);
	}

	/** A tick of Fade: on along its way at x3.5 her run, as far as the ground was clear when it began (so never off a cliff). */
	private void fadeTick(ServerLevel level, boolean out) {
		if (out || fade >= Ow.ticks(FADE_TIME)) {
			fade = -1;
			fadeCooldown = Ow.ticks(FADE_COOLDOWN);
			Combat.unphase(this);
			setInvisible(hasEffect(MobEffects.INVISIBILITY));
			setDeltaMovement(0, getDeltaMovement().y, 0);
			if (isAlive()) {
				play(level, "fade.out", position(), 40);
				Effects.play(level, "moira_fade_end", position(), Vec3.ZERO, this, 0, this);
				Combat.animate(this, "fade_end");
			}
			return;
		}
		fade++;
		double step = Math.min(fadeRoom, Ow.speed(OwMovement.RUN_SPEED * Moira.fadeSpeedScale(Moira.LOOK_FADE)));
		fadeRoom -= step;
		Vec3 v = fadeWay.scale(step);
		setDeltaMovement(v.x, getDeltaMovement().y, v.z);
		needsSync = true;
	}
}
