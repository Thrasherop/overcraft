package dev.overcraft.hero;

import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityReference;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.NeutralMob;
import net.minecraft.world.entity.OwnableEntity;
import net.minecraft.world.entity.ai.memory.MemoryModuleType;
import net.minecraft.world.entity.animal.allay.Allay;
import net.minecraft.world.entity.animal.golem.CopperGolem;
import net.minecraft.world.entity.animal.golem.IronGolem;
import net.minecraft.world.entity.animal.golem.SnowGolem;
import net.minecraft.world.entity.boss.enderdragon.EnderDragon;
import net.minecraft.world.entity.boss.wither.WitherBoss;
import net.minecraft.world.entity.decoration.ArmorStand;
import net.minecraft.world.entity.decoration.Mannequin;
import net.minecraft.world.entity.monster.ElderGuardian;
import net.minecraft.world.entity.monster.Enemy;
import net.minecraft.world.entity.monster.Enderman;
import net.minecraft.world.entity.monster.piglin.Piglin;
import net.minecraft.world.entity.monster.warden.Warden;
import net.minecraft.world.entity.monster.zombie.ZombifiedPiglin;
import net.minecraft.world.entity.npc.villager.AbstractVillager;
import net.minecraft.world.entity.player.Player;

/**
 * Whose side a creature is on, for a hero: the one place for it (#99, #190). Two sides, as in Overwatch:
 * <ul>
 * <li><b>Allies</b> (healed, buffed, shots pass through): players unless scoreboard teams say otherwise (no teams: co-op),
 * pets of the hero or of an allied player, and the friendly kinds: villagers, iron, snow and copper golems and allays. One that
 * turns on the hero's side ({@link #hostile}: an angered golem) is an enemy for as long as Minecraft keeps it so.</li>
 * <li><b>Enemies</b>: everything else alive. <b>The owner's rule, 2026-12-10: "Unless something is explicitly friendly (e.g. a
 * villager, iron golem) then they are attackable. Full stop."</b> A pig, a calm enderman, a wolf, a bat: every lock, area, mine, crit
 * and reward treats them as any other enemy. Don't bring back a third group for neutral or calm mobs: there was one, and
 * every weapon added since skipped them again (#158, #162, Deadeye, Moira's beam).</li>
 * </ul>
 * An armor stand or a mannequin is a thing, not a creature ({@link #isBystander}): shots break it, nothing locks on it and it
 * pays nothing. An enemy hero (the mob) as the shooter keeps to its own enemies ({@link #threatens}): it doesn't hunt livestock.
 */
public final class Allies {
	private Allies() {
	}

	public static boolean isAlly(LivingEntity hero, Entity other) {
		return other != hero && other instanceof LivingEntity living && living.isAlive() && !other.isSpectator() && wasAlly(hero, other);
	}

	/** Whether other is (or, just dead, was) on the hero's side: isAlly without its alive check (the kill feed). */
	public static boolean wasAlly(LivingEntity hero, Entity other) {
		return other != hero && other instanceof LivingEntity && friendly(hero, other) && !hostile(hero, other);
	}

	/** On the hero's side by what it is, before asking what it's doing (players, their pets, the friendly kinds). */
	private static boolean friendly(LivingEntity hero, Entity other) {
		if (hero instanceof dev.overcraft.entity.enemy.EnemyHeroEntity) {
			// an enemy hero (#46) is on the monsters' side: its shots pass through zombies and skeletons and take players, their
			// pets, villagers and golems (ours). Without this a player with no scoreboard team was its ally (playersAllied, both
			// teams null). Only asked with an enemy hero as the shooter: no player's rule changes
			return other instanceof Enemy && !(other instanceof Player);
		}
		if (other instanceof Player player) {
			return playersAllied(hero, player);
		}
		if (other instanceof OwnableEntity ownable && ownable.getOwner() instanceof LivingEntity owner) {
			return owner == hero || (owner instanceof Player p && playersAllied(hero, p));
		}
		return other instanceof AbstractVillager || other instanceof IronGolem || other instanceof SnowGolem
			|| other instanceof CopperGolem || other instanceof Allay;
	}

	/**
	 * Whether this mob is fighting the hero or the hero's side now: its target (DefendVillageTargetGoal, HurtByTargetGoal, a
	 * brain's attack target), or the anger Minecraft keeps after losing sight of them (NeutralMob: an iron golem's, a
	 * wolf's, a bee's). Players and their pets answer to their owner's side, never to this.
	 */
	private static boolean hostile(LivingEntity hero, Entity other) {
		if (!(other instanceof Mob mob) || other instanceof OwnableEntity ownable && ownable.getOwner() != null) {
			return false;
		}
		long now = mob.level().getGameTime();
		LivingEntity target = mob.getTarget();
		if (target == null && mob.getBrain().hasMemoryValue(MemoryModuleType.ATTACK_TARGET)) {
			// a brain's own target, which Mob.getTarget doesn't read for every mob: a Zombie Nautilus's, a provoked Nautilus's
			target = mob.getBrain().getMemory(MemoryModuleType.ATTACK_TARGET).orElse(null);
		}
		if (target != null && (target == hero || friendly(hero, target))) {
			remember(mob, target);
			return true;
		}
		if (mob.level() instanceof ServerLevel level && other instanceof NeutralMob neutral && neutral.isAngry()) {
			if (hero instanceof Player && neutral.isAngryAtAllPlayers(level)) {
				return true;
			}
			EntityReference<LivingEntity> angryAt = neutral.getPersistentAngerTarget();
			if (angryAt != null && (angryAt.matches(hero) || EntityReference.getLivingEntity(angryAt, level) instanceof LivingEntity at && friendly(hero, at))) {
				return true;
			}
		}
		// it hit the hero's side a moment ago, or was at them when it was put to sleep: a llama between spits (its goal ends on each,
		// Llama.didSpit), a goat between rams (a position in its brain, not a target), a held panda
		Fight fight = FIGHTS.get(mob.getUUID());
		if (fight != null) {
			if (now < fight.at || now - fight.at > MEMORY) {
				FIGHTS.remove(mob.getUUID());
			} else if (fight.with.equals(hero.getUUID()) || mob.level().getPlayerByUUID(fight.with) instanceof Player p && friendly(hero, p)) {
				return true;
			}
		}
		return false;
	}

	/** Whom a mob was last fighting and when (game time), so the rule doesn't flicker between its blows. */
	private record Fight(java.util.UUID with, long at) {
	}

	private static final java.util.Map<java.util.UUID, Fight> FIGHTS = new java.util.concurrent.ConcurrentHashMap<>();
	/** How long it counts (ours): 5 s, longer than a llama's spit or a goat's ram takes to come round, and than a sleep's hold. */
	private static final long MEMORY = 100;

	/** {@code mob} is fighting {@code victim} now (its target, a blow it just landed: Overcraft's AFTER_DAMAGE; before a hold clears its target). */
	public static void remember(Mob mob, Entity victim) {
		if (!mob.level().isClientSide()) {
			if (FIGHTS.size() > 512) {
				long now = mob.level().getGameTime();
				FIGHTS.values().removeIf(f -> now - f.at > MEMORY);
			}
			FIGHTS.put(mob.getUUID(), new Fight(victim.getUUID(), mob.level().getGameTime()));
		}
	}

	/** The world stopped. */
	public static void clear() {
		FIGHTS.clear();
	}

	/** Monsters by Minecraft's class that leave you alone until provoked. For {@link #threatens} only: they're enemies like any other (#190). */
	private static boolean calmByNature(Entity other) {
		return other instanceof Piglin || other instanceof ZombifiedPiglin || other instanceof Enderman;
	}

	/** An unowned mount carrying someone against the hero (a drowned's Nautilus, a skeleton's horse): the same fight. */
	private static boolean carriesAnEnemy(LivingEntity hero, Entity other) {
		if (other instanceof Player) {
			return false;
		}
		for (Entity rider : other.getPassengers()) {
			if (rider instanceof Player player ? !friendly(hero, player) : rider instanceof Enemy && !calmByNature(rider) || hostile(hero, rider)) {
				return true;
			}
		}
		return false;
	}

	/** The hero themself or an ally: what support abilities like Protection Suzu affect. */
	public static boolean isSelfOrAlly(LivingEntity hero, Entity other) {
		return other == hero || isAlly(hero, other);
	}

	/** An enemy, alive and here: anything alive that isn't an ally (#190). */
	public static boolean isEnemy(LivingEntity hero, Entity other) {
		return other != hero && other instanceof LivingEntity living && living.isAlive() && !other.isSpectator() && opposed(hero, other);
	}

	/** Against the hero, alive or just dead. */
	private static boolean opposed(LivingEntity hero, Entity other) {
		return enemyRule(wasAlly(hero, other), other instanceof ArmorStand || other instanceof Mannequin, hero instanceof Player, threat(hero, other));
	}

	/** Not an ally: an enemy (the owner's rule, #190), unless it's a thing. An enemy hero's enemies are only those in its fight. Tested: EnemyRuleTest. */
	static boolean enemyRule(boolean ally, boolean thing, boolean playerHero, boolean threat) {
		return !ally && (playerHero ? !thing : threat);
	}

	/**
	 * An enemy that's in the fight, not just attackable: another team's player or their pet, a monster, anything fighting the hero's
	 * side. <b>Never a test for who can be hit or locked</b> (isEnemy is): it's for what picks by itself to take these first (a turret,
	 * B.O.B.), for who hits back, and for the Play of the Game's score (the owner: cows don't make a highlight).
	 */
	public static boolean threatens(LivingEntity hero, Entity other) {
		return other != hero && other instanceof LivingEntity && !wasAlly(hero, other) && threat(hero, other);
	}

	private static boolean threat(LivingEntity hero, Entity other) {
		return other instanceof Player || other instanceof Enemy && !calmByNature(other) || hostile(hero, other)
			|| carriesAnEnemy(hero, other)
			// a pet of a player who isn't on the hero's side (friendly said no, and it has an owner)
			|| other instanceof OwnableEntity ownable && ownable.getOwner() != null;
	}

	/** Against the hero or, just dead, was: the one definition (kill lines ask this, Voice.onKill). */
	public static boolean wasEnemy(LivingEntity hero, Entity other) {
		return other != hero && other instanceof LivingEntity && opposed(hero, other);
	}

	/**
	 * A thing Minecraft makes of a living entity: an armor stand, a mannequin. Never a mob (#190). Doing something to one earns nothing
	 * (Combat.credit). Without an alive check: a kill's credit is asked after the death.
	 */
	public static boolean isBystander(LivingEntity hero, Entity other) {
		return other != hero && other instanceof LivingEntity && !wasAlly(hero, other) && !opposed(hero, other);
	}

	/**
	 * Whether the hero's aimed attacks (a shot along their aim, quick melee, Whip Shot) hurt other: anything alive that isn't
	 * an ally, or an ally with the hero's friendly fire on (a hero option, off by default: Overwatch has none, #20). An armor stand takes it as Minecraft's own arrow or punch (it breaks in
	 * two quick hits), and gives nothing back.
	 */
	public static boolean canHurt(LivingEntity hero, Entity other) {
		// (not what the hero is riding: a hitscan's way starts inside their mount, and they aren't aiming at it)
		boolean here = other != hero && other != hero.getVehicle() && other instanceof LivingEntity living && living.isAlive() && !other.isSpectator();
		boolean ally = isAlly(hero, other);
		return hurtRule(here, ally, hero instanceof Player player && HeroManager.options(player).friendlyFire(), other instanceof LivingEntity living && Combat.phaseStops(living));
	}

	/** Who the server's copy of a shot takes (OwProjectile.canHitEntity; the client's asks nothing): through the phased, unless they're the owner's side. Tested: ShotRuleTest. */
	public static boolean shotRule(boolean vanilla, boolean phased, boolean ownSide) {
		return vanilla && (!phased || ownSide);
	}

	/** canHurt without the phase: is it against this hero at all? For what's theirs rather than them (Sombra's hack of a deployable): a phased owner still owns it. */
	public static boolean againstHero(LivingEntity hero, Entity other) {
		boolean here = other != hero && other != hero.getVehicle() && other instanceof LivingEntity living && living.isAlive() && !other.isSpectator();
		return hurtRule(here, isAlly(hero, other), hero instanceof Player player && HeroManager.options(player).friendlyFire(), false);
	}

	/**
	 * canHurt's rule. The phased aren't hit at all: W Status effect rev 408841 "unable to be hit by enemy attacks", W Kiriko rev 408632 "pass through them": a hit passes on to whatever is behind them,
	 * and spends nothing. D: the trackers' filters, m_4EA686DB 20 or 148 (M that bits 16 and 4 are this). This is the one place every aimed hit asks (the kits, OwProjectile for what flies). Package-private for PhaseRulesTest.
	 */
	static boolean hurtRule(boolean here, boolean ally, boolean friendlyFire, boolean phased) {
		return !phased && (here && !ally || friendlyFire && ally);
	}

	/**
	 * Whether the hero's abilities that take everyone in reach, without aiming at them (a burst, a field, a wave, a swing),
	 * touch other: an enemy, an armor stand, or an ally with friendly fire on.
	 */
	public static boolean areaHits(LivingEntity hero, Entity other) {
		return !(other instanceof LivingEntity living && Combat.phaseStops(living)) && areaTouches(hero, other);
	}

	/** The same whether or not it's phased: Gravitic Flux's lift alone: its filter (1E41) is mask 16, no bit 4 (M); W "completely unaffected". */
	public static boolean areaTouches(LivingEntity hero, Entity other) {
		return isEnemy(hero, other) || other instanceof LivingEntity living && living.isAlive() && !other.isSpectator() && isBystander(hero, other)
			|| friendlyFireOn(hero) && isAlly(hero, other);
	}

	/**
	 * What a lock-on takes (Deadeye, Juno's torpedoes, Moira's grasp, a turret): any enemy, a calm enderman or a pig included (#190), or an
	 * ally with friendly fire on.
	 */
	public static boolean lockOn(LivingEntity hero, Entity other) {
		return !(other instanceof LivingEntity living && Combat.phaseStops(living))
			&& (isEnemy(hero, other) || friendlyFireOn(hero) && isAlly(hero, other));
	}

	private static boolean friendlyFireOn(LivingEntity hero) {
		return hero instanceof Player player && HeroManager.options(player).friendlyFire();
	}

	/**
	 * A boss is too big to carry off (#101: Catnapper's tether). Ours: Overwatch has no bosses and its data has no such rule,
	 * only tanks pulled more slowly (W; no Minecraft mob counts as a tank: Sleep). The same bosses sleep and stun.
	 */
	public static boolean isBoss(Entity other) {
		return other instanceof EnderDragon || other instanceof WitherBoss || other instanceof Warden || other instanceof ElderGuardian;
	}

	private static boolean playersAllied(LivingEntity hero, Player other) {
		if (hero.getTeam() == null && other.getTeam() == null) {
			return true;
		}
		return hero.isAlliedTo(other);
	}
}
