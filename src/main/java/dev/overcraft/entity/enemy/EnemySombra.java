package dev.overcraft.entity.enemy;

import dev.overcraft.Ow;
import dev.overcraft.hero.Barriers;
import dev.overcraft.hero.Blow;
import dev.overcraft.hero.Combat;
import dev.overcraft.hero.Effects;
import dev.overcraft.hero.Headshot;
import dev.overcraft.hero.Hero;
import dev.overcraft.hero.HeroManager;
import dev.overcraft.hero.Rays;
import dev.overcraft.hero.Sleep;
import dev.overcraft.sombra.Hack;
import dev.overcraft.sombra.Sombra;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.tags.BlockTags;
import net.minecraft.tags.FluidTags;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;

import static dev.overcraft.sombra.SombraStats.HACK_SILENCE;
import static dev.overcraft.sombra.SombraStats.HOTFIX_CAST;
import static dev.overcraft.sombra.SombraStats.HOTFIX_RANGE;
import static dev.overcraft.sombra.SombraStats.HOTFIX_RECOVERY;
import static dev.overcraft.sombra.SombraStats.PISTOL_AMMO;
import static dev.overcraft.sombra.SombraStats.PISTOL_CRIT;
import static dev.overcraft.sombra.SombraStats.PISTOL_DAMAGE;
import static dev.overcraft.sombra.SombraStats.PISTOL_FALLOFF_END;
import static dev.overcraft.sombra.SombraStats.PISTOL_FALLOFF_MIN;
import static dev.overcraft.sombra.SombraStats.PISTOL_FALLOFF_START;
import static dev.overcraft.sombra.SombraStats.PISTOL_RADIUS;
import static dev.overcraft.sombra.SombraStats.PISTOL_RANGE;
import static dev.overcraft.sombra.SombraStats.PISTOL_RATE;
import static dev.overcraft.sombra.SombraStats.PISTOL_RELOAD;
import static dev.overcraft.sombra.SombraStats.PISTOL_SPREAD_MAX;
import static dev.overcraft.sombra.SombraStats.PISTOL_SPREAD_SHOTS;
import static dev.overcraft.sombra.SombraStats.TELEPORT_PHASED;
import static dev.overcraft.sombra.SombraStats.TRANSLOCATOR_COOLDOWN;

/**
 * Enemy Sombra (#202): Machine Pistol bursts (hitscan, 20 shots a second, 6.5 each with her falloff, x2 on the head, her spread
 * growing over the burst: SombraStats), then a pause. Badly hurt, she gets away once a cooldown with Translocator: gone to a safe
 * spot up to 10 m off, with no beacon to see fly. A hack on a player in hero mode: her 0.5 s channel in sight, then 3 s with no
 * abilities; hitting her during the channel breaks it. No stealth, no EMP. (No Virus: the mod's Sombra hasn't got one.)
 */
public class EnemySombra extends EnemyHeroEntity {
	/** What she or he keeps from a target, m (ours). */
	private static final double NEAR = 4, FAR = 12;
	/** Shots a burst (ours: 0.6 s of fire, a little past where her spread is full, so a burst ends as it gets loose). */
	private static final int BURST = 12;
	/** She gets away once hit below this share of her health (the plan's: a third). */
	private static final double TRANSLOCATE_BELOW = 1 / 3.0;
	/** How far Translocator takes her at most, and the least worth going, m (ours: her beacon's is 12.25; under 4 m she hasn't got away). */
	private static final double TRANSLOCATE_MOST = 10, TRANSLOCATE_LEAST = 4;
	/**
	 * Seconds between her hacks, and before the first one of her life (ours: her current kit hacks a hero only with EMP, so there's no
	 * real cooldown for it; long, so that 3 s without abilities is now and then and never in the fight's first moment).
	 */
	private static final double HACK_EVERY = 15, HACK_FIRST = 5;

	private int ammo = PISTOL_AMMO;
	private int burstLeft;
	/** Shots into this burst: her spread grows with them. */
	private int burstShots;
	private int wait;
	private int reload = -1;
	private int translocator;
	private int hackWait = Ow.ticks(HACK_FIRST);
	/** Ticks into a hack's channel (-1: none). */
	private int hacking = -1;

	public EnemySombra(EntityType<? extends EnemySombra> type, Level level) {
		super(type, level);
	}

	public static net.minecraft.world.entity.ai.attributes.AttributeSupplier.Builder createAttributes() {
		return attributes(dev.overcraft.sombra.SombraStats.HEALTH, dev.overcraft.hero.OwMovement.RUN_SPEED);
	}

	@Override
	public Hero hero() {
		return Hero.SOMBRA;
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
		return Items.INK_SAC;
	}

	@Override
	protected @Nullable SoundEvent sound(String name) {
		return thirdPerson(dev.overcraft.sombra.SombraSounds::of, name);
	}

	@Override
	public void aiStep() {
		super.aiStep();
		if (level().isClientSide()) {
			return;
		}
		if (translocator > 0) {
			translocator--;
		}
		if (hackWait > 0) {
			hackWait--;
		}
		if (reload >= 0 && ++reload >= Ow.ticks(PISTOL_RELOAD)) {
			reload = -1;
			ammo = PISTOL_AMMO;
		}
		if (hacking >= 0 && (!isAlive() || Sleep.aiHeld(this) || Hack.silenced(this))) {
			breakHack();
		}
	}

	/** A new target or none: the burst and a hack's channel were the old one's. */
	@Override
	protected void targetChanged() {
		burstLeft = 0;
		breakHack();
	}

	/** A channel cut short: the hack is spent (ours). */
	private void breakHack() {
		if (hacking >= 0) {
			hacking = -1;
			hackWait = Ow.ticks(HACK_EVERY);
		}
	}

	@Override
	protected void fight(ServerLevel level, LivingEntity target, double distance, boolean sees) {
		if (hacking >= 0) {
			hack(level, target, distance, sees);
			return;
		}
		if (wait > 0) {
			wait--;
			return;
		}
		if (reload >= 0) {
			return;
		}
		if (!sees || distance > PISTOL_FALLOFF_END) {
			burstLeft = 0;
			return;
		}
		if (burstLeft <= 0) {
			if (hackWait <= 0 && distance <= HOTFIX_RANGE && hackable(target) && !Hack.silenced(this)) {
				startHack(level, target);
				return;
			}
			burstLeft = BURST;
			burstShots = 0;
		}
		// a shot a tick: her 20 a second
		for (int i = 0; i < (int) (PISTOL_RATE / 20) && burstLeft > 0 && ammo > 0; i++) {
			shot(level, target);
			ammo--;
			burstLeft--;
			burstShots++;
		}
		if (ammo <= 0) {
			burstLeft = 0;
			reload = 0;
			Combat.animate(this, "reload");
			play(level, "reload", position(), 45);
		} else if (burstLeft <= 0) {
			wait = pause();
			play(level, "pistol.fire_end", getEyePosition(), 200);
		}
	}

	/** One shot (her Sombra.hitscan, cut down). */
	private void shot(ServerLevel level, LivingEntity target) {
		Vec3 eye = getEyePosition();
		Vec3 look = bodyOf(target).subtract(eye).normalize();
		Vec3 dir = Sombra.cone(look, spread(PISTOL_SPREAD_MAX * Math.min(1, burstShots / PISTOL_SPREAD_SHOTS)), random);
		Traced t = trace(level, eye, dir, PISTOL_RANGE, PISTOL_RADIUS, m -> PISTOL_DAMAGE * falloff(m));
		Vec3 muzzle = fromEyes(look, Sombra.MUZZLE_RIGHT, Sombra.MUZZLE_UP, Sombra.MUZZLE_AHEAD);
		play(level, "pistol.fire", eye, 200);
		play(level, "pistol.shot", muzzle, 60);
		Combat.animate(this, "fire");
		Effects.play(level, "sombra_fire", muzzle, look, this, 0, this);
		Effects.play(level, "sombra_tracer", muzzle, t.at().subtract(muzzle), this, 0, this);
		if (t.target() != null) {
			boolean crit = Headshot.crossed(t.target(), t.at(), dir, PISTOL_RADIUS);
			Effects.play(level, "sombra_hit", t.at(), Vec3.ZERO, t.target(), 0, this);
			deal(t.target(), shotSource(null), PISTOL_DAMAGE * falloff(t.metres()) * (crit ? PISTOL_CRIT : 1), Blow.weapon(crit));
		} else if (t.block().getType() == HitResult.Type.BLOCK && t.at().distanceToSqr(t.block().getLocation()) < 1.0E-6) {
			Effects.play(level, "sombra_hit_block", t.at(), Vec3.atLowerCornerOf(t.block().getDirection().getUnitVec3i()), null, 0, this);
			play(level, "pistol.hit_block", t.at(), 32);
		}
	}

	/** Her pistol's falloff (SombraStats), as Sombra.hitscan works it out. */
	private static double falloff(double metres) {
		return metres <= PISTOL_FALLOFF_START ? 1 : metres >= PISTOL_FALLOFF_END ? PISTOL_FALLOFF_MIN
			: 1 - (1 - PISTOL_FALLOFF_MIN) * (metres - PISTOL_FALLOFF_START) / (PISTOL_FALLOFF_END - PISTOL_FALLOFF_START);
	}

	// ---- the hack ----

	/** Only a player in hero mode has abilities to lose, and one already hacked is left alone (ours). */
	private static boolean hackable(LivingEntity target) {
		return target instanceof Player player && HeroManager.inHeroPlay(player) && !Hack.silenced(player);
	}

	private void startHack(ServerLevel level, LivingEntity target) {
		hacking = 0;
		Combat.animate(this, "hotfix");
		play(level, "hotfix.cast", getEyePosition(), 70);
		play(level, "hack.channel", getEyePosition(), 50);
		// the strands from her hand to them over the channel (the variant: her id twice, and 1 for a hack)
		Effects.play(level, "sombra_strands", position(), Vec3.ZERO, target, getId() * 2 + 1, this);
	}

	/** A tick of the channel: out of her sight or reach it breaks; at its end they're hacked, unless a barrier stands between. */
	private void hack(ServerLevel level, LivingEntity target, double distance, boolean sees) {
		if (!sees || distance > HOTFIX_RANGE + 1 || !hackable(target)) {
			breakHack();
			return;
		}
		if (++hacking < Ow.ticks(HOTFIX_CAST)) {
			return;
		}
		breakHack();
		wait = Ow.ticks(HOTFIX_RECOVERY);
		play(level, "hotfix.end", getEyePosition(), 70);
		if (Barriers.between(level, getEyePosition(), bodyOf(target), this) == null && !dev.overcraft.brigitte.Barrier.shields(target, this)) {
			Hack.creature(target, HACK_SILENCE, this);
		}
	}

	// ---- Translocator ----

	/** Hit: the channel breaks, and badly hurt she's gone, once a cooldown. */
	@Override
	protected void hurtBy(ServerLevel level, LivingEntity attacker) {
		breakHack();
		if (getHealth() < getMaxHealth() * TRANSLOCATE_BELOW && translocator <= 0 && !isPassenger()) {
			translocate(level, attacker);
		}
	}

	private void translocate(ServerLevel level, LivingEntity from) {
		Vec3 start = position();
		Vec3 to = bestWay(this, level, start.subtract(from.position()), TRANSLOCATE_MOST, true);
		if (to.distanceTo(start) < TRANSLOCATE_LEAST) {
			return;
		}
		translocator = Ow.ticks(TRANSLOCATOR_COOLDOWN);
		burstLeft = 0;
		Effects.play(level, "sombra_teleport", start, Vec3.ZERO, this, 0, this);
		play(level, "translocator.depart", start, 45);
		play(level, "translocator.dest", to, 45);
		teleportTo(to.x, to.y, to.z);
		Effects.play(level, "sombra_teleport", to, Vec3.ZERO, this, 0, this);
		play(level, "translocator.arrive", to, 45);
		Combat.animate(this, "translocate");
		setDeltaMovement(Vec3.ZERO);
		resetFallDistance();
		getNavigation().stop();
		Combat.phase(this, TELEPORT_PHASED);
	}

	// ---- a safe way to go (also Illari's leap and Moira's Fade) ----

	/** Turns from straight away that {@link #bestWay} tries, degrees, the best first (ours). */
	private static final double[] TURNS = {0, 40, -40, 80, -80, 120, -120};
	/** A drop up to this deep on the way is safe: Minecraft's own fall hurts past 3 blocks. */
	private static final double DROP = 3;

	/** The end of the first way {@code mob} could go its whole {@code metres}, trying {@code way} first, then turned from it; else of the longest. */
	static Vec3 bestWay(EnemyHeroEntity mob, ServerLevel level, Vec3 way, double metres, boolean climbs) {
		Vec3 start = mob.position();
		Vec3 flat = new Vec3(way.x, 0, way.z);
		flat = flat.lengthSqr() < 1.0E-6 ? Vec3.directionFromRotation(0, mob.getYRot()).scale(-1) : flat.normalize();
		Vec3 best = start;
		for (double turn : TURNS) {
			Vec3 end = clearWay(mob, level, flat.yRot((float) Math.toRadians(turn)), metres, climbs);
			if (end.distanceToSqr(start) > best.distanceToSqr(start) + 0.25) {
				best = end;
			}
			if (best.subtract(start).horizontalDistance() >= metres - 0.5) {
				break;
			}
		}
		return best;
	}

	/**
	 * How far {@code mob} could go along {@code flat} (a level unit way), to {@code metres}: each half metre its box clear of blocks (a
	 * block up or down allowed when {@code climbs}, as Tracer's Blink), and ground within 3 m under it that isn't lava or fire. The
	 * last place that was. Half a metre is less than its box is wide, so nothing thin is jumped.
	 */
	private static Vec3 clearWay(EnemyHeroEntity mob, ServerLevel level, Vec3 flat, double metres, boolean climbs) {
		Vec3 start = mob.position();
		Vec3 at = start;
		for (double d = 0.5; d <= metres + 1.0E-6; d += 0.5) {
			Vec3 next = null;
			for (double up : climbs ? new double[] {0, 1, -1} : new double[] {0}) {
				Vec3 there = new Vec3(start.x + flat.x * d, at.y + up, start.z + flat.z * d);
				if (level.noCollision(mob, mob.getBoundingBox().move(there.subtract(start)))) {
					next = there;
					break;
				}
			}
			if (next == null || !footing(mob, level, next)) {
				break;
			}
			at = next;
		}
		return at;
	}

	private static boolean footing(EnemyHeroEntity mob, ServerLevel level, Vec3 at) {
		BlockHitResult ground = Rays.clip(level, new ClipContext(at.add(0, 0.1, 0), at.add(0, -DROP, 0), ClipContext.Block.COLLIDER,
			ClipContext.Fluid.ANY, mob));
		if (ground.getType() == HitResult.Type.MISS) {
			return false;
		}
		return !level.getFluidState(ground.getBlockPos()).is(FluidTags.LAVA) && !level.getBlockState(ground.getBlockPos().above()).is(BlockTags.FIRE);
	}
}
