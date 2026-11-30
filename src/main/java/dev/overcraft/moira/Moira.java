package dev.overcraft.moira;

import dev.overcraft.Overcraft;
import dev.overcraft.Ow;
import dev.overcraft.entity.BioticOrbEntity;
import dev.overcraft.hero.Allies;
import dev.overcraft.hero.Barriers;
import dev.overcraft.hero.Blow;
import dev.overcraft.hero.Combat;
import dev.overcraft.hero.Effects;
import dev.overcraft.hero.Hero;
import dev.overcraft.hero.HeroKit;
import dev.overcraft.hero.HeroManager;
import dev.overcraft.hero.HeroSounds;
import dev.overcraft.hero.HeroState;
import dev.overcraft.hero.Perk;
import dev.overcraft.hero.Perks;
import dev.overcraft.hero.Sleep;
import dev.overcraft.hero.Voice;
import dev.overcraft.net.HeroInputPayload;
import dev.overcraft.net.HeroSyncPayload;
import net.minecraft.resources.Identifier;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.boss.enderdragon.EnderDragon;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.Iterator;
import java.util.List;
import java.util.Map;
import java.util.UUID;

import static dev.overcraft.moira.MoiraStats.*;

/**
 * Moira's kit (#187; numbers in {@link MoiraStats}, the data map tools/reference/moira-map.md). Her buttons by her data's ids: the left
 * button Biotic Grasp's heal spray (rounds that pass through everyone, healing allies, on her biotic energy), the right its damage beam
 * (a lock on an enemy that drains it to heal her and gives energy back), E Biotic Orb (then the left button for the heal orb, the right
 * for the damage orb; E again cancels, or with Reversal turns the orb back), Shift Fade (invulnerable, unseen, untargetable, fast), Q
 * Coalescence (8 s of a long beam that heals allies and damages enemies through barriers, she moves faster). Medic: her spray heals her
 * 40 % of what it heals. The server owns everything; her client moves her in Fade (OwMovement.speedScale / jumpBonus from her look).
 */
public final class Moira implements HeroKit {
	/** The synced mode's bits (her HUD). */
	public static final int MODE_EMPTIED = 1, MODE_CHOOSING = 2, MODE_ORB_OUT = 4, MODE_FADE = 8, MODE_ULT = 16, MODE_BEAM = 32, MODE_SPRAY = 64;
	/** Her look's bits (HeroManager.MOIRA_LOOK, every client): spray, Coalescence firing, Fade, Phantom Step; the beam's target + 1 from bit 4 up. */
	public static final int LOOK_SPRAY = 1, LOOK_ULT = 2, LOOK_FADE = 4, LOOK_PHANTOM = 8, LOOK_TARGET_SHIFT = 4;

	static final Blow BEAM_BLOW = Blow.weapon("biotic_grasp", false).by(Hero.MOIRA);
	static final Blow ORB_BLOW = Blow.ability("biotic_orb").by(Hero.MOIRA);
	static final Blow ULT_BLOW = Blow.ult("coalescence").by(Hero.MOIRA);
	private static final Identifier ULT_SPEED_ID = Overcraft.id("coalescence_speed");

	@Override
	public void equip(ServerPlayer player, HeroState s) {
		// a fresh kit has no orb out: the last life's goes (the critic: a respawn left it flying, two at once)
		clearWorld(player, s.moira);
		s.moira.clear();
		s.ability1Cooldown = 0;
		s.ability2Cooldown = 0;
	}

	@Override
	public void tick(ServerPlayer player, HeroState s, boolean controls) {
		MoiraState m = s.moira;
		if (m.level != null && m.level != player.level().dimension()) {
			// another world: her orb stays behind and goes (as an Overwatch hero's things go with her)
			clearWorld(player, m);
			if (m.fade >= 0) {
				endFade(player, s, m);
			}
		}
		m.level = player.level().dimension();
		double rate = Combat.cooldownRate(player);
		if (m.fade < 0) {
			// Fade's cooldown from its end (MoiraStats.FADE_COOLDOWN)
			s.ability1Cooldown = Math.max(0, s.ability1Cooldown - rate);
		}
		s.ability2Cooldown = Math.max(0, s.ability2Cooldown - rate);
		if (orb(player, m) == null && m.orb != null) {
			m.orb = null;
		}
		boolean able = controls && player.isAlive() && !Sleep.asleep(player);
		boolean leftPress = s.primaryHeld && !m.leftWas, rightPress = s.secondaryHeld && !m.rightWas;
		m.leftWas = s.primaryHeld;
		m.rightWas = s.secondaryHeld;
		fade(player, s, m, able);
		ult(player, s, m, able);
		orbCast(player, s, m, able, leftPress, rightPress);
		grasp(player, s, m, able);
		energy(player, s, m);
		rounds(player, m);
		look(player, s, m);
		HeroManager.softLanding(player, s, m.fade >= 0, false);
	}

	// ---- Biotic Grasp (0F76) ----

	private static boolean busy(MoiraState m) {
		return m.fade >= 0 || m.choosing >= 0 || m.throwing >= 0 || m.cancelling >= 0 || m.ult >= 0;
	}

	private static void grasp(ServerPlayer player, HeroState s, MoiraState m, boolean able) {
		boolean free = able && !busy(m);
		// one at a time: the one held first goes on; both pressed together, the spray (ours)
		boolean spray = free && s.primaryHeld && !m.beaming && !m.emptied && m.energy > 0;
		boolean beam = free && s.secondaryHeld && !spray;
		if (spray) {
			if (!m.spraying) {
				m.spraying = true;
				m.sprayHeld = 0;
				m.sprayOwed = 0;
				Combat.animate(player, "spray");
				MoiraSounds.split(player, "grasp.spray_start", player.getEyePosition(), 30);
				MoiraSounds.split(player, "grasp.spray_loop", player.getEyePosition(), 30);
			}
			m.sprayHeld++;
			m.energy = Math.max(0, m.energy - SPRAY_DRAIN / 20.0);
			m.energyWait = Ow.ticks(ENERGY_REGEN_DELAY);
			if (m.sprayHeld > Ow.ticks(SPRAY_STARTUP)) {
				m.sprayOwed += SPRAY_RATE / 20.0;
				while (m.sprayOwed >= 1) {
					m.sprayOwed--;
					fireRound(player, m);
				}
			}
			if (m.energy <= 0) {
				m.emptied = true;
				MoiraSounds.split(player, "energy.empty", player.getEyePosition(), 20);
				Voice.say(player, "energy_empty", 1);
				endSpray(player, m);
			}
		} else if (m.spraying) {
			endSpray(player, m);
		}
		if (beam) {
			beamTick(player, s, m);
		} else if (m.beaming) {
			endBeam(player, m);
		}
	}

	private static void endSpray(ServerPlayer player, MoiraState m) {
		m.spraying = false;
		MoiraSounds.stop(player, "grasp.spray_loop");
		Combat.animate(player, "spray_end");
	}

	/** One round from her left hand toward what she aims at within 15 m. */
	private static void fireRound(ServerPlayer player, MoiraState m) {
		Vec3 from = hand(player, false);
		Vec3 aim = aimPoint(player, SPRAY_RANGE);
		Vec3 dir = aim.subtract(from);
		if (dir.lengthSqr() < 1.0E-6) {
			dir = player.getViewVector(1.0f);
		}
		m.rounds.add(new MoiraState.Round(from, dir.normalize()));
	}

	/** Her rounds fly on: 2 m a tick, healing each ally they pass through once (D pierce 99), stopped by blocks and enemy barriers. */
	private static void rounds(ServerPlayer player, MoiraState m) {
		if (m.rounds.isEmpty()) {
			return;
		}
		ServerLevel level = player.level();
		for (Iterator<MoiraState.Round> it = m.rounds.iterator(); it.hasNext(); ) {
			MoiraState.Round r = it.next();
			double step = Math.min(SPRAY_SPEED / 20.0, SPRAY_RANGE - r.travelled);
			Vec3 to = r.at.add(r.dir.scale(step));
			HitResult block = dev.overcraft.hero.Rays.clip(level, new ClipContext(r.at, to, ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, player));
			boolean stopped = block.getType() != HitResult.Type.MISS;
			if (stopped) {
				to = block.getLocation();
			}
			Barriers.Shape barrier = Barriers.between(level, r.at, to, player);
			if (barrier != null) {
				Vec3 at = Barriers.crossing(barrier, r.at, to);
				if (at != null) {
					to = at;
				}
				stopped = true;
			}
			for (LivingEntity e : level.getEntitiesOfClass(LivingEntity.class, new AABB(r.at, to).inflate(SPRAY_RADIUS + 0.5))) {
				if (!Allies.isAlly(player, e) || !e.isAlive() || r.hit.contains(e.getId())) {
					continue;
				}
				// in the round's sight: its 0.75 m reached past a corner to an ally behind a block (the critic; W: terrain blocks it)
				if (Combat.clipEntity(e, SPRAY_RADIUS, r.at, to).isPresent() && Combat.inSight(level, r.at, e, player)) {
					r.hit.add(e.getId());
					sprayHit(player, e);
				}
			}
			r.at = to;
			r.travelled += step;
			if (stopped || r.travelled >= SPRAY_RANGE - 1.0E-6) {
				it.remove();
			}
		}
	}

	/** A round reaches an ally: 4 now, the 17-a-second heal over time started again from here, Medic's 40 % back to her. */
	private static void sprayHit(ServerPlayer player, LivingEntity ally) {
		float healed = Combat.heal(ally, SPRAY_HEAL);
		healedBySpray(player, healed);
		long now = player.level().getGameTime();
		HOTS.put(hotKey(player.getUUID(), ally.getUUID()), new Hot(player.getUUID(), ally, now + Ow.ticks(SPRAY_HOT_DELAY), now + Ow.ticks(SPRAY_HOT_DELAY + SPRAY_HOT_TIME)));
		Effects.play(player.level(), "moira_spray_hit", ally.getBoundingBox().getCenter(), Vec3.ZERO, ally, 0, player);
	}

	private static void healedBySpray(ServerPlayer player, float healed) {
		if (healed <= 0) {
			return;
		}
		Combat.credit(player, healed);
		Combat.addFireForHealing(player, healed);
		// Medic (01C7 #2566: the spray's tag 11AE3, the hit and the heal over time)
		Combat.heal(player, healed * MEDIC_SELF_HEAL);
	}

	/** The spray's heal over time on one ally: hers, from when to when (game ticks). */
	private record Hot(UUID owner, LivingEntity target, long from, long until) {
	}

	/** Each Moira's on each ally: one key per pair, so two Moiras' heals over time run side by side (the critic: they overwrote). */
	private static final Map<String, Hot> HOTS = new HashMap<>();

	private static String hotKey(UUID owner, UUID target) {
		return owner + "/" + target;
	}

	/** Every server tick: her spray's heals over time (51 over 3 s, a twentieth a tick). */
	public static void tickAll(MinecraftServer server) {
		for (Iterator<Map.Entry<String, Hot>> it = HOTS.entrySet().iterator(); it.hasNext(); ) {
			Hot h = it.next().getValue();
			ServerPlayer owner = server.getPlayerList().getPlayer(h.owner());
			LivingEntity e = h.target();
			long now = e.level().getGameTime();
			if (owner == null || !e.isAlive() || e.isRemoved() || now >= h.until()) {
				it.remove();
				continue;
			}
			if (now >= h.from()) {
				healedBySpray(owner, Combat.heal(e, SPRAY_HOT / (SPRAY_HOT_TIME * 20)));
			}
		}
	}

	private static void beamTick(ServerPlayer player, HeroState s, MoiraState m) {
		if (!m.beaming) {
			m.beaming = true;
			Combat.animate(player, "beam");
			MoiraSounds.split(player, "beam.start", player.getEyePosition(), 30);
			MoiraSounds.split(player, "beam.loop", player.getEyePosition(), 30);
		}
		LivingEntity target = beamTarget(player, m);
		int id = target == null ? -1 : target.getId();
		if (id != m.beamTarget && target != null) {
			MoiraSounds.own(player, "beam.lock");
			if (player.tickCount % 3 == 0) {
				Voice.say(player, "grasp_damage", 1);
			}
		}
		m.beamTarget = id;
		if (target == null) {
			return;
		}
		ServerLevel level = player.level();
		// the dragon takes it at its head (its own box is 16 m wide: Illari's shot's rule)
		float dealt = target instanceof EnderDragon dragon ? Combat.damagePart(level, dragon.head, Combat.hitscan(player), BEAM_DAMAGE / 20.0, BEAM_BLOW)
			: Combat.damage(target, Combat.hitscan(player), BEAM_DAMAGE / 20.0, BEAM_BLOW);
		if (dealt > 0) {
			Combat.credit(player, dealt, target);
			Combat.addFireForDamage(player, dealt, target);
			if (player.tickCount % 5 == 0) {
				Effects.hitMarker(player, target, false);
			}
			// her drain: 30 a second to her while it's on an enemy (#587), and energy back at a flat 21.875 a second while it damages
			// one (W; it scaled with the damage dealt, so armor cut it: the critic)
			if (!Allies.isBystander(player, target)) {
				Combat.heal(player, BEAM_SELF_HEAL / 20.0);
				m.energy = Math.min(ENERGY, m.energy + BEAM_ENERGY / 20.0);
				if (m.energy >= ENERGY_RESTART) {
					m.emptied = false;
				}
			}
		}
	}

	private static void endBeam(ServerPlayer player, MoiraState m) {
		m.beaming = false;
		m.beamTarget = -1;
		MoiraSounds.stop(player, "beam.loop");
		MoiraSounds.split(player, "beam.stop", player.getEyePosition(), 30);
		Combat.animate(player, "beam_end");
	}

	/**
	 * The beam's enemy: the one it holds while it stays alive, in 19.3 m, in her sight and within 1.4 m of her aim; else the nearest whose
	 * box her aim passes within 0.7 m of, before a block (D StateTrackTargets #618: enemies, prefers near). A lock picks enemies only
	 * (Allies.lockOnAimed: a cow beside the fight isn't taken).
	 */
	static @Nullable LivingEntity beamTarget(ServerPlayer player, MoiraState m) {
		ServerLevel level = player.level();
		Vec3 eye = player.getEyePosition();
		Vec3 look = player.getViewVector(1.0f);
		Vec3 far = eye.add(look.scale(BEAM_RANGE));
		Vec3 block = dev.overcraft.hero.Rays.clip(level, new ClipContext(eye, far, ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, player)).getLocation();
		if (m.beamTarget >= 0 && level.getEntity(m.beamTarget) instanceof LivingEntity held && held.isAlive()
			&& Allies.lockOnAimed(player, held) && held.getBoundingBox().getCenter().distanceTo(eye) <= BEAM_RANGE
			&& Combat.inSight(level, eye, held, player)) {
			Vec3 c = held.getBoundingBox().getCenter();
			Vec3 to = c.subtract(eye);
			double along = Math.max(0, to.dot(look));
			double off = Math.sqrt(Math.max(0, held.getBoundingBox().distanceToSqr(eye.add(look.scale(along)))));
			if (along > 0 && off <= BEAM_KEEP) {
				return held;
			}
		}
		LivingEntity best = null;
		double bestD = Double.MAX_VALUE;
		for (LivingEntity e : level.getEntitiesOfClass(LivingEntity.class, new AABB(eye, block).inflate(BEAM_LOCK + 1))) {
			if (e instanceof dev.overcraft.entity.TurretEntity t && !Allies.lockOnAimed(player, t) || !Allies.lockOnAimed(player, e)) {
				continue;
			}
			var hit = Combat.clipEntity(e, BEAM_LOCK, eye, block);
			if (hit.isPresent() && hit.get().distanceTo(eye) < bestD) {
				best = e;
				bestD = hit.get().distanceTo(eye);
			}
		}
		return best;
	}

	private static void energy(ServerPlayer player, HeroState s, MoiraState m) {
		if (m.spraying) {
			return;
		}
		if (m.energyWait > 0) {
			m.energyWait--;
			return;
		}
		if (m.energy < ENERGY) {
			m.energy = Math.min(ENERGY, m.energy + ENERGY_REGEN * (m.ult >= 0 ? ULT_ENERGY_REGEN : 1) / 20.0);
		}
		if (m.emptied && m.energy >= ENERGY_RESTART) {
			m.emptied = false;
		}
	}

	// ---- Biotic Orb (10E4) ----

	private static void orbCast(ServerPlayer player, HeroState s, MoiraState m, boolean able, boolean leftPress, boolean rightPress) {
		if (!able) {
			if (m.choosing >= 0) {
				m.choosing = -1;
				MoiraSounds.stop(player, "orb.choose_loop");
				Combat.animate(player, "orb_cancel");
			}
			m.throwing = -1;
			m.cancelling = -1;
			return;
		}
		if (m.cancelling >= 0 && ++m.cancelling >= Ow.ticks(ORB_CANCEL)) {
			m.cancelling = -1;
		}
		if (m.choosing >= 0) {
			m.choosing++;
			if (m.choosing > Ow.ticks(ORB_CHOOSE) && (leftPress || rightPress)) {
				// the left button heals, the right damages (hero option v50462 swaps them: off)
				m.choosing = -1;
				m.throwing = 0;
				m.throwHeal = leftPress;
				MoiraSounds.stop(player, "orb.choose_loop");
				throwOrb(player, s, m, m.throwHeal);
			}
			return;
		}
		if (m.throwing >= 0 && ++m.throwing >= Ow.ticks(ORB_THROW)) {
			m.throwing = -1;
		}
	}

	private static void throwOrb(ServerPlayer player, HeroState s, MoiraState m, boolean heal) {
		// one orb at a time: every one of hers still out goes
		clearWorld(player, m);
		Vec3 from = hand(player, false);
		BioticOrbEntity orb = new BioticOrbEntity(player, player.level(), heal);
		orb.launch(from, aimPoint(player, 60).subtract(from), Ow.speed(ORB_SPEED));
		player.level().addFreshEntity(orb);
		m.orb = orb.getUUID();
		m.reversed = false;
		s.ability2Cooldown = Ow.ticks(ORB_COOLDOWN);
		Combat.animate(player, heal ? "orb_throw_heal" : "orb_throw_damage");
		MoiraSounds.split(player, heal ? "orb.throw_heal" : "orb.throw_damage", from, 40);
		String loop = heal ? "orb.loop_heal" : "orb.loop_damage";
		if (MoiraSounds.of(loop) != null) {
			player.level().playSound(null, orb, net.minecraft.core.registries.BuiltInRegistries.SOUND_EVENT.wrapAsHolder(MoiraSounds.of(loop)),
				net.minecraft.sounds.SoundSource.PLAYERS, 1, 1);
		}
		Voice.say(player, heal ? "orb_heal" : "orb_damage", 1);
	}

	/** Every tick of her orb (server): who's in its reach, healed or damaged from its pool, its speed by whether anyone is. */
	public static void orbTick(ServerPlayer owner, BioticOrbEntity orb) {
		ServerLevel level = (ServerLevel) orb.level();
		boolean heal = orb.heal();
		double radius = heal ? ORB_HEAL_RADIUS : ORB_DAMAGE_RADIUS;
		Vec3 at = orb.getBoundingBox().getCenter();
		HeroState s = HeroManager.state(owner);
		boolean any = false;
		for (LivingEntity e : level.getEntitiesOfClass(LivingEntity.class, new AABB(at, at).inflate(radius + 1))) {
			if (!e.isAlive() || Math.sqrt(e.getBoundingBox().distanceToSqr(at)) > radius || !Combat.inSight(level, at, e, orb)
				// it passes barriers, but doesn't reach anyone through an enemy one (W Moira: "it does not target enemies or allies through them")
				|| Barriers.between(level, at, e.getBoundingBox().getCenter(), owner) != null) {
				continue;
			}
			if (heal) {
				if (!Allies.isSelfOrAlly(owner, e) || e.getHealth() >= e.getMaxHealth()) {
					continue;
				}
				any = true;
				double give = Math.min(orb.pool, ORB_HEAL / 20.0);
				if (s != null && s.has(Perk.MOIRA_ETHICAL_NOURISHMENT) && orb.nourished.add(e.getId())) {
					// its first 30 on each ally at once (D 1102 #187)
					give = Math.min(orb.pool, NOURISH);
					MoiraSounds.at(level, "orb.nourish", e.getBoundingBox().getCenter(), 20);
				}
				float healed = Combat.heal(e, give);
				orb.pool -= healed;
				if (healed > 0) {
					Combat.credit(owner, healed);
					Combat.addFireForHealing(owner, healed);
				}
			} else {
				if (!Allies.areaHits(owner, e) || e instanceof EnderDragon) {
					continue;
				}
				any = true;
				float dealt = Combat.damage(e, Combat.hitscan(owner), Math.min(orb.pool, ORB_DAMAGE / 20.0), ORB_BLOW);
				orb.pool -= dealt;
				if (dealt > 0) {
					Combat.credit(owner, dealt, e);
					Combat.addFireForDamage(owner, dealt, e);
					if (orb.tickCount % 5 == 0) {
						Effects.hitMarker(owner, e, false);
					}
					if (s != null && s.hero == Hero.MOIRA && !Allies.isBystander(owner, e)) {
						// energy back for its damage too (#1123: a third of the beam's)
						s.moira.energy = Math.min(ENERGY, s.moira.energy + ORB_ENERGY / 20.0 * dealt / (ORB_DAMAGE / 20.0));
					}
				}
			}
			if (orb.pool <= 1.0E-6) {
				break;
			}
		}
		if (!heal && orb.pool > 1.0E-6) {
			// the Ender Dragon by its parts in reach (its own box is 16 m wide; it was skipped: the critic)
			float dealt = hitDragons(level, owner, new AABB(at, at).inflate(radius + 1),
				part -> Math.sqrt(part.getBoundingBox().distanceToSqr(at)) <= radius, Math.min(orb.pool, ORB_DAMAGE / 20.0), ORB_BLOW, orb.tickCount);
			orb.pool -= dealt;
			any |= dealt > 0;
		}
		orb.slowed = any;
		if (orb.pool <= 1.0E-6) {
			orb.discard();
		}
	}

	/**
	 * An area of hers on the Ender Dragon: once per dragon per tick, through the first of its parts that {@code touches} says is in it
	 * (Combat.damagePart: Minecraft's rule, the head whole, the rest a quarter). Returns what it dealt (Overwatch points).
	 */
	private static float hitDragons(ServerLevel level, ServerPlayer owner, AABB box, java.util.function.Predicate<net.minecraft.world.entity.boss.enderdragon.EnderDragonPart> touches,
		double ow, Blow blow, int tick) {
		float total = 0;
		java.util.Set<EnderDragon> done = new java.util.HashSet<>();
		for (Entity e : level.getEntities((Entity) null, box, e -> e instanceof net.minecraft.world.entity.boss.enderdragon.EnderDragonPart)) {
			var part = (net.minecraft.world.entity.boss.enderdragon.EnderDragonPart) e;
			if (!part.parentMob.isAlive() || done.contains(part.parentMob) || !touches.test(part)) {
				continue;
			}
			done.add(part.parentMob);
			float dealt = Barriers.pierce(() -> Combat.damagePart(level, part, Combat.hitscan(owner), ow, blow));
			if (dealt > 0) {
				Combat.credit(owner, dealt, part.parentMob);
				Combat.addFireForDamage(owner, dealt, part.parentMob);
				if (tick % 5 == 0) {
					Effects.hitMarker(owner, part.parentMob, false);
				}
			}
			total += dealt;
		}
		return total;
	}

	public static void orbBounced(ServerPlayer owner, BioticOrbEntity orb) {
		MoiraSounds.at((ServerLevel) orb.level(), orb.heal() ? "orb.bounce_heal" : "orb.bounce_damage", orb.position(), 30);
	}

	/** It's gone (its time, its pool, a new one, her leaving): its end heard. */
	public static void orbGone(ServerPlayer owner, BioticOrbEntity orb) {
		MoiraSounds.at((ServerLevel) orb.level(), orb.heal() ? "orb.end_heal" : "orb.end_damage", orb.position(), 30);
	}

	static @Nullable BioticOrbEntity orb(ServerPlayer player, MoiraState m) {
		return m.orb != null && player.level().getEntity(m.orb) instanceof BioticOrbEntity o && o.isAlive() ? o : null;
	}

	private static void clearWorld(ServerPlayer player, MoiraState m) {
		UUID me = player.getUUID();
		for (ServerLevel level : player.level().getServer().getAllLevels()) {
			for (Entity e : level.getAllEntities()) {
				if (e instanceof BioticOrbEntity o && o.getOwner() != null && me.equals(o.getOwner().getUUID())) {
					e.discard();
				}
			}
		}
		m.orb = null;
	}

	// ---- Fade (0F7C) ----

	/** Whether {@code entity} is a Moira in Fade (unseen and untargetable: Stealth.hiddenFrom, every mob's targeting). */
	public static boolean faded(LivingEntity entity) {
		if (!(entity instanceof ServerPlayer player)) {
			return false;
		}
		HeroState s = HeroManager.state(player);
		return s != null && s.hero == Hero.MOIRA && s.moira.fade >= 0;
	}

	private static void startFade(ServerPlayer player, HeroState s, MoiraState m) {
		boolean phantom = s.has(Perk.MOIRA_PHANTOM_STEP);
		m.fadeTicks = Ow.ticks(FADE_TIME + (phantom ? PHANTOM_TIME : 0));
		m.fade = 0;
		if (m.spraying) {
			endSpray(player, m);
		}
		if (m.beaming) {
			endBeam(player, m);
		}
		if (m.choosing >= 0) {
			m.choosing = -1;
			MoiraSounds.stop(player, "orb.choose_loop");
		}
		m.throwing = -1;
		// invulnerable (the phase: no hit, no knockback) and cleansed (D 0F7C phase state #3 / #114, M the cleanse)
		Combat.phase(player, m.fadeTicks / 20.0);
		Combat.cleanse(player);
		player.setInvisible(true);
		for (Mob mob : player.level().getEntitiesOfClass(Mob.class, player.getBoundingBox().inflate(48))) {
			if (mob.getTarget() == player) {
				mob.setTarget(null);
			}
		}
		s.softLanding = true;
		Combat.animate(player, "fade");
		MoiraSounds.split(player, "fade.in", player.position(), 40);
		MoiraSounds.own(player, "fade.loop");
		Effects.play(player.level(), "moira_fade_start", player.position(), Vec3.ZERO, player, 0, player);
		Voice.say(player, "fade", 1);
	}

	private static void fade(ServerPlayer player, HeroState s, MoiraState m, boolean able) {
		if (m.fade < 0) {
			return;
		}
		m.fade++;
		if (m.fade % 10 == 0) {
			for (Mob mob : player.level().getEntitiesOfClass(Mob.class, player.getBoundingBox().inflate(48))) {
				if (mob.getTarget() == player) {
					mob.setTarget(null);
				}
			}
		}
		if (m.fade >= m.fadeTicks || !player.isAlive()) {
			endFade(player, s, m);
		}
	}

	private static void endFade(ServerPlayer player, HeroState s, MoiraState m) {
		m.fade = -1;
		Combat.unphase(player);
		player.setInvisible(player.hasEffect(net.minecraft.world.effect.MobEffects.INVISIBILITY));
		s.ability1Cooldown = Ow.ticks(FADE_COOLDOWN);
		MoiraSounds.stop(player, "fade.loop");
		if (player.isAlive()) {
			MoiraSounds.split(player, "fade.out", player.position(), 40);
			Effects.play(player.level(), "moira_fade_end", player.position(), Vec3.ZERO, player, 0, player);
			Combat.animate(player, "fade_end");
		}
	}

	/** Her client's move in Fade: x3.5 her run (D 1BB5 +250 %), else 1. */
	public static double fadeSpeedScale(int look) {
		return (look & LOOK_FADE) != 0 ? 1 + FADE_SPEED : 1;
	}

	/** Her client's jump in Fade: 6 m/s more, 9 with Phantom Step (D 0DC6; 5164 #374), else 0. */
	public static double fadeJump(int look) {
		return (look & LOOK_FADE) == 0 ? 0 : FADE_JUMP * ((look & LOOK_PHANTOM) != 0 ? PHANTOM_JUMP : 1);
	}

	// ---- Coalescence (1007) ----

	private static boolean ultFiring(MoiraState m) {
		return m.ult >= Ow.ticks(ULT_CAST) && m.ult < Ow.ticks(ULT_CAST + ULT_TIME);
	}

	private static void castUlt(ServerPlayer player, HeroState s, MoiraState m) {
		s.ultCharge = Combat.afterUlt(Hero.MOIRA, s.ultCharge);
		m.ult = 0;
		s.ultActive = Ow.ticks(ULT_CAST + ULT_TIME);
		if (m.spraying) {
			endSpray(player, m);
		}
		if (m.beaming) {
			endBeam(player, m);
		}
		if (m.choosing >= 0) {
			m.choosing = -1;
			MoiraSounds.stop(player, "orb.choose_loop");
		}
		Combat.animate(player, "ult");
		MoiraSounds.split(player, "ult.cast", player.getEyePosition(), 60);
		ultLine(player);
	}

	private static void ult(ServerPlayer player, HeroState s, MoiraState m, boolean able) {
		if (m.ult < 0) {
			return;
		}
		if (Sleep.asleep(player) || dev.overcraft.sombra.Hack.silenced(player)) {
			// a sleep, a stun or a hack ends it, its charge spent (W Moira: "Stuns and hacks end the ability"; it ran on: the critic)
			endUlt(player, s, m);
			return;
		}
		int t = ++m.ult;
		s.ultActive = Math.max(1, Ow.ticks(ULT_CAST + ULT_TIME) - t);
		// +40 % while it lasts (D 1BCB #182), renewed each tick
		Combat.buff(player, Attributes.MOVEMENT_SPEED, ULT_SPEED_ID, ULT_SPEED, 0.15);
		if (t == Ow.ticks(ULT_CAST)) {
			MoiraSounds.split(player, "ult.start", player.getEyePosition(), 60);
			MoiraSounds.split(player, "ult.loop", player.getEyePosition(), 60);
		}
		if (ultFiring(m) && m.fade < 0 && player.isAlive()) {
			beamUlt(player, s);
		}
		if (t >= Ow.ticks(ULT_CAST + ULT_TIME)) {
			endUlt(player, s, m);
		}
	}

	/**
	 * One tick of its beam from her left hand along her aim, 30 m to the first block: everyone whose box comes within 1.375 m of it,
	 * through barriers and each other (D: every target in it; W): allies 140 a second, enemies and bystanders 85 (an area's hit:
	 * Allies.areaHits), her own 55. Destruction's Divide: the left button held heals only, the right damages only, each x1.3.
	 */
	private static void beamUlt(ServerPlayer player, HeroState s) {
		ServerLevel level = player.level();
		boolean divide = s.has(Perk.MOIRA_DESTRUCTIONS_DIVIDE);
		boolean healOnly = divide && s.primaryHeld && !s.secondaryHeld, damageOnly = divide && s.secondaryHeld && !s.primaryHeld;
		double scale = healOnly || damageOnly ? 1 + DIVIDE : 1;
		Vec3 eye = player.getEyePosition();
		Vec3 from = hand(player, false);
		Vec3 end = dev.overcraft.hero.Rays.clip(level, new ClipContext(eye, eye.add(player.getViewVector(1.0f).scale(ULT_RANGE)),
			ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, player)).getLocation();
		if (!damageOnly) {
			float self = Combat.heal(player, ULT_SELF_HEAL * scale / 20.0);
			if (self > 0) {
				Combat.addFireForHealing(player, self);
			}
		}
		for (LivingEntity e : level.getEntitiesOfClass(LivingEntity.class, new AABB(from, end).inflate(ULT_RADIUS + 1))) {
			// in its sight too: its 1.375 m reached round a wall's edge (the critic; W: terrain blocks it)
			if (e == player || !e.isAlive() || e instanceof EnderDragon || Combat.clipEntity(e, ULT_RADIUS, from, end).isEmpty()
				|| !Combat.inSight(level, from, e, player)) {
				continue;
			}
			if (Allies.isAlly(player, e)) {
				if (damageOnly) {
					continue;
				}
				float healed = Combat.heal(e, ULT_HEAL * scale / 20.0);
				if (healed > 0) {
					// its healing builds no ult charge (Combat.addUltCharge: none while an ult is active)
					Combat.credit(player, healed);
					Combat.addFireForHealing(player, healed);
				}
			} else if (Allies.areaHits(player, e)) {
				if (healOnly) {
					continue;
				}
				float dealt = Barriers.pierce(() -> Combat.damage(e, Combat.hitscan(player), ULT_DAMAGE * scale / 20.0, ULT_BLOW));
				if (dealt > 0) {
					Combat.credit(player, dealt, e);
					Combat.addFireForDamage(player, dealt, e);
					if (player.tickCount % 5 == 0) {
						Effects.hitMarker(player, e, false);
					}
				}
			}
		}
		if (!healOnly) {
			// the Ender Dragon by the first of its parts in the beam, once a tick (it was skipped: the critic)
			hitDragons(level, player, new AABB(from, end).inflate(ULT_RADIUS + 1), part -> Combat.clipEntity(part, ULT_RADIUS, from, end).isPresent(),
				ULT_DAMAGE * scale / 20.0, ULT_BLOW, player.tickCount);
		}
	}

	private static void endUlt(ServerPlayer player, HeroState s, MoiraState m) {
		boolean fired = m.ult >= Ow.ticks(ULT_CAST);
		m.ult = -1;
		s.ultActive = 0;
		Combat.buff(player, Attributes.MOVEMENT_SPEED, ULT_SPEED_ID, 0, 0);
		MoiraSounds.stop(player, "ult.loop");
		if (fired) {
			MoiraSounds.split(player, "ult.end", player.getEyePosition(), 60);
		}
		Combat.animate(player, "ult_end");
	}

	/** Coalescence's line: her own copy in her head, the allies' and the enemies' from her (Illari's way). */
	private static void ultLine(ServerPlayer hero) {
		net.minecraft.sounds.SoundEvent own = net.minecraft.core.registries.BuiltInRegistries.SOUND_EVENT.getValue(Overcraft.id("moira.voice.ultimate"));
		net.minecraft.sounds.SoundEvent friendly = MoiraSounds.of("ult.friendly"), enemy = MoiraSounds.of("ult.enemy");
		if (own != null) {
			HeroSounds.toOwner(hero, own);
		}
		for (ServerPlayer listener : hero.level().players()) {
			net.minecraft.sounds.SoundEvent line = Allies.isSelfOrAlly(hero, listener) ? friendly : enemy;
			if (listener != hero && line != null) {
				listener.connection.send(new net.minecraft.network.protocol.game.ClientboundSoundPacket(
					net.minecraft.core.registries.BuiltInRegistries.SOUND_EVENT.wrapAsHolder(line), net.minecraft.sounds.SoundSource.PLAYERS,
					hero.getX(), hero.getEyeY(), hero.getZ(), 5, 1.0f, hero.getRandom().nextLong()));
			}
		}
	}

	// ---- presses ----

	@Override
	public void press(ServerPlayer player, HeroState s, int pressed) {
		MoiraState m = s.moira;
		if (Sleep.asleep(player) || !player.isAlive()) {
			return;
		}
		boolean silenced = dev.overcraft.sombra.Hack.silenced(player);
		if ((pressed & HeroInputPayload.PRESS_ABILITY_1) != 0 && !silenced) {
			// not while riding (Ashe's and Widowmaker's rule: in a boat it faded her through it)
			if (m.fade < 0 && s.ability1Cooldown <= 0 && m.throwing < 0 && !player.isPassenger()) {
				startFade(player, s, m);
			} else if (m.fade >= Ow.ticks(PHANTOM_CANCEL_AFTER) && s.has(Perk.MOIRA_PHANTOM_STEP)) {
				// Phantom Step: Shift ends it from 0.3 s in (0F7C #478 / #488)
				endFade(player, s, m);
			}
		}
		if ((pressed & HeroInputPayload.PRESS_ABILITY_2) != 0 && !silenced) {
			BioticOrbEntity out = orb(player, m);
			if (m.choosing >= 0) {
				// E again: no orb (10E4 #225)
				m.choosing = -1;
				m.cancelling = 0;
				MoiraSounds.stop(player, "orb.choose_loop");
				MoiraSounds.split(player, "orb.cancel", player.getEyePosition(), 20);
				Combat.animate(player, "orb_cancel");
			} else if (out != null && s.has(Perk.MOIRA_REVERSAL) && !m.reversed) {
				// Reversal: it turns back (10E4 #761), once an orb (ours)
				out.reverse();
				m.reversed = true;
			} else if (s.ability2Cooldown <= 0 && m.fade < 0 && m.ult < 0 && m.throwing < 0 && m.cancelling < 0) {
				m.choosing = 0;
				if (m.spraying) {
					endSpray(player, m);
				}
				if (m.beaming) {
					endBeam(player, m);
				}
				Combat.animate(player, "orb_choose");
				MoiraSounds.split(player, "orb.choose", player.getEyePosition(), 20);
				MoiraSounds.own(player, "orb.choose_loop");
			}
		}
		if ((pressed & HeroInputPayload.PRESS_ULTIMATE) != 0 && !silenced && m.ult < 0 && m.fade < 0 && s.ultCharge >= ULT_COST) {
			castUlt(player, s, m);
		}
	}

	// ---- aim and looks ----

	/** Her hand (left: the spray, the orb, Coalescence, hp 000B; right: the beam, hp 000A), or her eyes when a block is in the way. */
	static Vec3 hand(ServerPlayer player, boolean right) {
		Vec3 eye = player.getEyePosition();
		Vec3 look = player.getViewVector(1.0f);
		Vec3 side = look.cross(new Vec3(0, 1, 0));
		side = side.lengthSqr() < 1.0E-6 ? new Vec3(1, 0, 0) : side.normalize();
		Vec3 top = side.cross(look).normalize();
		Vec3 from = eye.add(side.scale(right ? HAND_RIGHT : -HAND_RIGHT)).add(top.scale(HAND_UP)).add(look.scale(HAND_AHEAD));
		if (dev.overcraft.hero.Rays.clip(player.level(), new ClipContext(eye, from, ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, player)).getType() != HitResult.Type.MISS) {
			return eye;
		}
		return from;
	}

	/** What her crosshair is on (a creature first, then a block), else {@code range} m out (Illari's). */
	private static Vec3 aimPoint(ServerPlayer player, double range) {
		ServerLevel level = player.level();
		Vec3 eye = player.getEyePosition();
		Vec3 far = eye.add(player.getViewVector(1.0f).scale(range));
		Vec3 target = dev.overcraft.hero.Rays.clip(level, new ClipContext(eye, far, ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, player)).getLocation();
		net.minecraft.world.phys.EntityHitResult onIt = net.minecraft.world.entity.projectile.ProjectileUtil.getEntityHitResult(level,
			player, eye, target, new AABB(eye, target).inflate(1.0), e -> e != player && e.isPickable() && !e.isSpectator()
				&& !(e instanceof dev.overcraft.entity.OwProjectile), 0.0f);
		if (onIt != null) {
			target = onIt.getLocation();
		}
		return target.distanceTo(eye) < 1.5 ? far : target;
	}

	/** Every client's look of her: the spray, Coalescence firing, Fade (and Phantom Step), the beam's target. */
	private static void look(ServerPlayer player, HeroState s, MoiraState m) {
		int look = (m.spraying ? LOOK_SPRAY : 0) | (ultFiring(m) && m.fade < 0 ? LOOK_ULT : 0) | (m.fade >= 0 ? LOOK_FADE : 0)
			| (s.has(Perk.MOIRA_PHANTOM_STEP) ? LOOK_PHANTOM : 0) | (m.beaming ? (m.beamTarget + 1) << LOOK_TARGET_SHIFT : 0);
		if (!java.util.Objects.equals(player.getAttached(HeroManager.MOIRA_LOOK), look)) {
			player.setAttached(HeroManager.MOIRA_LOOK, look);
		}
	}

	// ---- sync and leaving play ----

	@Override
	public HeroSyncPayload sync(HeroState s) {
		MoiraState m = s.moira;
		int mode = (m.emptied ? MODE_EMPTIED : 0) | (m.choosing >= 0 ? MODE_CHOOSING : 0) | (m.orb != null ? MODE_ORB_OUT : 0)
			| (m.fade >= 0 ? MODE_FADE : 0) | (m.ult >= 0 ? MODE_ULT : 0) | (m.beaming ? MODE_BEAM : 0) | (m.spraying ? MODE_SPRAY : 0);
		float ultLeft = m.ult >= 0 ? (float) Math.max(0, (Ow.ticks(ULT_CAST + ULT_TIME) - m.ult) / 20.0) : 0;
		return new HeroSyncPayload(s.hero == null ? "" : s.hero.id, (float) s.ultCharge, (int) ULT_COST, m.ult >= 0,
			0, -1, 0, -1, (float) (s.ability1Cooldown / 20.0), (float) (s.ability2Cooldown / 20.0), s.rushed, s.canChangeHero, s.onFire,
			Perks.level(s), Perks.progress(s), Perks.ready(s), Perk.index(s.minorPerk), Perk.index(s.majorPerk), 0,
			mode, ultLeft, (float) (m.energy / ENERGY));
	}

	/** Out of play (#100): the spray, the beam, the choice, Fade and Coalescence all end (its charge spent); her orb goes for good. */
	@Override
	public void leavePlay(ServerPlayer player, HeroState s, HeroKit.OutOfPlay why) {
		MoiraState m = s.moira;
		if (m.spraying) {
			endSpray(player, m);
		}
		if (m.beaming) {
			endBeam(player, m);
		}
		if (m.choosing >= 0) {
			MoiraSounds.stop(player, "orb.choose_loop");
		}
		m.choosing = -1;
		m.throwing = -1;
		m.cancelling = -1;
		m.rounds.clear();
		if (m.fade >= 0) {
			endFade(player, s, m);
		}
		if (m.ult >= 0) {
			endUlt(player, s, m);
		}
		if (why.forGood()) {
			// what she put in the world goes with her; through G and death the heals over time run their course (HeroKit.leavePlay)
			HOTS.values().removeIf(h -> h.owner().equals(player.getUUID()));
		}
		if (why.forGood() || why == HeroKit.OutOfPlay.DEATH) {
			// her orb dies with her (the critic: a respawn's new orb flew beside the last life's)
			clearWorld(player, m);
		}
		player.removeAttached(HeroManager.MOIRA_LOOK);
	}
}
