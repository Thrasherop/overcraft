package dev.overcraft.entity.enemy;

import dev.overcraft.Ow;
import dev.overcraft.entity.AnaDartEntity;
import dev.overcraft.entity.SleepDartEntity;
import dev.overcraft.hero.Allies;
import dev.overcraft.hero.Blow;
import dev.overcraft.hero.Combat;
import dev.overcraft.hero.Effects;
import dev.overcraft.hero.Hero;
import dev.overcraft.hero.HeroManager;
import dev.overcraft.hero.HeroSounds;
import dev.overcraft.hero.Sleep;
import dev.overcraft.registry.OcSounds;
import dev.overcraft.sombra.Hack;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;

import java.util.ArrayList;
import java.util.List;

import static dev.overcraft.ana.Ana.MUZZLE_AHEAD;
import static dev.overcraft.ana.Ana.MUZZLE_RIGHT;
import static dev.overcraft.ana.Ana.MUZZLE_UP;
import static dev.overcraft.ana.AnaStats.DART_SPEED;
import static dev.overcraft.ana.AnaStats.HEALTH;
import static dev.overcraft.ana.AnaStats.RIFLE_AMMO;
import static dev.overcraft.ana.AnaStats.RIFLE_DAMAGE;
import static dev.overcraft.ana.AnaStats.RIFLE_HEAL;
import static dev.overcraft.ana.AnaStats.RIFLE_OVER;
import static dev.overcraft.ana.AnaStats.RIFLE_RECOVERY;
import static dev.overcraft.ana.AnaStats.RIFLE_RELOAD;
import static dev.overcraft.ana.AnaStats.SLEEP_CAST;
import static dev.overcraft.ana.AnaStats.SLEEP_COOLDOWN;
import static dev.overcraft.ana.AnaStats.SLEEP_DAMAGE;
import static dev.overcraft.ana.AnaStats.SLEEP_DART_SPEED;
import static dev.overcraft.ana.AnaStats.SLEEP_FIRE_AT;
import static dev.overcraft.ana.AnaStats.SLEEP_TIME;

/**
 * Enemy Ana (#202): her Biotic Rifle unscoped (her own AnaDartEntity: 125 m/s, 75 over 0.5 s, no crit), at a hurt monster in sight
 * whenever there's one (75 at half: mend) each 0.8 s, else at her target with a pause after each; 15 then her 1.5 s reload. Her Sleep
 * Dart (her own SleepDartEntity: 1 s cast, the dart 0.3 s in, 60 m/s, 14 s cooldown from the cast's end) at a target within 12 m: 5 s
 * asleep, 2 s for a player not in hero mode. She holds her fire on a sleeper, so it's the others who wake them. No scope, Biotic
 * Grenade or Nano Boost, and her healing doesn't heal her (ours). Drops glass bottles (ours).
 */
public class EnemyAna extends EnemyHeroEntity {
	/** What she keeps from a target, m (ours). */
	private static final double NEAR = 10, FAR = 28;
	/** How far she heals a monster from, m (ours: as far as she fights). */
	private static final double HEAL_RANGE = FAR;
	/** She throws a Sleep Dart at a target within this, m (ours: near enough to see it's her, and for the dart to get there). */
	private static final double SLEEP_WITHIN = 12;
	/** How long a player who isn't in hero mode sleeps, s (ours: they lie still with other monsters round them; her 5 s would be their death). */
	private static final double SLEEP_PLAIN_PLAYER = 2;

	private int ammo = RIFLE_AMMO;
	/** Whose turn it is: a hurt monster's, or her target's. */
	private boolean healNext = true;
	private int reload = -1;
	private int wait;
	/** Ticks into her Sleep Dart's cast (-1: none). */
	private int sleepCast = -1;
	private int sleepCooldown;

	/** A dart's 75 landing: Overwatch points a tick, ticks left. */
	private record Dose(LivingEntity target, boolean heal, AnaDartEntity dart, double perTick, int ticks) {
	}

	private List<Dose> doses = new ArrayList<>();

	public EnemyAna(EntityType<? extends EnemyAna> type, Level level) {
		super(type, level);
	}

	public static net.minecraft.world.entity.ai.attributes.AttributeSupplier.Builder createAttributes() {
		return attributes(HEALTH, dev.overcraft.hero.OwMovement.RUN_SPEED);
	}

	@Override
	public Hero hero() {
		return Hero.ANA;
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
		return Items.GLASS_BOTTLE;
	}

	@Override
	protected @Nullable SoundEvent sound(String name) {
		return thirdPerson(n -> BuiltInRegistries.SOUND_EVENT.getValue(dev.overcraft.Overcraft.id("ana." + n)), name);
	}

	/** A new target or none: a Sleep Dart not yet thrown is dropped (its cooldown runs). */
	@Override
	protected void targetChanged() {
		sleepCast = -1;
	}

	@Override
	public void tick() {
		super.tick();
		if (level().isClientSide() || doses.isEmpty()) {
			return;
		}
		// her doses land their share (as Ana.tickDoses), hers still when she's just died
		List<Dose> next = new ArrayList<>();
		for (Dose d : doses) {
			if (!d.target.isAlive() || d.target.isRemoved()) {
				continue;
			}
			land(d, d.perTick);
			if (d.ticks > 1) {
				next.add(new Dose(d.target, d.heal, d.dart, d.perTick, d.ticks - 1));
			}
		}
		doses = next;
	}

	private void land(Dose d, double amount) {
		if (d.heal) {
			mend(d.target, amount);
		} else {
			deal(d.target, shotSource(d.dart), amount, Blow.weapon(false));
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
		if (sleepCooldown > 0) {
			sleepCooldown--;
		}
		if (reload >= 0 && ++reload >= Ow.ticks(RIFLE_RELOAD)) {
			reload = -1;
			ammo = RIFLE_AMMO;
		}
		if (sleepCast >= 0 && (Sleep.aiHeld(this) || Hack.silenced(this))) {
			// held or hacked in the cast: it's lost
			sleepCast = -1;
		}
	}

	@Override
	protected void fight(ServerLevel level, LivingEntity target, double distance, boolean sees) {
		// (asked every tick: it looks round twice a second)
		LivingEntity friend = hurtFriend(level, HEAL_RANGE);
		if (friend != null && (friend.getHealth() >= friend.getMaxHealth() || !Allies.isAlly(this, friend))) {
			friend = null;
		}
		if (sleepCast >= 0) {
			if (sleepCast == Ow.ticks(SLEEP_FIRE_AT)) {
				throwSleep(level, target);
			}
			if (++sleepCast >= Ow.ticks(SLEEP_CAST)) {
				sleepCast = -1;
			}
			return;
		}
		if (sees && distance <= SLEEP_WITHIN && sleepCooldown <= 0 && !Sleep.asleep(target) && !Hack.silenced(this)) {
			sleepCast = 0;
			sleepCooldown = Ow.ticks(SLEEP_COOLDOWN + SLEEP_CAST);
			Combat.animate(this, "cast_sleep");
			play(level, "sleep.cast", getEyePosition(), 100);
			return;
		}
		// (a hurt monster and her target in turn, or with one always hurt she'd never shoot: ours)
		boolean heal = friend != null && (healNext || !sees || Sleep.asleep(target)) && getSensing().hasLineOfSight(friend);
		if (heal) {
			lookAt(friend, 90, 90);
			getLookControl().setLookAt(friend, 90, 90);
		}
		if (reload >= 0 || wait > 0 || !heal && (!sees || Sleep.asleep(target))) {
			return;
		}
		shoot(level, heal ? friend : target, heal);
		healNext = !heal;
		wait = Ow.ticks(RIFLE_RECOVERY) + (heal ? 0 : pause());
		if (--ammo <= 0) {
			reload = 0;
			Combat.animate(this, "reload");
			play(level, "reload", position(), 30);
		}
	}

	// ---- the Biotic Rifle ----

	/** One unscoped dart at {@code at}'s middle: hers has no spread, so at a target only the difficulty's, at a friend none. */
	private void shoot(ServerLevel level, LivingEntity at, boolean heal) {
		Vec3 look = bodyOf(at).subtract(getEyePosition()).normalize();
		Vec3 from = fromEyes(look, MUZZLE_RIGHT, MUZZLE_UP, MUZZLE_AHEAD);
		Vec3 dir = bodyOf(at).subtract(from).normalize();
		if (!heal) {
			dir = dev.overcraft.sombra.Sombra.cone(dir, spread(0), random);
		}
		AnaDartEntity dart = new AnaDartEntity(this, level);
		dart.launch(from, dir, Ow.speed(DART_SPEED));
		level.addFreshEntity(dart);
		Combat.animate(this, "fire");
		play(level, "rifle.fire", getEyePosition(), 100);
		play(level, "rifle.bolt", getEyePosition(), 45);
		play(level, "rifle.dart.shot", from, 60);
		Effects.play(level, "ana_fire", from, dir, this, 0, this);
	}

	/** One of her darts reached a hurt monster ({@code heal}) or whom she may hurt, at {@code at} (AnaDartEntity): 75 over 0.5 s (as Ana.dose). */
	public void dose(ServerLevel level, LivingEntity target, boolean heal, AnaDartEntity dart, Vec3 at) {
		int ticks = Math.max(1, Ow.ticks(RIFLE_OVER));
		double amount = heal ? RIFLE_HEAL : RIFLE_DAMAGE;
		Dose d = new Dose(target, heal, dart, amount / ticks, ticks);
		if (isRemoved()) {
			// she's gone and ticks no more: all of it now (ours)
			land(d, amount);
		} else {
			doses.add(d);
		}
		Effects.play(level, heal ? "ana_heal_hit" : "ana_harm_hit", at, Vec3.ZERO, null, 0, this);
		Vec3 middle = target.getBoundingBox().getCenter();
		if (target instanceof ServerPlayer player) {
			HeroSounds.toOwner(player, OcSounds.ANA_DAMAGE_TARGET);
			HeroSounds.at(level, OcSounds.ANA_DAMAGE_3P, middle, 80, player);
		} else {
			play(level, heal ? "rifle.heal" : "rifle.damage", middle, 80);
		}
	}

	// ---- the Sleep Dart ----

	private void throwSleep(ServerLevel level, LivingEntity target) {
		Vec3 look = bodyOf(target).subtract(getEyePosition()).normalize();
		Vec3 from = fromEyes(look, MUZZLE_RIGHT, MUZZLE_UP, MUZZLE_AHEAD);
		SleepDartEntity dart = new SleepDartEntity(this, level);
		dart.launch(from, dev.overcraft.sombra.Sombra.cone(bodyOf(target).subtract(from).normalize(), spread(0), random), Ow.speed(SLEEP_DART_SPEED));
		level.addFreshEntity(dart);
		play(level, "sleep.dart.shot", from, 60);
	}

	/** Her Sleep Dart hit {@code hit} (SleepDartEntity): 5, then the sleep. A player it did nothing to (a raised shield, creative) stays awake (ours). */
	public void sleepHit(SleepDartEntity dart, ServerLevel level, Entity hit, Vec3 at) {
		if (!(hit instanceof LivingEntity target) || !target.isAlive() || !Allies.canHurt(this, target)) {
			return;
		}
		// its 5 first, then the sleep: the dart's own hit doesn't wake them
		float dealt = deal(target, shotSource(dart), SLEEP_DAMAGE, Blow.ability("sleep_dart"));
		if (dart.isRemoved()) {
			// a barrier between it and them took it (SleepDartEntity, #104)
			return;
		}
		if (target.isAlive() && (dealt > 0 || !(target instanceof Player))) {
			Sleep.put(target, target instanceof Player player && !HeroManager.inHeroPlay(player) ? SLEEP_PLAIN_PLAYER : SLEEP_TIME);
		}
		Effects.play(level, "ana_sleep_hit", at, Vec3.ZERO, null, 0, this);
	}
}
