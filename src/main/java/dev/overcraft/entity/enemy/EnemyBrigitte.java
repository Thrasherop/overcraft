package dev.overcraft.entity.enemy;

import dev.overcraft.Ow;
import dev.overcraft.brigitte.Barrier;
import dev.overcraft.hero.Allies;
import dev.overcraft.hero.Blow;
import dev.overcraft.hero.Combat;
import dev.overcraft.hero.Effects;
import dev.overcraft.hero.Hero;
import dev.overcraft.hero.Sleep;
import dev.overcraft.sombra.Hack;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.monster.Enemy;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;

import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;

import static dev.overcraft.brigitte.BrigitteStats.FLAIL_ARC;
import static dev.overcraft.brigitte.BrigitteStats.FLAIL_DAMAGE;
import static dev.overcraft.brigitte.BrigitteStats.FLAIL_PITCH;
import static dev.overcraft.brigitte.BrigitteStats.FLAIL_RANGE;
import static dev.overcraft.brigitte.BrigitteStats.FLAIL_RECOVERY;
import static dev.overcraft.brigitte.BrigitteStats.FLAIL_SWEEP;
import static dev.overcraft.brigitte.BrigitteStats.FLAIL_WINDUP;
import static dev.overcraft.brigitte.BrigitteStats.INSPIRE_COOLDOWN;
import static dev.overcraft.brigitte.BrigitteStats.INSPIRE_HEAL_NOW;
import static dev.overcraft.brigitte.BrigitteStats.INSPIRE_HEAL_OVER_TIME;
import static dev.overcraft.brigitte.BrigitteStats.INSPIRE_RADIUS;
import static dev.overcraft.brigitte.BrigitteStats.INSPIRE_TIME;
import static dev.overcraft.brigitte.BrigitteStats.WHIP_COOLDOWN;
import static dev.overcraft.brigitte.BrigitteStats.WHIP_DAMAGE;
import static dev.overcraft.brigitte.BrigitteStats.WHIP_KNOCKBACK;
import static dev.overcraft.brigitte.BrigitteStats.WHIP_LIFT;
import static dev.overcraft.brigitte.BrigitteStats.WHIP_RADIUS;
import static dev.overcraft.brigitte.BrigitteStats.WHIP_RANGE;
import static dev.overcraft.brigitte.BrigitteStats.WHIP_RETURN;
import static dev.overcraft.brigitte.BrigitteStats.WHIP_SPEED;
import static dev.overcraft.brigitte.BrigitteStats.WHIP_WINDUP;

/**
 * Enemy Brigitte (#202): Rocket Flail swings at her rate and reach (45 each, 6 m, a 35 degree sweep 0.2 s in: BrigitteStats), three
 * and then a pause. Whip Shot at a target 5 to 15 m off (70 and its knock back), every 4 s from its return. Her hits heal the
 * monsters within 20 m of her as Inspire does (15 at once and 45 over 4 s, x EnemyHeroStats.HEAL_SHARE); not herself (ours: the
 * plan heals monsters near her, and she's hard enough to put down). No shield, no Shield Bash, no Repair Pack, no Rally.
 */
public class EnemyBrigitte extends EnemyHeroEntity {
	/** What she or he keeps from a target, m (ours). */
	private static final double NEAR = 1.5, FAR = 4;
	/** She starts a swing at a target within this, m (ours: a metre inside her reach, so the swing has a chance to land). */
	private static final double SWING_WITHIN = FLAIL_RANGE - 1;
	/** Swings before a pause (ours: hers never stop, which leaves a sword no opening). */
	private static final int SWINGS = 3;
	/** Whip Shot at a target this far off, m (the plan's). */
	private static final double WHIP_FROM = 5, WHIP_TO = 15;
	private static final Blow WHIP_BLOW = Blow.ability("whip_shot");

	/** Ticks into a swing (-1: none), how many she has made (forehand and backhand in turn), and whom this one has hit. */
	private int swing = -1;
	private int swings;
	private int rest;
	private final Set<Integer> swingHit = new HashSet<>();
	private int whipCooldown;
	/** Ticks into Whip Shot (-1: none); how far out the head is, m (-1: not thrown yet, -2: on its way back, there at {@link #whipBackAt}). */
	private int whip = -1;
	private double whipOut = -1;
	private int whipBackAt;
	private Vec3 whipFrom = Vec3.ZERO;
	private Vec3 whipDir = Vec3.ZERO;
	private int inspireWait;
	/** Whom her Inspire is healing, and the ticks of it left. */
	private final Map<LivingEntity, Integer> inspired = new HashMap<>();

	public EnemyBrigitte(EntityType<? extends EnemyBrigitte> type, Level level) {
		super(type, level);
	}

	public static net.minecraft.world.entity.ai.attributes.AttributeSupplier.Builder createAttributes() {
		return attributes(dev.overcraft.brigitte.BrigitteStats.HEALTH + dev.overcraft.brigitte.BrigitteStats.ARMOR, dev.overcraft.hero.OwMovement.RUN_SPEED);
	}

	@Override
	public Hero hero() {
		return Hero.BRIGITTE;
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
		return Items.RAW_IRON;
	}

	@Override
	protected @Nullable SoundEvent sound(String name) {
		return thirdPerson(dev.overcraft.brigitte.BrigitteSounds::of, name);
	}

	@Override
	public void aiStep() {
		super.aiStep();
		if (!(level() instanceof ServerLevel level)) {
			return;
		}
		if (whipCooldown > 0) {
			whipCooldown--;
		}
		if (inspireWait > 0) {
			inspireWait--;
		}
		heal();
		if (!isAlive()) {
			swing = -1;
			whip = -1;
			return;
		}
		if (Sleep.aiHeld(this)) {
			// asleep or stunned: the swing stops, a flail not yet thrown stays in her hand, one that's out comes back
			swing = -1;
			if (whip >= 0 && whipOut == -1) {
				whip = -1;
				whipCooldown = Ow.ticks(WHIP_COOLDOWN);
			} else if (whip >= 0 && whipOut >= 0) {
				back(level, "whip_return_miss", whipFrom.add(whipDir.scale(whipOut)));
			}
		}
		swingTick(level);
		whipTick(level);
	}

	@Override
	protected void fight(ServerLevel level, LivingEntity target, double distance, boolean sees) {
		if (rest > 0) {
			rest--;
		}
		if (swing >= 0 || whip >= 0 || !sees) {
			return;
		}
		if (whipCooldown <= 0 && distance > WHIP_FROM && distance <= WHIP_TO && !Hack.silenced(this)) {
			whip = 0;
			whipOut = -1;
			Combat.animate(this, "whip");
			play(level, "whip.throw", getEyePosition(), 70);
		} else if (rest <= 0 && distance <= SWING_WITHIN) {
			boolean forehand = swings % 2 == 0;
			swing = 0;
			swingHit.clear();
			Combat.animate(this, forehand ? "swing" : "swing_2");
			Effects.play(level, "brigitte_swing", position(), Vec3.directionFromRotation(0, getYHeadRot()), this, forehand ? 0 : 1, this);
			play(level, forehand ? "flail.forehand" : "flail.backhand", getEyePosition(), 60);
		}
	}

	// ---- Rocket Flail ----

	/** Each tick of a swing, as the player's (Brigitte.swing): the sweep from 0.2 s to 0.4 s, then the rest of its 0.6 s. */
	private void swingTick(ServerLevel level) {
		if (swing < 0) {
			return;
		}
		int t = swing++;
		int from = Ow.ticks(FLAIL_WINDUP), to = Ow.ticks(FLAIL_WINDUP + FLAIL_SWEEP);
		if (t >= from && t <= to) {
			double done = (double) (t - from) / Math.max(1, to - from);
			double edge = -FLAIL_ARC / 2 + FLAIL_ARC * done * done;
			boolean forehand = swings % 2 == 0;
			sweep(level, forehand ? -FLAIL_ARC / 2 : -edge, forehand ? edge : FLAIL_ARC / 2);
		}
		if (swing >= Ow.ticks(FLAIL_WINDUP + FLAIL_RECOVERY)) {
			swing = -1;
			if (++swings % SWINGS == 0) {
				rest = pause();
			}
		}
	}

	/** Everyone she may hurt within 6 m in the arc swept so far (yaw degrees from where she looks), in sight, once a swing (Brigitte.sweep). */
	private void sweep(ServerLevel level, double fromYaw, double toYaw) {
		Vec3 eye = getEyePosition();
		for (LivingEntity e : level.getEntitiesOfClass(LivingEntity.class, getBoundingBox().inflate(FLAIL_RANGE + 1))) {
			if (e == this || !e.isAlive() || !Allies.areaHits(this, e) || swingHit.contains(e.getId())) {
				continue;
			}
			AABB box = e.getBoundingBox();
			Vec3 near = new Vec3(Math.clamp(eye.x, box.minX, box.maxX), Math.clamp(eye.y, box.minY, box.maxY), Math.clamp(eye.z, box.minZ, box.maxZ));
			double dist = near.distanceTo(eye);
			Vec3 to = box.getCenter().subtract(eye);
			double flat = Math.hypot(to.x, to.z);
			double yaw = Mth.wrapDegrees(Math.toDegrees(Math.atan2(-to.x, to.z)) - getYHeadRot());
			double pitch = -Math.toDegrees(Math.atan2(near.y - eye.y, flat));
			// its width counts: a target whose side is in the arc is hit
			double margin = Math.toDegrees(Math.atan2(box.getXsize() / 2, Math.max(0.3, flat)));
			if (dist > FLAIL_RANGE || yaw < fromYaw - margin || yaw > toYaw + margin
				|| Math.abs(Mth.wrapDegrees(pitch - getXRot())) > FLAIL_PITCH && dist > 1.5
				|| dev.overcraft.hero.Rays.clip(level, new ClipContext(eye, box.getCenter(), ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, this)).getType()
					!= HitResult.Type.MISS) {
				continue;
			}
			swingHit.add(e.getId());
			// a melee blow: through a hero's barrier as the player's (Barrier.isMelee). It comes from her body, so a plain player's
			// raised shield stops it as it stops a zombie's hit
			float dealt;
			Barrier.meleeDepth++;
			try {
				dealt = deal(e, shotSource(this), FLAIL_DAMAGE, Blow.WEAPON);
			} finally {
				Barrier.meleeDepth--;
			}
			if (dealt > 0) {
				play(level, "flail.impact", e.getEyePosition(), 60);
				play(level, "flail.hit", e.getEyePosition(), 60);
				if (inspireWait <= 0) {
					inspire(level);
				}
			}
		}
	}

	// ---- Whip Shot ----

	/** Each tick of Whip Shot, as the player's (Brigitte.whip): 0.2 s, the head out at 80 m/s to 20 m, back in 0.3 s, then its cooldown. */
	private void whipTick(ServerLevel level) {
		if (whip < 0) {
			return;
		}
		int t = whip++;
		if (t == Ow.ticks(WHIP_WINDUP)) {
			LivingEntity target = getTarget();
			whipFrom = getEyePosition();
			Vec3 look = target == null || !target.isAlive() ? getViewVector(1) : bodyOf(target).subtract(whipFrom).normalize();
			whipDir = dev.overcraft.sombra.Sombra.cone(look, spread(0), random);
			whipOut = 0;
			Effects.play(level, "brigitte_whip", whipFrom, whipDir, this, 0, this);
		}
		if (whipOut >= 0) {
			double reach = Math.min(Ow.speed(WHIP_SPEED), WHIP_RANGE - whipOut);
			Traced out = trace(level, whipFrom.add(whipDir.scale(whipOut)), whipDir, reach, WHIP_RADIUS, m -> WHIP_DAMAGE);
			if (out.target() != null) {
				whipHit(level, out.target());
				back(level, "whip_return", out.at());
			} else if (out.metres() < reach - 1.0E-3) {
				// a block, or a player's barrier
				play(level, "whip.hit_block", out.at(), 90);
				back(level, "whip_return_blocked", out.at());
			} else {
				whipOut += reach;
				if (whipOut >= WHIP_RANGE - 1.0E-6) {
					back(level, "whip_return_miss", out.at());
				}
			}
		}
		if (whipOut == -2 && t >= whipBackAt) {
			whip = -1;
			whipCooldown = Ow.ticks(WHIP_COOLDOWN);
		}
	}

	private void whipHit(ServerLevel level, LivingEntity hit) {
		float dealt = deal(hit, shotSource(this), WHIP_DAMAGE, WHIP_BLOW);
		play(level, "whip.hit", hit.getEyePosition(), 60);
		if (dealt <= 0) {
			// a raised shield or a Brigitte's barrier took it: no push (ours)
			return;
		}
		// 25 m/s along her level aim and 3 up, in place of what it was doing
		Vec3 flat = new Vec3(whipDir.x, 0, whipDir.z);
		flat = flat.lengthSqr() < 1.0E-6 ? Vec3.ZERO : flat.normalize();
		if (hit.isAlive()) {
			Combat.launch(hit, flat.scale(Ow.speed(WHIP_KNOCKBACK)).add(0, Ow.speed(WHIP_LIFT), 0), this, WHIP_BLOW.by(hero()));
			if (!(hit instanceof Player)) {
				hit.setOnGround(false);
			}
		}
		inspire(level);
	}

	/** The head starts back from where it is. */
	private void back(ServerLevel level, String clip, Vec3 head) {
		whipOut = -2;
		whipBackAt = whip + Ow.ticks(WHIP_RETURN);
		Combat.animate(this, clip);
		play(level, "whip.return", getEyePosition(), 70);
		Effects.play(level, "brigitte_whip_back", head, Vec3.ZERO, this, Ow.ticks(WHIP_RETURN), this);
	}

	// ---- Inspire ----

	/** A hit of hers: the monsters within 20 m healed a little now and the rest over 4 s, started again by the next (Inspire.trigger). */
	private void inspire(ServerLevel level) {
		inspireWait = Ow.ticks(INSPIRE_COOLDOWN);
		play(level, "inspire.pulse", getEyePosition(), 70);
		Effects.play(level, "brigitte_inspire", position(), Vec3.ZERO, this, 0, this);
		for (LivingEntity e : level.getEntitiesOfClass(LivingEntity.class, getBoundingBox().inflate(INSPIRE_RADIUS),
			e -> e != this && e.isAlive() && e instanceof Enemy && !(e instanceof Player) && e.distanceTo(this) <= INSPIRE_RADIUS)) {
			if (e.getHealth() < e.getMaxHealth()) {
				play(level, "inspire.heal", e.getEyePosition(), 60);
			}
			mend(e, INSPIRE_HEAL_NOW);
			inspired.put(e, Ow.ticks(INSPIRE_TIME));
		}
	}

	/** Inspire's heal over time, a tick of it on each. */
	private void heal() {
		inspired.entrySet().removeIf(e -> {
			if (!e.getKey().isAlive() || e.getValue() <= 0) {
				return true;
			}
			mend(e.getKey(), INSPIRE_HEAL_OVER_TIME / Ow.ticks(INSPIRE_TIME));
			e.setValue(e.getValue() - 1);
			return false;
		});
	}
}
