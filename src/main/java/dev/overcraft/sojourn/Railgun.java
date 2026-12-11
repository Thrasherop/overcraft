package dev.overcraft.sojourn;

import dev.overcraft.Ow;
import dev.overcraft.entity.RailgunShotEntity;
import dev.overcraft.hero.Allies;
import dev.overcraft.hero.Blow;
import dev.overcraft.hero.Combat;
import dev.overcraft.hero.Effects;
import dev.overcraft.hero.HeroManager;
import dev.overcraft.hero.HeroState;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.boss.enderdragon.EnderDragonPart;
import net.minecraft.world.entity.decoration.ArmorStand;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;

import java.util.ArrayList;
import java.util.List;

import static dev.overcraft.sojourn.SojournStats.*;

/**
 * Sojourn's Railgun (her weapon graph 1A23): the left button fires rounds at 16 a second (projectiles: RailgunShotEntity), their
 * hits build her energy; the right button's Charged Shot spends it all on a piercing hitscan through every enemy on its line up
 * to a block. 45 rounds, 1.2 s reload (full at 0.96 s), automatic on empty.
 */
public final class Railgun {
	private Railgun() {
	}

	/** Each tick of her kit (Sojourn.tick): reload, energy decay, the two fires. */
	static void tick(ServerPlayer player, HeroState s, boolean controls) {
		double attack = Combat.attackRate(player);
		long now = player.level().getGameTime();
		reload(s, attack);
		if (s.reloadHeld > 0) {
			s.reloadHeld--;
		}
		s.weaponRecovery = Math.max(0, s.weaponRecovery - attack);
		s.sojournChargedLock = Math.max(0, s.sojournChargedLock - attack);
		decay(s, now);
		boolean rightPressed = s.secondaryHeld && !s.sojournRightWas;
		s.sojournRightWas = s.secondaryHeld;
		if (s.sojournFiring && now - s.sojournShotAt >= BURST_OVER) {
			// the burst is over (PRIMARY up, empty, the Charged Shot, G): 2BF5's Stop, its ring-out (643C hers, 8AF0 100 m)
			s.sojournFiring = false;
			SojournSounds.split(player, "railgun.fire_end", player.getEyePosition(), 100);
		}
		if (rightPressed && s.sojournEnergy <= 0 && controls) {
			// no energy: #451 false -> #632 0186, the shared "not available" click
			dev.overcraft.hero.HeroSounds.toOwner(player, dev.overcraft.registry.OcSounds.KIRIKO_ABILITY_DENIED);
		}
		// the spread comes back 0.3 s after the last shot, over 0.25 s (D #629 / #628)
		if (now - s.sojournShotAt > Ow.ticks(SPREAD_HOLD)) {
			s.sojournSpread = Math.max(0, s.sojournSpread - SPREAD_SHOTS / (SPREAD_RECOVER * 20));
		}
		double rate = RAILGUN_RATE / 20 * attack;
		if (!controls || !player.isAlive()) {
			s.sojournShotClock = 1;
			s.sojournCharged = 0;
			// (or a press shown just before G would refuse the next one's edge; this tick doesn't run for the dead, so a death reaches it through the
			// respawn's first tick, or Sojourn.equip on a switch)
			s.sojournChargedShown = false;
			s.sojournAim = null;
			return;
		}
		// the right button first: it outranks the rounds and the reload (D: its v33 priority 0x79 over their 0x2, #425 / #233 / #571).
		// Only its own recovery holds it back, a press then waiting 0.15 s (D: SECONDARY's buffer). A press her client has shown keeps
		// that: this edge taking over made her copies come twice (reproduced with a 100 ms dev lag)
		if (rightPressed && s.sojournEnergy > 0 && !s.sojournChargedShown) {
			s.sojournCharged = bufferTicks();
		}
		chargedIfReady(player, s);
		if (s.sojournCharged > 0 && --s.sojournCharged <= 0) {
			s.sojournChargedShown = false;
			s.sojournAim = null;
		}
		if (s.primaryAmmo == 0 && s.primaryReload < 0 && s.reloadHeld <= 0) {
			startReload(player, s);
		}
		// her fire is locked through the whole reload (D #283) and the Charged Shot's 0.65 s
		boolean ready = s.primaryReload < 0 && s.weaponRecovery <= 0;
		if (s.primaryHeld && ready && s.primaryAmmo > 0) {
			// an accumulator on the exact schedule: the first round at once, then 0.8 a tick (four rounds every five ticks)
			while (s.sojournShotClock >= 1 && s.primaryAmmo > 0) {
				s.sojournShotClock -= 1;
				s.primaryAmmo--;
				shoot(player, s, now);
			}
			s.sojournShotClock += rate;
			if (s.sojournShotAt == now) {
				// the fire layer's clip (the first of a burst 6F09, then 6F08: HeroAnimator)
				Combat.animate(player, "fire");
			}
		} else {
			s.sojournShotClock = Math.min(1, s.sojournShotClock + rate);
		}
	}

	/**
	 * Ticks a press waits: set one tick and counted down before each check after it, so it's looked at the tick it's made and on the
	 * 3 after, 0.15 s (D #421 m_246438AD). Set to 3 it was looked at for 0.10 s.
	 */
	static int bufferTicks() {
		return Ow.ticks(CHARGED_BUFFER) + 1;
	}

	/**
	 * Nothing holds the Charged Shot back but its own recovery and Overclock's cast (D #364: 0.75 s; W "can't fire until the cast
	 * ends"; M how it blocks). A reload, the rounds, a melee's recovery, a slide, Disruptor's cast don't (kept here, not by
	 * weaponRecovery, which is the rounds' and a melee's as well).
	 */
	static boolean chargedReady(HeroState s) {
		return s.sojournChargedLock <= 0 && !(s.sojournUlt >= 0 && s.sojournUlt < Ow.ticks(OVERCLOCK_CAST));
	}

	/** The shot she was shown: where from and where to, kept for this one press while it waits. */
	public record Aim(Vec3 eye, float yaw, float pitch) {
	}

	/**
	 * Her client has already shown this press (ClientSojourn): the shot goes now, on the packet, not at the next tick (Fabric queues it behind her moves on the one
	 * PacketProcessor, read: so her position here is the one she last sent). A client a moment ahead of the recovery here waits in the buffer. No energy here means her
	 * client was behind: nothing happens, and what it showed was a shot that wasn't (ours: no damage; only when the energy ran out as she pressed).
	 * <p>The rotation is hers, as in every move packet. The place isn't hers to say: the press says only how far between her last two positions she saw from, and it's
	 * worked out here on her own reported path (played: 0.7 m behind at a slide, perfect flicks missed 3 of 10).
	 */
	public static void pressedShown(ServerPlayer player, HeroState s, dev.overcraft.net.HeroInputPayload input) {
		if (s.hero != dev.overcraft.hero.Hero.SOJOURN) {
			return;
		}
		float yaw = input.yaw(), pitch = input.pitch();
		if (Float.isFinite(yaw) && Float.isFinite(pitch)) {
			pitch = Math.clamp(pitch, -90f, 90f);
			player.setYRot(yaw);
			player.setYHeadRot(yaw);
			player.setXRot(pitch);
		}
		s.sojournRightWas = true;
		if (s.sojournEnergy > 0) {
			s.sojournCharged = bufferTicks();
			s.sojournChargedShown = true;
			s.sojournAim = new Aim(shownEye(player, s, input.partial()), player.getYRot(), player.getXRot());
			chargedIfReady(player, s);
			if (s.sojournCharged == 0) {
				// fired on the packet, before this tick's countdown: a tick more, or 13 ticks of recovery ran out in 0.60 s against the data's
				// 0.65 (measured: next shot +603 ms; D #438)
				s.sojournChargedLock += 1;
				s.weaponRecovery += 1;
				// (at once, so her client can read a round trip off it: ClientSojourn.acked)
				net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking.send(player, new dev.overcraft.net.HeroActionPayload(player.getId(), "charged_ack"));
			}
		} else {
			s.sojournAim = null;
		}
	}

	/** Where her eyes were drawn from as she pressed. */
	public static Vec3 shownEye(ServerPlayer player, HeroState s, float partial) {
		return pathPoint(player.position(), s.sojournPosT1, s.sojournPosT2, partial).add(0, player.getEyeHeight(), 0);
	}

	/** A move packet handled (ServerMoveMixin): her last real step, from where to where. */
	public static void moved(ServerPlayer player) {
		HeroState s = HeroManager.state(player);
		if (s != null && s.hero == dev.overcraft.hero.Hero.SOJOURN && !player.position().equals(s.sojournPosT1)) {
			s.sojournPosT2 = s.sojournPosT1;
			s.sojournPosT1 = player.position();
		}
	}

	/**
	 * A press her client left to this side: fired as the recovery ends, or now. Mashing, the held bit may never fall between two ticks, and the edge in {@link #tick}
	 * never comes: 1 shot in 5 s at 15 clicks a second (real mouse events).
	 */
	static void pressedKept(ServerPlayer player, HeroState s) {
		s.sojournRightWas = true;
		if (s.sojournEnergy > 0 && !s.sojournChargedShown) {
			s.sojournCharged = bufferTicks();
			chargedIfReady(player, s);
		}
	}

	/** A jump longer than this between two positions is a teleport, not a move: no point between them. Over a tick at the slide jump's 27.4 m/s (ours). */
	private static final double PATH_STEP_MAX = 2;

	/**
	 * The point {@code partial} (0..1; anything else: the latest) of the way along her last step. {@code t1} and {@code t2}: where her last two move packets put
	 * her (moved): the step is t2 to t1; if the server has moved her since (a push), from t1 to where she is.
	 */
	static Vec3 pathPoint(Vec3 now, @org.jspecify.annotations.Nullable Vec3 t1, @org.jspecify.annotations.Nullable Vec3 t2, float partial) {
		Vec3 from = t1 != null && !t1.equals(now) ? t1 : t2;
		if (from == null || !Float.isFinite(partial) || from.distanceToSqr(now) > PATH_STEP_MAX * PATH_STEP_MAX) {
			return now;
		}
		return from.lerp(now, Math.clamp(partial, 0f, 1f));
	}

	private static void chargedIfReady(ServerPlayer player, HeroState s) {
		if (s.sojournCharged > 0 && s.sojournEnergy > 0 && chargedReady(s)) {
			boolean shown = s.sojournChargedShown;
			s.sojournCharged = 0;
			s.sojournChargedShown = false;
			chargedShot(player, s, shown);
			s.sojournShotClock = 1;
		}
	}

	/** R (not full, not reloading, not locked out), or the magazine empty. */
	static void startReload(ServerPlayer player, HeroState s) {
		if (s.primaryReload >= 0 || s.primaryAmmo >= RAILGUN_AMMO || s.weaponRecovery > 0) {
			return;
		}
		s.primaryReload = 0;
		Combat.animate(player, "reload");
		// the gun's own reload clips: 1P 6FCB's 30A6 (921C-921F) hers, 3P 70D5's 30C4 (962A-962D, 45 m) for others
		SojournSounds.split(player, "railgun.reload", player.getEyePosition(), 45);
	}

	/** Ticks with no round that end a burst (16 a second is four rounds every five ticks: a gap of 2 is still firing). */
	private static final int BURST_OVER = 3;

	private static void reload(HeroState s, double attack) {
		if (s.primaryReload < 0) {
			return;
		}
		s.primaryReload += attack;
		if (s.primaryReload >= Ow.ticks(RELOAD_FULL_AT)) {
			s.primaryAmmo = RAILGUN_AMMO;
		}
		if (s.primaryReload >= Ow.ticks(RELOAD)) {
			s.primaryReload = -1;
		}
	}

	/**
	 * 9 s after her last gain her energy runs down at 15 a second (D #596 / #590), not in Overclock (#931); above 100 after an
	 * Overcharged Overclock it drains to 100 at 20 a second first (#1487 / #1488).
	 */
	private static void decay(HeroState s, long now) {
		if (Sojourn.overclocked(s)) {
			return;
		}
		if (s.sojournEnergy > ENERGY_MAX) {
			s.sojournEnergy = Math.max(ENERGY_MAX, s.sojournEnergy - OVERCHARGED_DRAIN / 20);
		}
		if (s.sojournEnergy > 0 && now - s.sojournGainAt >= Ow.ticks(ENERGY_DECAY_DELAY)) {
			s.sojournEnergy = Math.max(0, s.sojournEnergy - ENERGY_DECAY / 20);
		}
	}

	/** Her energy's cap: 100, 150 in Overclock with Overcharged (D v971, 1A23 #1485). */
	static double cap(ServerPlayer player, HeroState s) {
		return Sojourn.overclocked(s) && HeroManager.hasPerk(player, dev.overcraft.hero.Perk.SOJOURN_OVERCHARGED)
			? ENERGY_MAX_OVERCHARGED : ENERGY_MAX;
	}

	/** Energy from a hit: none in Overclock (D #655 / #656 / #776). */
	private static void gain(ServerPlayer player, double energy) {
		HeroState s = HeroManager.state(player);
		if (s == null || s.hero != dev.overcraft.hero.Hero.SOJOURN || energy <= 0 || Sojourn.overclocked(s)) {
			return;
		}
		s.sojournEnergy = Math.max(s.sojournEnergy, Math.min(cap(player, s), s.sojournEnergy + energy));
		s.sojournGainAt = player.level().getGameTime();
		// #586 2C9A on each gain (5505)
		SojournSounds.own(player, "energy.gain");
	}

	// ---- the rounds ----

	/** One round from her eyes along her aim, spread inside the ellipse its ramp has reached. */
	private static void shoot(ServerPlayer player, HeroState s, long now) {
		dev.overcraft.hero.PressTrace.mark("srv_round");
		double share = Math.min(s.sojournSpread, SPREAD_SHOTS) / SPREAD_SHOTS;
		Vec3 dir = spread(player.getViewVector(1.0f), SPREAD_MAX * share, SPREAD_SIDE * share, player.getRandom());
		s.sojournSpread = Math.min(SPREAD_SHOTS, s.sojournSpread + 1);
		s.sojournShotAt = now;
		RailgunShotEntity shot = new RailgunShotEntity(player, player.level());
		// from her eyes, as Kiriko's kunai (the data's leave the gun's muzzle hp 0006: ours, so the crosshair is where they go)
		shot.launch(player.getEyePosition(), dir, Ow.speed(RAILGUN_SPEED));
		player.level().addFreshEntity(shot);
		// 2BF5 held while she fires (a self-repeating stream, built per round): its once-only first-shot sets on a burst's first
		// round; 2F98's sound slot 3412 (8F0D, 60 m) as each round is made
		SojournSounds.split(player, s.sojournFiring ? "railgun.fire" : "railgun.fire_first", player.getEyePosition(), 100);
		SojournSounds.at(player.level(), "railgun.projectile", player.getEyePosition(), 60);
		s.sojournFiring = true;
	}

	/** A round stopped on a block (RailgunShotEntity): 0701 type 2's hit (5F13 90 m + 5F21 32 m) and 31E5's look, on its face. */
	public static void hitBlock(ServerPlayer owner, Vec3 at, Vec3 normal) {
		SojournSounds.at(owner.level(), "railgun.hit_block", at, 90);
		Effects.play(owner.level(), "sojourn_round_hit", at, normal, null, 0, owner);
	}

	/** {@code dir} turned to a random point inside an ellipse {@code up} degrees tall and {@code side} wide (half-angles). */
	static Vec3 spread(Vec3 dir, double up, double side, net.minecraft.util.RandomSource random) {
		if (up <= 0 && side <= 0) {
			return dir;
		}
		Vec3 right = dir.cross(new Vec3(0, 1, 0));
		right = right.lengthSqr() < 1.0E-6 ? new Vec3(1, 0, 0) : right.normalize();
		Vec3 upv = right.cross(dir).normalize();
		double r = Math.sqrt(random.nextDouble());
		double a = random.nextDouble() * Math.PI * 2;
		return dir.add(right.scale(Math.tan(Math.toRadians(side)) * r * Math.cos(a)))
			.add(upv.scale(Math.tan(Math.toRadians(up)) * r * Math.sin(a))).normalize();
	}

	/** A round hit {@code entity} at {@code at} (RailgunShotEntity): its damage and her energy. */
	public static void hit(ServerPlayer owner, RailgunShotEntity shot, Entity entity, Vec3 at) {
		ServerLevel level = owner.level();
		EnderDragonPart part = entity instanceof EnderDragonPart p ? p : null;
		LivingEntity target = part != null ? part.parentMob : entity instanceof LivingEntity living ? living : null;
		DamageSource source = level.damageSources().thrown(shot, owner);
		if (target == null || target instanceof ArmorStand) {
			// an object (an end crystal, a boat, a minecart, an armor stand): hurt as an arrow does, +1 energy (+2 on a crit)
			// (an armor stand is a bystander: no energy for it, #99; its old +1 was a boat's, an end crystal's)
			boolean crit = target != null && dev.overcraft.hero.Headshot.crossed(target, at, shot.getDeltaMovement(), shot.hitRadius());
			entity.hurtServer(level, source, Ow.hp(RAILGUN_DAMAGE * (crit ? RAILGUN_CRIT : 1)));
			if (target == null) {
				gain(owner, ENERGY_OBJECT);
			}
			struck(owner, at);
			return;
		}
		if (!Allies.canHurt(owner, target)) {
			return;
		}
		struck(owner, at);
		boolean crit = part != null ? part == part.parentMob.head : dev.overcraft.hero.Headshot.crossed(target, at, shot.getDeltaMovement(), shot.hitRadius());
		HeroState s = HeroManager.state(owner);
		boolean pays = !Allies.isBystander(owner, target);
		if (crit && s != null && pays) {
			s.critAt = level.getGameTime();
		}
		double damage = RAILGUN_DAMAGE * (crit ? RAILGUN_CRIT : 1);
		dev.overcraft.brigitte.Barrier.took = false;
		float dealt = part != null ? Combat.damagePart(level, part, source, damage, Blow.weapon(crit).by(dev.overcraft.hero.Hero.SOJOURN))
			: Combat.damage(target, source, damage, Blow.weapon(crit).by(dev.overcraft.hero.Hero.SOJOURN));
		boolean barrier = dev.overcraft.brigitte.Barrier.took;
		dev.overcraft.brigitte.Barrier.took = false;
		Combat.credit(owner, dealt, target);
		Combat.addFireForDamage(owner, dealt, target);
		if (dealt > 0) {
			Effects.hitMarker(owner, target, crit);
		}
		if (crit && s != null && pays) {
			Sojourn.sharpshooter(owner, s, dealt);
		}
		// energy from the hit, not the damage: none on a hit that did nothing (invulnerable) or on a bystander (#99), +1 on a barrier
		gain(owner, barrier ? ENERGY_BARRIER : dealt > 0 && pays ? crit ? ENERGY_CRIT : ENERGY_HIT : 0);
	}

	/** A round stopped by a barrier: +1 energy (the +1 hit() gives for one took on the way to a target). */
	public static void hitBarrier(ServerPlayer owner) {
		gain(owner, ENERGY_BARRIER);
	}

	/**
	 * A round on something (a creature, an object): 2F98's "on a target" slot 2837 -> 4010 -> 8DE7, the shared crack, in her
	 * head; 0701 type 0's 3E84 (8D36 hers, 9058 500 m at the hit for others); 31E5's look there.
	 */
	private static void struck(ServerPlayer owner, Vec3 at) {
		SojournSounds.own(owner, "railgun.hit");
		SojournSounds.own(owner, "railgun.hit_enemy");
		SojournSounds.at(owner.level(), "railgun.hit_enemy_3p", at, 500, owner);
		Effects.play(owner.level(), "sojourn_round_hit", at, Vec3.ZERO, null, 1, owner);
	}

	// ---- Charged Shot ----

	/** Her copy of its gun's sound, by the energy spent (below; ClientSojourn): 2835, pitched by energy in three bins (M). */
	public static String chargedFireSound(double energy) {
		double charge = Math.min(1, energy / ENERGY_MAX);
		return charge <= 0.3 ? "charged.fire_low" : charge <= 0.9 ? "charged.fire_mid" : "charged.fire";
	}

	/**
	 * One shot along her aim, through every enemy on its line up to a block: 20 + energy each, spending it all. {@code shown}: her
	 * client has already played its sounds, look and clip (ClientSojourn), so only others get them from here; the damage is here.
	 */
	private static void chargedShot(ServerPlayer player, HeroState s, boolean shown) {
		dev.overcraft.hero.PressTrace.mark("srv_shot");
		ServerLevel level = player.level();
		double energy = s.sojournEnergy;
		s.sojournEnergy = 0;
		// it ends a reload: on top of v33 at 0x79 it puts the reload's #233 (0x2) under it, whose under plug sets v51 = 0 (#234) and
		// whose anim and wait stop: the magazine keeps what it has, full only past #285's 0.96 s (D H nodes, M the stack's meaning).
		// The owner's rule for a cut reload too (HeroState.interruptReload). An empty magazine reloads again after the recovery
		// (#75 needs v2447 = 0; startReload's weaponRecovery here). Every client's animator ends the reload's look on this clip
		boolean cut = s.primaryReload >= 0;
		s.interruptReload(0);
		if (shown && cut) {
			// her client cut what it knew of as she pressed, and this reload's clip and sound may have crossed her press on the wire:
			// behind them in the same stream, this ends them (HeroAnimator.trigger; a ghost reload at a 100 ms dev lag)
			net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking.send(player, new dev.overcraft.net.HeroActionPayload(player.getId(), "reload_cut"));
		}
		s.sojournChargedLock = Ow.ticks(CHARGED_LOCKOUT);
		s.weaponRecovery = Math.max(s.weaponRecovery, Ow.ticks(CHARGED_LOCKOUT));
		if (shown) {
			Combat.animateOthers(player, "charged_shot");
		} else {
			Combat.animate(player, "charged_shot");
		}
		// a shown press's shot is what she was shown, wherever a move packet has turned her since; anything else, where the server has her
		Aim aim = shown ? s.sojournAim : null;
		s.sojournAim = null;
		// (a shown press that waited in the buffer: from where she pressed if she's still about there, else from where she is: a modified client could
		// press from a corner and step back)
		Vec3 eye = aim != null && aim.eye().distanceToSqr(player.getEyePosition()) <= PATH_STEP_MAX * PATH_STEP_MAX ? aim.eye() : player.getEyePosition();
		dev.overcraft.hero.PressTrace.mark(String.format(java.util.Locale.ROOT, "srv_eye %.3f %.3f %.3f %.2f", eye.x, eye.y, eye.z, aim != null ? aim.yaw() : player.getYRot()));
		Vec3 end = eye.add((aim != null ? Vec3.directionFromRotation(aim.pitch(), aim.yaw()) : player.getViewVector(1.0f)).scale(CHARGED_RANGE));
		var blockHit = dev.overcraft.hero.Rays.clip(level, new ClipContext(eye, end, ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, player));
		Vec3 stop = blockHit.getType() == HitResult.Type.MISS ? end : blockHit.getLocation();
		stop = dev.overcraft.hero.Combat.crystalStop(player, eye, stop);
		record Hit(Entity entity, Vec3 at, double dist) {
		}
		List<Hit> hits = new ArrayList<>();
		java.util.Set<LivingEntity> seen = new java.util.HashSet<>();
		for (Entity e : level.getEntities(player, new AABB(eye, stop).inflate(CHARGED_RADIUS + 2))) {
			// the dragon's own box is 16 m wide: only its parts take a shot (it took every shot through the air beside it, quartered: a critique, reproduced)
			if (e instanceof net.minecraft.world.entity.boss.enderdragon.EnderDragon) {
				continue;
			}
			LivingEntity target = e instanceof EnderDragonPart part ? part.parentMob : e instanceof LivingEntity living ? living : null;
			if (target != null ? !target.isAlive() || !Allies.canHurt(player, target) || target == player
				: !e.isPickable() || e.isRemoved()) {
				continue;
			}
			java.util.Optional<Vec3> at = dev.overcraft.hero.Combat.clipEntity(e, CHARGED_RADIUS, eye, stop);
			if (at.isEmpty() && e.getBoundingBox().inflate(CHARGED_RADIUS).contains(eye)) {
				at = java.util.Optional.of(eye);
			}
			at.ifPresent(v -> hits.add(new Hit(e, v, v.distanceTo(eye))));
		}
		hits.sort(java.util.Comparator.comparingDouble(Hit::dist));
		double base = CHARGED_BASE + (CHARGED_FULL - CHARGED_BASE) * energy / ENERGY_MAX;
		// 2484's 2835 (517B hers, 517D 100 m), pitched by game parameter 2139477060 (read as energy / 100, M: three bins), and
		// its sound slot 3349 (8F11 + 551F, 60 m) for everyone
		String fire = chargedFireSound(energy);
		Vec3 from = muzzle(player);
		if (shown) {
			SojournSounds.at(level, fire + "_3p", eye, 100, player);
			SojournSounds.at(level, "charged.shot", eye, 60, player);
			Effects.play(level, "sojourn_tracer", from, stop.subtract(from), player, (int) Math.round(energy), player, player);
		} else {
			SojournSounds.split(player, fire, eye, 100);
			SojournSounds.at(level, "charged.shot", eye, 60);
			Effects.play(level, "sojourn_tracer", from, stop.subtract(from), player, (int) Math.round(energy), player);
		}
		s.sojournCharging = true;
		for (Hit hit : hits) {
			EnderDragonPart part = hit.entity() instanceof EnderDragonPart p ? p : null;
			LivingEntity target = part != null ? part.parentMob : hit.entity() instanceof LivingEntity living ? living : null;
			if (target != null && !seen.add(target)) {
				// the dragon once, by the first of its parts on the line
				continue;
			}
			double falloff = falloff(hit.dist());
			DamageSource source = shotSource(player);
			// each one it goes through: the crack in her head (4010), 06FD type 0's 3DBE (8D93 hers, 8FA4 500 m), 22BF's look
			SojournSounds.own(player, "charged.hit");
			SojournSounds.own(player, "charged.hit_enemy");
			SojournSounds.at(level, "charged.hit_enemy_3p", hit.at(), 500, player);
			Effects.play(level, "sojourn_charged_hit", hit.at(), Vec3.ZERO, null, 1, player);
			if (target == null) {
				hit.entity().hurtServer(level, source, Ow.hp(base * falloff));
				continue;
			}
			boolean crit = part != null ? part == part.parentMob.head : dev.overcraft.hero.Headshot.crossed(target, hit.at(), stop.subtract(eye), CHARGED_RADIUS);
			boolean pays = !Allies.isBystander(player, target);
			if (crit && pays) {
				s.critAt = level.getGameTime();
			}
			double damage = base * falloff * (crit ? CHARGED_CRIT : 1);
			// the Charged Shot is her weapon's secondary fire with an icon of its own (the wiki: "Sojourn via Charged Shot,
			// Disruptor Shot or Overclock"); fired in Overclock, the ult's (it only exists so while the ult runs: kill_feed.md)
			Blow blow = (Sojourn.overclocked(s) ? Blow.ult("overclock").crit(crit) : Blow.weapon("charged_shot", crit))
				.by(dev.overcraft.hero.Hero.SOJOURN);
			float dealt = part != null ? Combat.damagePart(level, part, source, damage, blow) : Combat.damage(target, source, damage, blow);
			Combat.credit(player, dealt, target);
			Combat.addFireForDamage(player, dealt, target);
			if (dealt > 0) {
				Effects.hitMarker(player, target, crit);
			}
			if (crit && pays) {
				Sojourn.sharpshooter(player, s, dealt);
			}
		}
		s.sojournCharging = false;
		if (blockHit.getType() != HitResult.Type.MISS) {
			// on the block it stopped at: 06FD type 2's 3DC0 (5517 90 m + 5518 32 m) and 22BF's look on its face
			SojournSounds.at(level, "charged.hit_block", stop, 90);
			net.minecraft.core.Direction face = ((net.minecraft.world.phys.BlockHitResult) blockHit).getDirection();
			Effects.play(level, "sojourn_charged_hit", stop, new Vec3(face.getStepX(), face.getStepY(), face.getStepZ()), null, 0,
				player);
		}
	}

	/** Full to 40 m, then down to 50 % at 60 m and past it. */
	static double falloff(double metres) {
		return metres <= CHARGED_FALLOFF_START ? 1 : metres >= CHARGED_FALLOFF_END ? CHARGED_FALLOFF_MIN
			: 1 - (1 - CHARGED_FALLOFF_MIN) * (metres - CHARGED_FALLOFF_START) / (CHARGED_FALLOFF_END - CHARGED_FALLOFF_START);
	}

	/** Where her gun's muzzle is, from her eyes in her look's frame (ours, by eye: right, down, ahead; the tracer only). */
	private static Vec3 muzzle(ServerPlayer player) {
		Vec3 eye = player.getEyePosition();
		Vec3 look = player.getViewVector(1.0f);
		Vec3 side = look.cross(new Vec3(0, 1, 0));
		side = side.lengthSqr() < 1.0E-6 ? new Vec3(1, 0, 0) : side.normalize();
		Vec3 up = side.cross(look).normalize();
		Vec3 at = eye.add(side.scale(0.2)).add(up.scale(-0.15)).add(look.scale(0.7));
		return dev.overcraft.hero.Rays.clip(player.level(), new ClipContext(eye, at, ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, player)).getType()
			== HitResult.Type.MISS ? at : eye;
	}


	/** Damage from her with no projectile of its own (the Charged Shot: hitscan), so a kill isn't a melee kill. */
	private static DamageSource shotSource(ServerPlayer owner) {
		return dev.overcraft.hero.Combat.hitscan(owner);
	}
}
