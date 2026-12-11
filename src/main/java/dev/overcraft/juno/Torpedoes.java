package dev.overcraft.juno;

import dev.overcraft.Ow;
import dev.overcraft.hero.Allies;
import dev.overcraft.hero.Combat;
import dev.overcraft.hero.Effects;
import dev.overcraft.hero.HeroState;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.damagesource.DamageTypes;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;

import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;

import static dev.overcraft.juno.JunoStats.*;

/**
 * Juno's Pulsar Torpedoes (her graphs 4695, 4B99 per target, 4795 on allies, 47DD on the torpedo; juno-map.md). The right
 * button starts the lock (a toggle: her data's default); for up to 4 s every ally or enemy creature in sight within 40 m
 * (45 once it's being locked) near her aim gathers a lock, 0.35 s at 5 m to 1.0 s at 40 m; the left button (or the right
 * again, or the 4 s up) fires one homing torpedo at each locked target 0.08 s apart from her back pod. Allies: 85 at once and
 * 50 over 2.5 s; enemies 85, stopped by blocks. 10 s cooldown, 2 s with nothing locked. While locking she can't shoot.
 */
public final class Torpedoes {
	/** One torpedo in flight: from whom, at whom, where it is, healing or not. */
	private record Flying(ServerPlayer juno, LivingEntity target, Vec3[] at, boolean heal, long launched) {
	}

	/** A heal over time on an ally: how much a tick, until when. */
	private record Heal(ServerPlayer juno, LivingEntity ally, double perTick, long until) {
	}

	private static final List<Flying> FLYING = new ArrayList<>();
	private static final List<Heal> HEALS = new ArrayList<>();

	private Torpedoes() {
	}

	/** Each tick of her kit (after the buttons' edges are known). */
	static void tick(ServerPlayer player, HeroState s, boolean rightPressed, boolean leftPressed) {
		if (s.junoFiring.size() > 0) {
			launch(player, s);
			return;
		}
		if (s.junoLock < 0) {
			if (rightPressed && s.ability3Cooldown <= 0) {
				s.junoLock = 0;
				s.junoLockProgress.clear();
				s.junoLocked.clear();
				s.junoVolley = 0;
				Combat.animate(player, "torpedo_lock");
			}
			return;
		}
		s.junoLock++;
		track(player, s);
		// the buttons go live 0.4 s in, or with the first lock (4695 #893 v15541 -> #921, #922 -> #923: v24728). With her default
		// options (Toggle on, Swap off: #869, #1052 false) the left button fires, only with something locked (#1055 -> #1053 ->
		// #1056), and the right cancels, with or without (#1057 -> #1054 sets the end and skips the launches, #928 true); the prompts
		// say the same (#1051). Four seconds up, what's locked goes (#1110 -> #952)
		boolean live = s.junoLock >= Ow.ticks(LOCK_BUTTONS_FROM) || !s.junoLocked.isEmpty();
		if (live && rightPressed) {
			// nothing launched, so the 2 s of a lock with no targets (#962 -> #931; 10 s comes with a launch, M)
			s.junoLocked.clear();
			fire(player, s);
		} else if (live && leftPressed && !s.junoLocked.isEmpty() || s.junoLock >= Ow.ticks(LOCK_WINDOW)) {
			fire(player, s);
		}
	}

	/** Every candidate in sight near her aim gathers its lock; out of sight or range it pauses (W), never resets. */
	private static void track(ServerPlayer player, HeroState s) {
		ServerLevel level = player.level();
		Vec3 eye = player.getEyePosition();
		Vec3 look = player.getViewVector(1.0f);
		double cos = Math.cos(Math.toRadians(LOCK_CONE / 2));
		java.util.Set<Integer> filling = new java.util.HashSet<>();
		java.util.Map<Integer, double[]> fills = new java.util.HashMap<>();
		for (LivingEntity e : level.getEntitiesOfClass(LivingEntity.class, player.getBoundingBox().inflate(LOCK_RANGE + LOCK_FORGIVE),
			e -> e != player && e.isAlive() && !e.isSpectator() && (Allies.isAlly(player, e) || Allies.lockOn(player, e)))) {
			int id = e.getId();
			if (s.junoLocked.contains(id)) {
				continue;
			}
			Vec3 to = e.getBoundingBox().getCenter().subtract(eye);
			double d = to.length();
			boolean started = s.junoLockProgress.containsKey(id);
			if (d > (started ? LOCK_RANGE + LOCK_FORGIVE : LOCK_RANGE) || d < 1.0E-3 || to.scale(1 / d).dot(look) < cos
				|| dev.overcraft.hero.Rays.clip(level, new ClipContext(eye, e.getBoundingBox().getCenter(), ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, player))
					.getType() != HitResult.Type.MISS) {
				continue;
			}
			// lock time by distance (4B99 #193): 0.35 s at 5 m or nearer, 1.0 s at 40 m; Familiar Vitals x0.65 on allies (step 6)
			double need = Math.min(LOCK_MAX, LOCK_MAX - (LOCK_MAX - LOCK_MIN) * (40 - d) / 35)
				* (Allies.isAlly(player, e) && dev.overcraft.hero.HeroManager.hasPerk(player, dev.overcraft.hero.Perk.JUNO_FAMILIAR_VITALS)
					? FAMILIAR_VITALS : 1);
			int progress = s.junoLockProgress.getOrDefault(id, 0) + 1;
			s.junoLockProgress.put(id, progress);
			fills.put(id, new double[] {need, Math.min(1, progress / (double) Ow.ticks(need))});
			if (progress >= Ow.ticks(need)) {
				s.junoLocked.add(id);
				// the lock marker (0727.116, a HUD element on the target's hp 0001): her client draws it (variant: who locked it)
				Effects.play(level, "juno_locked", e.position(), Vec3.ZERO, e, player.getId(), player);
				// locked (4B99's message 227D -> 4695 #1121 effect 56DC), in her head
				JunoSounds.own(player, "torpedo.lock_target");
			} else {
				filling.add(id);
			}
		}
		ticking(player, s, filling);
		marks(player, s, filling, fills);
	}

	/**
	 * Her client's marks close in with each fill (0727.116's 646D: M): told when one starts or comes back, with how far it's got, and when it stops. A locked one has its own message.
	 */
	private static void marks(ServerPlayer player, HeroState s, java.util.Set<Integer> filling, java.util.Map<Integer, double[]> fills) {
		ServerLevel level = player.level();
		for (int id : filling) {
			Entity e = level.getEntity(id);
			if (e != null && !s.junoLockFilling.contains(id)) {
				double[] f = fills.get(id);
				Effects.play(level, "juno_lock_fill", e.position(), new Vec3(f[0], f[1], 0), e, player.getId(), player);
			}
		}
		for (int id : s.junoLockFilling) {
			Entity e = level.getEntity(id);
			if (e != null && !filling.contains(id)) {
				Effects.play(level, "juno_lock_unfill", e.position(), Vec3.ZERO, e, player.getId(), player);
			}
		}
		s.junoLockFilling.clear();
		s.junoLockFilling.addAll(filling);
	}

	/**
	 * Each target's lock tick while its lock fills (4B99 #220 effect 5C17, at the target, for her only: 65 m), stopped as it
	 * locks or stops filling. A stop names the sound, not one copy of it, so the targets still filling start theirs again;
	 * each one's file (1.0 s, the longest lock) again as it ends.
	 */
	private static void ticking(ServerPlayer player, HeroState s, java.util.Set<Integer> filling) {
		long now = player.level().getGameTime();
		if (!filling.containsAll(s.junoLockTicking.keySet())) {
			JunoSounds.stopFor(player, "torpedo.locking.loop");
			s.junoLockTicking.clear();
		}
		for (int id : filling) {
			Long since = s.junoLockTicking.get(id);
			Entity e = player.level().getEntity(id);
			if (e != null && (since == null || now - since >= Ow.ticks(LOCKING_LOOP))) {
				JunoSounds.forOne(player, "torpedo.locking.loop", e.getBoundingBox().getCenter(), 65);
				s.junoLockTicking.put(id, now);
			}
		}
	}

	/** The lock ends: with targets their torpedoes go (0.08 s apart) and 10 s of cooldown; with none, 2 s. */
	private static void fire(ServerPlayer player, HeroState s) {
		s.junoLock = -1;
		s.junoLockProgress.clear();
		ticking(player, s, java.util.Set.of());
		marks(player, s, java.util.Set.of(), java.util.Map.of());
		// the fire state's start (4695 #938 onBegin -> #1132 -> #934 effect 520D, 70 m; L which of its pair is the usual one).
		// The cancel takes the same pair (#943 false -> #1139 -> #1132: L)
		JunoSounds.split(player, "torpedo.fire", player.getEyePosition(), 70);
		if (s.junoLocked.isEmpty()) {
			s.ability3Cooldown = Ow.ticks(TORPEDO_COOLDOWN_NONE);
			Combat.animate(player, "torpedo_cancel");
			locksGone(player);
			return;
		}
		// "Support inbound!" with more allies locked than enemies (#1239 op73(v9293, v58608) true -> #1165, M), else
		// "Pulsars inbound!" (#1227)
		int allies = 0;
		for (int id : s.junoLocked) {
			if (player.level().getEntity(id) instanceof LivingEntity e && Allies.isAlly(player, e)) {
				allies++;
			}
		}
		dev.overcraft.hero.Voice.say(player, allies > s.junoLocked.size() - allies ? "torpedo_ally" : "torpedo", 1);
		s.junoFiring.addAll(s.junoLocked);
		s.junoLocked.clear();
		s.junoFireClock = 1;
		s.junoLockedOn = 0;
		s.ability3Cooldown = Ow.ticks(TORPEDO_COOLDOWN);
		Combat.animate(player, "torpedo_fire");
	}

	/** One torpedo every 0.08 s from the pod on her back (hp 048D / 048E: 1.35 m up, 0.19 m behind, M sides). */
	private static void launch(ServerPlayer player, HeroState s) {
		s.junoFireClock += 1 / (TORPEDO_GAP * 20);
		while (s.junoFireClock >= 1 && !s.junoFiring.isEmpty()) {
			s.junoFireClock -= 1;
			Entity e = player.level().getEntity(s.junoFiring.remove(0));
			if (!(e instanceof LivingEntity target) || !target.isAlive()) {
				continue;
			}
			float yaw = player.getYRot() * (float) (Math.PI / 180);
			Vec3 back = new Vec3(Math.sin(yaw), 0, -Math.cos(yaw)).scale(0.19);
			Vec3 side = new Vec3(Math.cos(yaw), 0, Math.sin(yaw)).scale(s.junoFiring.size() % 2 == 0 ? 0.04 : -0.04);
			Vec3 from = player.position().add(0, 1.35, 0).add(back).add(side);
			boolean heal = Allies.isAlly(player, target);
			FLYING.add(new Flying(player, target, new Vec3[] {from}, heal, player.level().getGameTime()));
			Effects.play(player.level(), "juno_torpedo", from, Vec3.ZERO, target, heal ? 1 : 0, player);
			// each torpedo leaving the pod (#814 / #779 effect 5199, 70 m); its flight loop is her clients' (JunoSounds)
			JunoSounds.split(player, "torpedo.launch", from, 70);
		}
	}

	/** Each server tick: the torpedoes home in at 24 m/s (the enemy's from 7.2 m/s: D 2960 0.3, M), and the heals tick. */
	public static void tickAll(MinecraftServer server) {
		for (Iterator<Flying> it = FLYING.iterator(); it.hasNext(); ) {
			Flying f = it.next();
			ServerLevel level = f.juno.level();
			long age = level.getGameTime() - f.launched;
			if (!f.target.isAlive() || f.target.isRemoved() || f.juno.isRemoved() || age > Ow.ticks(TORPEDO_LIFE)) {
				it.remove();
				continue;
			}
			Vec3 at = f.at[0];
			Vec3 aim = dev.overcraft.hero.HeroBoxes.middle(f.target);
			// the enemy's starts slow (24 x 0.3) and reaches full speed over its first 0.3 s (ours, M: its curve motion)
			double speed = f.heal ? TORPEDO_SPEED : TORPEDO_SPEED * Math.min(1, ENEMY_LAUNCH + (1 - ENEMY_LAUNCH) * age / Ow.ticks(0.3));
			Vec3 to = aim.subtract(at);
			double step = Ow.speed(speed);
			Vec3 next = to.length() <= step ? aim : at.add(to.normalize().scale(step));
			net.minecraft.world.phys.BlockHitResult wall = f.heal ? null
				: dev.overcraft.hero.Rays.clip(level, new ClipContext(at, next, ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, f.juno));
			if (wall != null && wall.getType() != HitResult.Type.MISS) {
				// damage torpedoes are stopped by terrain (W); healing ones follow their ally through it. The sparks there (5F45,
				// the data's wall hit, along the normal)
				it.remove();
				Effects.play(level, "juno_torpedo_wall", wall.getLocation(), Vec3.atLowerCornerOf(wall.getDirection().getUnitVec3i()),
					f.target, 0, f.juno);
				// contact set 07E9 type 2, the world (8E90, 90 m), for everyone
				JunoSounds.at(level, "torpedo.hit_block", wall.getLocation(), 90);
				continue;
			}
			f.at[0] = next;
			if (next.distanceTo(aim) > 0.6) {
				continue;
			}
			it.remove();
			if (f.heal) {
				float healed = Combat.heal(f.target, TORPEDO_HEAL);
				credit(f.juno, healed);
				HEALS.removeIf(h -> h.ally == f.target);
				HEALS.add(new Heal(f.juno, f.target, TORPEDO_HEAL_OVER_TIME / Ow.ticks(TORPEDO_HEAL_TIME),
					level.getGameTime() + Ow.ticks(TORPEDO_HEAL_TIME)));
				// 4795 #376's heal starts: on her own client the confirm 5A90 (#395 true -> #394), on the rest 56DD: the healed
				// ally's own copy in their head, its 12 m copy at them for everyone else (#395 false -> #434; M the reading)
				JunoSounds.own(f.juno, "torpedo.heal_confirm");
				if (f.target instanceof ServerPlayer ally && ally != f.juno) {
					JunoSounds.own(ally, "torpedo.heal");
					JunoSounds.at(level, "torpedo.heal_3p", ally.getEyePosition(), 12, f.juno, ally);
				} else {
					JunoSounds.at(level, "torpedo.heal_3p", f.target.getEyePosition(), 12, f.juno);
				}
			} else {
				float dealt = Combat.damage(f.target, source(f.juno), TORPEDO_DAMAGE, dev.overcraft.hero.Blow.ability("pulsar_torpedoes").by(dev.overcraft.hero.Hero.JUNO));
				Combat.credit(f.juno, dealt, f.target);
				Combat.addFireForDamage(f.juno, dealt, f.target);
				// contact set 07E9 type 0 (M: characters): B3C5 hers, B3E2 at the hit for the rest (500 m)
				JunoSounds.own(f.juno, "torpedo.hit");
				JunoSounds.at(level, "torpedo.hit_3p", next, 500, f.juno);
				if (dealt > 0) {
					Effects.hitMarker(f.juno, f.target, false);
					lockedOn(f.juno);
				}
			}
			Effects.play(level, "juno_torpedo_hit", next, Vec3.ZERO, f.target, f.heal ? 1 : 0, f.juno);
		}
		HEALS.removeIf(h -> {
			if (!h.ally.isAlive() || h.ally.isRemoved() || h.ally.level().getGameTime() >= h.until) {
				return true;
			}
			credit(h.juno, Combat.heal(h.ally, h.perTick));
			return false;
		});
	}

	/** Locked On: an enemy hit takes 1 s off the torpedoes' cooldown, 5 s at most a firing. */
	private static void lockedOn(ServerPlayer juno) {
		HeroState s = dev.overcraft.hero.HeroManager.state(juno);
		if (s == null || !dev.overcraft.hero.HeroManager.hasPerk(juno, dev.overcraft.hero.Perk.JUNO_LOCKED_ON)) {
			return;
		}
		double take = Math.min(Ow.ticks(LOCKED_ON), Ow.ticks(LOCKED_ON_MAX) - s.junoLockedOn);
		if (take > 0 && s.junoLockedOn == 0) {
			// its cue once a firing (522E #360 onFinished -> #364 effect 68A8: the data's once, at the end of the fire state;
			// ours at the first refunding hit)
			JunoSounds.own(juno, "perk.locked_on");
		}
		if (take > 0) {
			s.junoLockedOn += take;
			s.ability3Cooldown = Math.max(0, s.ability3Cooldown - take);
		}
	}

	private static void credit(ServerPlayer juno, float healed) {
		if (healed > 0) {
			Combat.credit(juno, healed);
			Combat.addFireForHealing(juno, healed);
		}
	}

	/** Damage from her torpedo (an explosion's type would push: a projectile's). */
	private static DamageSource source(ServerPlayer owner) {
		return new DamageSource(owner.level().registryAccess().lookupOrThrow(net.minecraft.core.registries.Registries.DAMAGE_TYPE)
			.getOrThrow(DamageTypes.ARROW), null, owner);
	}

	/** Her client's rings on what she'd locked go with a lock that launched nothing (else they stayed for 5 s: the critique's B2). */
	private static void locksGone(ServerPlayer player) {
		Effects.send(player, "juno_locks_gone", player.position(), null, 0, player);
	}

	/** Her lock and her torpedoes gone (another hero, death), its targets' ticking stopped. */
	static void clear(ServerPlayer player, HeroState s) {
		if (!s.junoLockTicking.isEmpty()) {
			JunoSounds.stopFor(player, "torpedo.locking.loop");
			s.junoLockTicking.clear();
		}
		// a lock cut any way but its fire (death, G, sleep, a stun, a hack, another hero): her clients' lock pose ends with it.
		// Silent, the first person's looping hold outlived the lock: no gun and the pods up, even after a respawn (critique H1)
		if (s.junoLock >= 0) {
			Combat.animate(player, "torpedo_cancel");
			locksGone(player);
		}
		s.junoLock = -1;
		s.junoLockProgress.clear();
		s.junoLocked.clear();
		s.junoFiring.clear();
	}

	public static void clearAll() {
		FLYING.clear();
		HEALS.clear();
	}
}
