package dev.overcraft.client;

import dev.overcraft.Overcraft;
import dev.overcraft.client.effect.KirikoFx;
import dev.overcraft.hero.Hero;
import dev.overcraft.net.EffectPayload;
import dev.overcraft.net.HeroInputPayload;
import dev.overcraft.net.HeroSyncPayload;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.resources.Identifier;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.Iterator;
import java.util.List;
import java.util.Set;

/**
 * Your own shot, seen and heard as you click (#194, its idea 3): the weapon's clip, its sound, its muzzle and, where the bullet goes
 * exactly where you aim, its line. The server still decides what a shot does: the hit marker, the damage and the other players' copies
 * are its own, a ping later.
 *
 * <p>The server doesn't know any of this. It sends its copy of the shot as it always did, and this drops it once, for a shot already
 * shown ({@link #echo}). A shot it fires that wasn't called here plays as it arrives; one called here that it never fires (a stun on
 * its way) is a shot without an effect, and nothing is called again until the server fires or a second passes.
 *
 * <p>Moira's spray and drain beam show their start at the press, her spray its look too (moiraSpray); Mercy's staff its lock (mercyBeam). Not here: Sojourn's Charged
 * Shot (ClientSojourn has its own), and what Moira's drain locks onto (an enemy, placed differently here and on the server). A stun shows its round trip's worth of shots refused: at 100 ms of lag, Tracer 8, D.Va 5, the others 1 or 2.
 */
public final class ClientShots {
	/** Off: every shot waits for the server's copy (the dev harness's "pvp ownshots off"). */
	public static boolean on = true;

	/** Ours: after an ability, the ultimate or a melee, its cast holds the gun back for a time the client isn't told. */
	private static final long CAST_NANOS = 1_000_000_000L;
	/** Ours: beyond the ping, how late the server's copy may be: its tick, ours, a slow frame. */
	private static final long LATE_NANOS = 250_000_000L;
	private static final long TICK_NANOS = 50_000_000L;

	/** One weapon's shot as the server would announce it: {@code drops} every name its copy may come under. */
	/** {@code alts}: names of which the server sends one (a first shot's sound or the next's, a forehand or a backhand): once one comes, the others of its kind go. */
	private record Shot(String clip, double ticks, List<String> own, List<String> world, List<EffectPayload> effects, Set<String> drops, Set<String> alts) {
	}

	/** A shot shown here whose copy hasn't come yet. */
	private static final class Shown {
		final long at = System.nanoTime();
		final double ticks;
		final Set<String> left;
		final Set<String> alts;
		boolean answered;

		final boolean press;

		Shown(Shot shot, boolean press) {
			this.press = press;
			ticks = shot.ticks;
			left = new HashSet<>(shot.drops);
			alts = shot.alts;
		}
	}

	private static final List<Shown> SHOWN = new ArrayList<>();
	private static Hero hero;
	private static long nextAt, blockedUntil, roundTrip, lastGap;
	/** Let go since the last shot: the next is a burst's first (Tracer, Sojourn, Lifeweaver). */
	private static boolean first = true;
	/** Which cannon the next volley shown leaves (the server alternates its own: FusionCannons.volley). */
	private static boolean fusionSide;
	/** Whether Brigitte's next swing shown is a backhand: set from her server's swings as they come (it alternates them: Brigitte.startSwing). */
	private static boolean flailBack;
	/** When D.Va's right button last went down with Defense Matrix ready (nanoTime; 0 none). */
	private static long dvaMatrixAt;
	/** When Illari's last shot's copy came here (nanoTime; 0 none): her rifle's charge starts from it. */
	private static long illariShotSeen;
	/** The last press's trip (nanoseconds; 0 none): a ping that has just fallen shows here before roundTrip follows it. */
	private static long lastTrip;
	private static boolean dvaRight;
	/** When Moira's spray was last shown at a press (nanoTime; 0 none), and the buttons as last held: her own spray's look until the server's comes. */
	private static long moiraSprayAt;
	private static int lastHeld;
	/** Mercy's staff as her client runs it (Mercy.beam's rules): the mode her buttons ask for, the buttons last tick, and the beam shown. */
	private static int mercyMode, mercyHeld, mercyShownMode, mercyTarget = -1;
	/** When the shown lock was picked here (nanoTime), and an ally the server didn't take: not picked again until then. */
	private static long mercyPickedAt, mercyRefusedUntil;
	private static int mercyRefused = -1;

	/** Kitsune Rush's attack speed, as fire() paces shots by it (Combat.attackRate's rush part: the client isn't told the rest). */
	private static double rushRate(HeroSyncPayload s) {
		return s.rushed() ? 1 + dev.overcraft.kiriko.KirikoStats.RUSH_ATTACK_SPEED : 1;
	}
	/** Sigma's next volley clip, 0 to 2: set from his server's volleys as they come (they cycle: Hyperspheres.tick). */
	private static int sigmaVolley;

	/** For the dev harness: shots shown here, those the server fired, those it didn't, those it fired unshown. */
	public static int shown, answered, refused, unshown;
	private static long lead;

	private ClientShots() {
	}

	public static void reset() {
		SHOWN.clear();
		nextAt = blockedUntil = roundTrip = lastGap = 0;
		first = true;
		flailBack = fusionSide = false;
		sigmaVolley = 0;
		dvaMatrixAt = illariShotSeen = lastTrip = moiraSprayAt = meleeReadyAt = torbHammerUntil = torbSwapUntil = 0;
		mercyMode = mercyHeld = mercyShownMode = 0;
		mercyTarget = mercyRefused = -1;
		mercyPickedAt = mercyRefusedUntil = 0;
	}

	/**
	 * Her own Mercy's state with the beam her client shows ({@code synced} the server's): the mode her buttons hold, at the ally the server has
	 * locked, or before it has, the one it would pick (Mercy.beamTarget) for a round trip; off as she lets go.
	 */
	public static ClientMercy.State mercyBeam(ClientMercy.State synced) {
		if (!on || hero != Hero.MERCY) {
			return synced;
		}
		int mode = mercyTarget >= 0 ? mercyMode : dev.overcraft.mercy.Mercy.BEAM_NONE;
		return new ClientMercy.State(synced.flags(), synced.gaTarget(), synced.gaTo(), mode, mode == dev.overcraft.mercy.Mercy.BEAM_NONE ? -1 : mercyTarget,
			mercyTarget == synced.beamTarget() ? synced.chain() : List.of());
	}

	/** Each tick: Mercy's staff as the server will run it (Mercy.beam), and the sounds it makes as it locks, changes and lets go (Mercy.beamSounds). */
	private static void mercyTick(int held, long now) {
		int none = dev.overcraft.mercy.Mercy.BEAM_NONE, heal = dev.overcraft.mercy.Mercy.BEAM_HEAL, boost = dev.overcraft.mercy.Mercy.BEAM_BOOST;
		Minecraft mc = Minecraft.getInstance();
		ClientMercy.State s = hero == Hero.MERCY && on ? ClientMercy.synced(mc.player) : null;
		int buttons = ((held & P) != 0 ? 1 : 0) | ((held & S) != 0 ? 2 : 0);
		int fresh = buttons & ~mercyHeld;
		mercyHeld = buttons;
		int mode = mercyMode;
		if ((fresh & 2) != 0) {
			mode = boost;
		} else if ((fresh & 1) != 0) {
			mode = heal;
		} else if (mode == heal && (buttons & 1) == 0) {
			mode = (buttons & 2) != 0 ? boost : none;
		} else if (mode == boost && (buttons & 2) == 0) {
			mode = (buttons & 1) != 0 ? heal : none;
		} else if (mode == none && buttons != 0) {
			mode = (buttons & 1) != 0 ? heal : boost;
		}
		int out = dev.overcraft.mercy.Mercy.FLAG_BLASTER | dev.overcraft.mercy.Mercy.FLAG_SWAP | dev.overcraft.mercy.Mercy.FLAG_RESURRECT
			| dev.overcraft.mercy.Mercy.FLAG_VALKYRIE_CAST;
		if (s == null || (s.flags() & out) != 0 || !mc.player.isAlive() || ClientPotg.active()) {
			mode = none;
		}
		mercyMode = mode;
		int target = -1;
		if (mode != none) {
			if (s.beamTarget() >= 0) {
				// the server's lock: it keeps it while she holds
				target = s.beamTarget();
			} else if (mercyTarget >= 0 && now - mercyPickedAt < roundTrip + LATE_NANOS && mc.level.getEntity(mercyTarget) instanceof net.minecraft.world.entity.LivingEntity t && t.isAlive()) {
				target = mercyTarget;
			} else {
				if (mercyTarget >= 0 && mercyPickedAt != 0) {
					// shown, and the server didn't take it
					mercyRefused = mercyTarget;
					mercyRefusedUntil = now + 1_000_000_000L;
				}
				double range = s.has(dev.overcraft.mercy.Mercy.FLAG_VALKYRIE) ? dev.overcraft.mercy.MercyStats.BEAM_RANGE_VALKYRIE : dev.overcraft.mercy.MercyStats.BEAM_RANGE;
				net.minecraft.world.entity.LivingEntity pick = dev.overcraft.mercy.Mercy.beamTarget(mc.player, range);
				if (pick != null && !(pick.getId() == mercyRefused && now < mercyRefusedUntil)) {
					target = pick.getId();
					mercyPickedAt = now;
				}
			}
		}
		if (target >= 0 && s != null && target == s.beamTarget()) {
			mercyPickedAt = 0;
		}
		boolean lockedBefore = mercyTarget >= 0;
		int before = mercyShownMode, after = target >= 0 ? mode : none;
		if (target != mercyTarget || after != before) {
			trace("beam " + before + " -> " + after + " at " + target + " (server " + (s == null ? "-" : s.beamMode() + " at " + s.beamTarget()) + ", buttons " + buttons + ")");
		}
		mercyTarget = target;
		mercyShownMode = after;
		// the sounds the server makes for the same change (hers: no 3p copy reaches her), its copies swallowed
		List<String> own = new ArrayList<>();
		if (target >= 0 && !lockedBefore) {
			own.add("mercy.beam.lock");
		} else if (target < 0 && lockedBefore) {
			own.add("mercy.beam.unlock");
		}
		if (before != after) {
			if (before != none) {
				own.add(before == heal ? "mercy.beam.heal.end" : "mercy.beam.boost.end");
			}
			if (after != none) {
				own.add(after == heal ? "mercy.beam.heal.start" : "mercy.beam.boost.start");
			}
		}
		if (!own.isEmpty() && mc.player != null) {
			Shot shot = shot(null, 1, own, List.of(), List.of());
			SHOWN.add(new Shown(shot, true));
			shown++;
			trace("shown beam " + own);
			play(mc, mc.player, shot);
		}
	}

	/**
	 * Whether her own Biotic Grasp spray is drawn, {@code server} what her synced look says (ClientMoira): from a press it showed until that
	 * look can have come (a round trip and the copy's slack), and off as she lets go, as the server stops it on the tick the release reaches it.
	 */
	public static boolean moiraSpray(boolean server) {
		if (!on || hero != Hero.MOIRA) {
			return server;
		}
		if ((lastHeld & P) == 0) {
			return false;
		}
		return server || moiraSprayAt != 0 && System.nanoTime() - moiraSprayAt < roundTrip + LATE_NANOS;
	}

	/** The harness's "pvp ownshots trace": each shot, copy and refusal in the log. */
	public static boolean trace;
	private static long traceFrom;

	private static void trace(String what) {
		if (trace) {
			long now = System.nanoTime();
			traceFrom = traceFrom == 0 || now - traceFrom > 60_000_000_000L ? now : traceFrom;
			HeroSyncPayload s = ClientHero.sync();
			dev.overcraft.Overcraft.LOG.info("SHOT {} {} (ammo {} reload {} waiting {} mode {})", String.format(java.util.Locale.ROOT, "%.0f", (now - traceFrom) / 1e6), what,
				s.primaryAmmo(), s.primaryReload(), SHOWN.size(), s.mode());
		}
	}

	public static String stats() {
		return String.format(java.util.Locale.ROOT, "shown %d answered %d refused %d unshown %d, %d ms ahead, round trip %d ms", shown, answered, refused, unshown, answered == 0 ? 0 : lead / answered / 1_000_000, roundTrip / 1_000_000);
	}

	public static void clearStats() {
		shown = answered = refused = unshown = 0;
		lead = 0;
	}

	/** A fire button went down ({@code held}: the buttons as they are now). */
	static void pressed(int held) {
		fire(held, true);
	}

	/** Each tick of the hero's controls: the shots of a held button, at the weapon's rate. */
	static void tick(int held, int pressed, int extra) {
		long now = System.nanoTime();
		lastHeld = held;
		if (hero == Hero.MERCY || mercyTarget >= 0 || mercyMode != 0) {
			mercyTick(held, now);
		}
		if (ClientHero.hero() != hero) {
			hero = ClientHero.hero();
			long ping = roundTrip;
			reset();
			roundTrip = ping;
		}
		expire(now);
		HeroSyncPayload s = ClientHero.sync();
		boolean right = (held & HeroInputPayload.HELD_SECONDARY) != 0;
		if (hero == Hero.DVA && right && !dvaRight && s.secondaryReload() < 0 && s.meter() > 0) {
			dvaMatrixAt = now;
		}
		dvaRight = right;
		if ((pressed & HeroInputPayload.PRESS_MELEE) != 0) {
			melee(now, s);
		}
		if ((pressed & HeroInputPayload.PRESS_ABILITY_1) != 0 && s.ability1Cooldown() <= 0.1
			|| (pressed & HeroInputPayload.PRESS_ABILITY_2) != 0 && s.ability2Cooldown() <= 0.1
			|| (pressed & HeroInputPayload.PRESS_ULTIMATE) != 0 && s.ultCharge() >= s.ultCost()
			|| (pressed & HeroInputPayload.PRESS_MELEE) != 0 && hero != Hero.BRIGITTE && !(hero == Hero.TORBJORN && torbHammer(s))) {
			// (Brigitte's melee is a swing of the same flail, Torbjorn's with the hammer out of the hammer, paced as one: melee())
			blockedUntil = now + CAST_NANOS + roundTrip;
		}
		if ((pressed & HeroInputPayload.PRESS_RELOAD) != 0) {
			// until the server says it's reloading
			blockedUntil = Math.max(blockedUntil, now + LATE_NANOS + roundTrip);
		}
		if (hero == Hero.TORBJORN && (extra & (HeroInputPayload.EXTRA_STAFF | HeroInputPayload.EXTRA_BLASTER | HeroInputPayload.EXTRA_SWAP)) != 0) {
			// after the melee, as the server (HeroManager.act: the melee with the weapon out, then Torbjorn.extra's swap); before, a
			// melee and a swap in one tick showed the new weapon's and the server did the old one's (the review of 0.3.164)
			torbSwap(extra, now);
		}
		if (hero == Hero.TORBJORN && (pressed & HeroInputPayload.PRESS_ULTIMATE) != 0 && s.ultCharge() >= s.ultCost()
			&& (s.mode() & dev.overcraft.torbjorn.Torbjorn.MODE_MOLTEN) == 0 && torbHammer(s)) {
			// Molten Core puts the hammer away at the cast (Torbjorn.castUlt), after this tick's melee as the server: till the sync says
			// so a melee showed a hammer swing the server refused, doing a Quick Melee (4 of 4 at 100 ms, the review of 0.3.164)
			torbHammer = false;
			torbHammerUntil = now + roundTrip + LATE_NANOS;
		}
		if ((held & (HeroInputPayload.HELD_PRIMARY | HeroInputPayload.HELD_SECONDARY)) == 0) {
			if (!first && hero == Hero.TRACER) {
				// 0.2 s from a burst's end to the next (Tracer.REFIRE_LOCK)
				nextAt = Math.max(nextAt, now + (long) (dev.overcraft.tracer.TracerStats.REFIRE_LOCK * 1e9));
			}
			first = true;
			return;
		}
		// as many as its pace allows this tick: over 20 a second (Sombra's and Tracer's guns in Kitsune Rush, 30) some ticks show two,
		// as the server fires them (Sombra.tick, Tracer.pistols)
		for (int i = 0; i < 3; i++) {
			int before = shown;
			fire(held, false);
			if (shown == before || lastGap >= TICK_NANOS) {
				// (a pace of a tick or more shows one a tick, as before: a late tick isn't caught up with a second)
				break;
			}
		}
	}

	private static void fire(int held, boolean press) {
		Minecraft mc = Minecraft.getInstance();
		LocalPlayer player = mc.player;
		long now = System.nanoTime();
		// (a tick early is the same tick for the server's clock)
		if (!on || player == null || mc.level == null || ClientHero.hero() != hero || now < blockedUntil || now + TICK_NANOS / 5 < nextAt || !player.isAlive()
			|| ClientPotg.active()) {
			return;
		}
		HeroSyncPayload s = ClientHero.sync();
		int waiting = 0;
		for (Shown w : SHOWN) {
			waiting += w.answered ? 0 : 1;
		}
		Shot shot = shot(mc, player, s, held, press, waiting);
		if (shot == null) {
			return;
		}
		if (waiting > 0 && waiting * shot.ticks * TICK_NANOS > roundTrip + LATE_NANOS + shot.ticks * TICK_NANOS) {
			// the server fires more slowly than this thinks: its copies set the pace
			return;
		}
		double rate = rushRate(s);
		long gap = (long) (shot.ticks / rate * TICK_NANOS);
		lastGap = gap;
		nextAt = press || now - nextAt > TICK_NANOS ? now + gap : nextAt + gap;
		boolean begins = press || first;
		first = false;
		shown++;
		trace("shown " + shot.clip);
		SHOWN.add(new Shown(shot, begins));
		play(mc, player, shot);
		if (hero == Hero.MOIRA && "spray".equals(shot.clip)) {
			moiraSprayAt = now;
		}
	}

	private static void play(Minecraft mc, LocalPlayer player, Shot shot) {
		if (shot.clip != null) {
			OvercraftClient.action(player.getId(), shot.clip, (mc.level.getGameTime() + mc.getDeltaTracker().getGameTimeDeltaPartialTick(true)) / 20f);
		}
		for (String sound : shot.own) {
			ClientHero.playOwn(Overcraft.id(sound), 1, 1, player.getRandom().nextLong());
		}
		Vec3 eye = player.getEyePosition(mc.getDeltaTracker().getGameTimeDeltaPartialTick(true));
		for (String sound : shot.world) {
			SoundEvent event = net.minecraft.core.registries.BuiltInRegistries.SOUND_EVENT.getValue(Overcraft.id(sound));
			if (event != null) {
				mc.level.playLocalSound(eye.x, eye.y, eye.z, event, SoundSource.PLAYERS, 1, 1, false);
			}
		}
		for (EffectPayload effect : shot.effects) {
			KirikoFx.play(effect);
		}
	}

	/** A swing of Brigitte's flail, forehand and backhand in turn (Brigitte.startSwing). */
	private static Shot flail(LocalPlayer me, HeroSyncPayload s) {
		boolean back = flailBack;
		flailBack = !flailBack;
		Vec3 at = me.position(), aim = me.getViewVector(1);
		Vec3 flat = new Vec3(aim.x, 0, aim.z).lengthSqr() < 1.0E-6 ? new Vec3(0, 0, 1) : new Vec3(aim.x, 0, aim.z).normalize();
		// (Kitsune Rush hurries it: Brigitte.swing counts at her attack rate, as fire() and melee() pace it)
		return shot(back ? "swing_2" : "swing", 20 * (dev.overcraft.brigitte.BrigitteStats.FLAIL_WINDUP + dev.overcraft.brigitte.BrigitteStats.FLAIL_RECOVERY),
			List.of(back ? "brigitte.flail.backhand" : "brigitte.flail.forehand"), List.of(), List.of(effect("brigitte_swing", at, flat, me.getId(), back ? 1 : 0)),
			"clip:swing", "clip:swing_2", "sound:brigitte.flail.forehand", "sound:brigitte.flail.backhand");
	}

	/** Torbjorn's weapon as his own presses have it, for a round trip after one (else the server's), and the end of its swap. */
	private static boolean torbHammer;
	private static long torbHammerUntil, torbSwapUntil;
	/** A hammer swing started by his melee during the swap (Torbjorn.startSwing doesn't wait for the swap, one at a time). */
	private static boolean torbSwapSwing;

	private static boolean torbHammer(HeroSyncPayload s) {
		return System.nanoTime() < torbHammerUntil ? torbHammer : (s.mode() & dev.overcraft.torbjorn.Torbjorn.MODE_HAMMER) != 0;
	}

	/** His weapon-swap keys (Torbjorn.input): the other weapon, out after its 0.4 s (Torbjorn.swap), no shot of either till then. */
	private static void torbSwap(int extra, long now) {
		HeroSyncPayload s = ClientHero.sync();
		if ((s.mode() & dev.overcraft.torbjorn.Torbjorn.MODE_MOLTEN) != 0) {
			return;
		}
		boolean was = torbHammer(s);
		boolean want = (extra & HeroInputPayload.EXTRA_STAFF) != 0 ? false : (extra & HeroInputPayload.EXTRA_BLASTER) != 0 ? true : !was;
		if (want == was) {
			return;
		}
		torbHammer = want;
		trace("swap to " + (want ? "hammer" : "gun"));
		// a tick short of the 0.4 s: the server counts them from the tick it takes the press (Torbjorn.tick takes one off that same
		// tick), and at no lag its first shot came before the client's tick, unshown; shown a little early, it's still answered
		torbSwapUntil = now + (long) (dev.overcraft.torbjorn.TorbjornStats.SWAP * 1e9) - TICK_NANOS;
		torbHammerUntil = torbSwapUntil + roundTrip + LATE_NANOS;
		// the new weapon from the swap's end, not the old one's gap: the swap ends a hammer swing (Torbjorn.swap) and the hammer
		// doesn't wait on the gun's recovery; a swap just after a shot held the first of the other weapon back and the server's
		// came unshown (hammer to gun at 0 ms: 1 rivet shown, 5 unshown in 2.5 s held; the review of 0.3.164)
		nextAt = torbSwapUntil;
		torbSwapSwing = false;
		// and the new weapon's pace: an unshown copy waits lastGap (echoClip), and the hammer's 0.6 s left there after a swap to the
		// gun let each 0.51 s rivet come before the client's, unshown, for as long as it was held (at 0 ms: 1 shown, 5 unshown in 2.5 s)
		double interval = want ? dev.overcraft.torbjorn.TorbjornStats.HAMMER_INTERVAL : dev.overcraft.torbjorn.TorbjornStats.RIVET_INTERVAL;
		lastGap = (long) (20 * interval * torbOverload(s) / rushRate(s) * TICK_NANOS);
	}

	/**
	 * A swing of his hammer (Torbjorn.startSwing), paced as the server's Combat.attackRate: Overload's +43 % and Kitsune Rush's
	 * +50 % add (1.93), where dividing by each in turn (fire() and melee() divide by rushRate) made 2.15, and swings shown
	 * sooner than the server's, under both (the review of 0.3.164).
	 */
	private static Shot torbHammerSwing(HeroSyncPayload s) {
		return shot("hammer_swing", 20 * dev.overcraft.torbjorn.TorbjornStats.HAMMER_INTERVAL * torbOverload(s),
			List.of("torbjorn.hammer.swing"), List.of(), List.of());
	}

	/**
	 * What Overload takes off his intervals, on top of the Rush fire() and melee() divide by: the server adds them (Combat.attackRate),
	 * so rush / (rush + 0.43). His rivets were paced by Rush alone, slower than the server fired them in Overload (the review of 0.3.169).
	 */
	private static double torbOverload(HeroSyncPayload s) {
		double overload = (s.mode() & dev.overcraft.torbjorn.Torbjorn.MODE_OVERLOAD) != 0 ? dev.overcraft.torbjorn.TorbjornStats.OVERLOAD_ATTACK : 0;
		double rush = rushRate(s);
		return rush / (rush + overload);
	}

	/**
	 * Her volley's pace in the server's ticks (Mediblaster.tick), times the rate fire() divides by: its clock starts at 1 and gains 1.7 a
	 * tick (34 a second), a round each 1, so the 12th comes 6 ticks after the first; the 0.45 s from that tick: 15 ticks, 0.75 s. Paced at
	 * 12/34 + 0.45 = 0.80 s, the client fell 53 ms behind each volley: at no lag every volley after the first came unshown (2026-12-12).
	 */
	private static double junoVolleyTicks(HeroSyncPayload s) {
		double rate = rushRate(s), each = dev.overcraft.juno.JunoStats.VOLLEY_RATE / 20 * rate;
		double volley = Math.ceil((dev.overcraft.juno.JunoStats.VOLLEY - 1) / each) - 1;
		return (volley + 20 * dev.overcraft.juno.JunoStats.VOLLEY_RECOVERY / rate) * rate;
	}

	/** QuickMelee.CLIPS: the server plays one of them at random. */
	private static final List<String> MELEE_CLIPS = List.of("melee", "melee_2", "melee_3");
	/** Ours: a little over QuickMelee.COOLDOWN, so a press the server would still refuse isn't shown. */
	private static final long MELEE_NANOS = (long) ((dev.overcraft.hero.QuickMelee.COOLDOWN + 0.05) * 1e9);
	private static long meleeReadyAt;

	/**
	 * Quick Melee's swing at the press, as a shot's (QuickMelee.use: one of its three clips, and a hit's or a swing's sound by meleeHits). The
	 * server's clip, whichever it picks, and either sound are swallowed. The server's own stay for the
	 * heroes whose melee is something else (Torbjorn's hammer, Lifeweaver's seed; Brigitte's is her flail's swing, shown as one) or held back (Cassidy's Deadeye,
	 * Moira's Fade).
	 */
	private static void melee(long now, HeroSyncPayload s) {
		Minecraft mc = Minecraft.getInstance();
		LocalPlayer player = mc.player;
		boolean hammer = hero == Hero.TORBJORN && torbHammer(s);
		// his hammer's swing by melee starts during the swap too (HeroManager.act calls Torbjorn.startSwing with no swap test; only
		// held fire waits for it), once: shown only after the swap, the server's came unshown (the review of 0.3.164)
		boolean inSwap = hammer && now < torbSwapUntil && !torbSwapSwing;
		if (on && (hero == Hero.BRIGITTE || hammer && (s.mode() & dev.overcraft.torbjorn.Torbjorn.MODE_MOLTEN) == 0)
			&& player != null && mc.level != null && player.isAlive() && !ClientPotg.active() && (now + TICK_NANOS / 5 >= nextAt || inSwap)
			&& pending() == 0) {
			torbSwapSwing |= inSwap;
			// her quick melee is a swing of the flail (Brigitte.melee), his with the hammer out its swing (Torbjorn.startSwing), when one isn't
			// under way
			Shot shot = hero == Hero.BRIGITTE ? flail(player, s) : torbHammerSwing(s);
			lastGap = (long) (shot.ticks / rushRate(s) * TICK_NANOS);
			nextAt = now + lastGap;
			shown++;
			trace("shown melee " + shot.clip);
			SHOWN.add(new Shown(shot, true));
			play(mc, player, shot);
			return;
		}
		if (!on || hero == null || player == null || mc.level == null || !player.isAlive() || ClientPotg.active() || now < meleeReadyAt
			|| hero == Hero.BRIGITTE || hammer
			// Lifeweaver with Sow the Seed may throw the seed instead (Lifeweaver.sows: its cooldown and the Blossom in hand are
			// the server's), so his melee is shown only without that perk
			|| hero == Hero.LIFEWEAVER && s.majorPerk() == dev.overcraft.hero.Perk.index(dev.overcraft.hero.Perk.LIFEWEAVER_SOW_THE_SEED)
			|| hero == Hero.CASSIDY && (s.mode() & dev.overcraft.cassidy.Cassidy.MODE_DEADEYE) != 0
			|| hero == Hero.MOIRA && (s.mode() & dev.overcraft.moira.Moira.MODE_FADE) != 0) {
			return;
		}
		meleeReadyAt = now + MELEE_NANOS;
		String clip = MELEE_CLIPS.get(player.getRandom().nextInt(MELEE_CLIPS.size()));
		// the server's sound is the hit's or the swing's: the one it tests against what this screen drew, so the same test here
		String sound = meleeHits(mc, player) ? "melee.hit" : "melee.swing";
		List<String> also = new java.util.ArrayList<>(MELEE_CLIPS.stream().map(c -> "clip:" + c).toList());
		also.add("sound:melee.hit");
		also.add("sound:melee.swing");
		Shot shot = shot(clip, 0, List.of(sound), List.of(), List.of(), also.toArray(String[]::new));
		shown++;
		trace("shown " + clip);
		SHOWN.add(new Shown(shot, true));
		play(mc, player, shot);
	}

	/** QuickMelee.use's test on what this screen draws: a creature it may hurt whose box is in reach, within the swing's angle, in sight. */
	private static boolean meleeHits(Minecraft mc, LocalPlayer player) {
		float partial = mc.getDeltaTracker().getGameTimeDeltaPartialTick(true);
		Vec3 eye = player.getEyePosition(partial);
		Vec3 look = player.getViewVector(partial);
		double range = dev.overcraft.hero.QuickMelee.RANGE;
		double cosLimit = Math.cos(Math.toRadians(dev.overcraft.hero.QuickMelee.HALF_ANGLE));
		for (net.minecraft.world.entity.Entity e : mc.level.entitiesForRendering()) {
			if (!(e instanceof net.minecraft.world.entity.LivingEntity living) || living == player || !living.isAlive() || living.isSpectator()
				|| dev.overcraft.hero.Allies.wasAlly(player, living) || living.distanceToSqr(eye) > (range + 3) * (range + 3)) {
				continue;
			}
			net.minecraft.world.phys.AABB box = living.getBoundingBox().move(living.getPosition(partial).subtract(living.position()));
			Vec3 point = new Vec3(Math.clamp(eye.x, box.minX, box.maxX), Math.clamp(eye.y, box.minY, box.maxY), Math.clamp(eye.z, box.minZ, box.maxZ));
			double dist = point.distanceTo(eye);
			if (dist > range || dist > 0.3 && box.getCenter().subtract(eye).normalize().dot(look) < cosLimit) {
				continue;
			}
			if (mc.level.clip(new net.minecraft.world.level.ClipContext(eye, point, net.minecraft.world.level.ClipContext.Block.COLLIDER,
				net.minecraft.world.level.ClipContext.Fluid.NONE, player)).getType() == net.minecraft.world.phys.HitResult.Type.MISS) {
				return true;
			}
		}
		return false;
	}

	private static void expire(long now) {
		for (Iterator<Shown> it = SHOWN.iterator(); it.hasNext(); ) {
			Shown w = it.next();
			long wait = roundTrip == 0 ? 1_000_000_000L : roundTrip * 3 / 2 + LATE_NANOS;
			if (now - w.at > wait) {
				it.remove();
				if (!w.answered) {
					refused++;
					trace("refused");
					blockedUntil = Math.max(blockedUntil, now + CAST_NANOS);
				}
			}
		}
	}

	// ---- the server's copy ----

	/** A clip the server plays on this player: true when it was already shown. */
	public static boolean echoClip(int entityId, String clip) {
		LocalPlayer me = Minecraft.getInstance().player;
		if (me == null || entityId != me.getId()) {
			return false;
		}
		boolean echoed = echo("clip:" + clip);
		if (hero == Hero.ILLARI && clip.equals("fire")) {
			illariShotSeen = System.nanoTime();
		}
		// the alternations follow the server's own, counting the shots shown since this one
		if (hero == Hero.BRIGITTE && (clip.equals("swing") || clip.equals("swing_2"))) {
			flailBack = clip.equals("swing") ^ (pending() % 2 == 1);
		}
		if (hero == Hero.SIGMA && clip.startsWith("spheres_") && clip.length() == 9) {
			sigmaVolley = (clip.charAt(8) - '0' + 1 + pending()) % 3;
		}
		if (echoed) {
			return true;
		}
		trace("copy, not shown: " + clip);
		if (clip.equals("fire") || clip.equals("ads_fire") || clip.startsWith("throw_kunai") || clip.startsWith("throw_ofuda") || clip.equals("fire_blaster") || clip.equals("fire_thorn") || clip.equals("hammer_swing")
			|| hero == Hero.BRIGITTE && clip.startsWith("swing") || hero == Hero.SIGMA && clip.startsWith("spheres_")) {
			// it fires, and this hadn't seen it coming: whatever held the gun is over
			unshown++;
			trace("unshown " + clip);
			blockedUntil = 0;
			// the next a tick before the server's copy would come: with no margin, at no lag the two fell in the same tick, the copy
			// was handled first, and every shot after one unshown came unshown too (Jetpack Cat 3 shown, 15 unshown in 3 s, 2026-12-12)
			nextAt = Math.max(nextAt, System.nanoTime() + lastGap - roundTrip - TICK_NANOS);
		}
		return false;
	}

	public static boolean echoOwnSound(Identifier sound) {
		return echo("sound:" + sound.getPath());
	}

	/** A sound in the world: this player's own when it's at them. */
	public static boolean echoSound(Identifier sound, double x, double y, double z) {
		return !SHOWN.isEmpty() && sound.getNamespace().equals(Overcraft.MOD_ID) && near(x, y, z) && echo("sound:" + sound.getPath());
	}

	public static boolean echoEffect(EffectPayload e) {
		LocalPlayer me = Minecraft.getInstance().player;
		boolean echoed = !SHOWN.isEmpty() && me != null && (e.entity() == me.getId() || e.entity() < 0) && (e.entity() >= 0 || near(e.x(), e.y(), e.z())) && echo("fx:" + e.effect());
		if (me != null && e.entity() == me.getId() && hero == Hero.DVA && e.effect().equals("dva_fusion")) {
			// the cannon it fired from: the next is the other, counting the volleys shown since
			fusionSide = (e.variant() & 1) == 1 ^ (pending() % 2 == 1);
		}
		return echoed;
	}

	/** Shots shown whose copy hasn't come. */
	private static int pending() {
		int n = 0;
		for (Shown w : SHOWN) {
			n += w.answered ? 0 : 1;
		}
		return n;
	}

	private static boolean near(double x, double y, double z) {
		LocalPlayer me = Minecraft.getInstance().player;
		return me != null && me.getEyePosition().distanceToSqr(x, y, z) < 4 * 4;
	}

	private static boolean echo(String name) {
		for (Shown w : SHOWN) {
			if (w.left.remove(name)) {
				if (w.alts.contains(name)) {
					// the server sent this one of them: the rest won't come for this shot, and mustn't swallow the next one's
					String kind = name.substring(0, name.indexOf(':') + 1);
					w.left.removeIf(n -> n.startsWith(kind) && w.alts.contains(n));
				}
				if (!w.answered) {
					w.answered = true;
					answered++;
					trace("answered " + name);
					answered(System.nanoTime() - w.at, w.press);
				}
				return true;
			}
		}
		return false;
	}

	/**
	 * A shot's copy came {@code trip} after it was shown. For a press that's the ping (and the server's tick). Later shots of a held button are the server's to
	 * time: shown right, each is that same ping ahead of its copy, so one further ahead holds the next back and one less far ahead brings it on.
	 */
	private static void answered(long trip, boolean press) {
		lead += trip;
		if (press) {
			lastTrip = trip;
			roundTrip = roundTrip == 0 ? Math.min(trip, LONGEST_TRIP_NANOS) : roundTrip + (Math.min(trip, roundTrip + 2 * TICK_NANOS) - roundTrip) / 4;
			return;
		}
		long off = trip - roundTrip;
		if (Math.abs(off) > TICK_NANOS / 2) {
			nextAt += Math.clamp(off / 4, -lastGap / 4, lastGap / 2);
		}
	}

	/** Ours: the first shot's copy can wait a second while its art loads, and that isn't the ping. */
	private static final long LONGEST_TRIP_NANOS = 300_000_000L;

	// ---- the weapons ----

	private static final int P = HeroInputPayload.HELD_PRIMARY, S = HeroInputPayload.HELD_SECONDARY;

	private static Shot shot(String clip, double ticks, List<String> own, List<String> world, List<EffectPayload> effects, String... also) {
		Set<String> drops = new HashSet<>(Set.of(also));
		if (clip != null) {
			drops.add("clip:" + clip);
		}
		own.forEach(n -> drops.add("sound:" + n));
		world.forEach(n -> drops.add("sound:" + n));
		effects.forEach(e -> drops.add("fx:" + e.effect()));
		return new Shot(clip, ticks, own, world, effects, drops, Set.of(also));
	}

	/**
	 * What this hero's gun does now with these buttons, or null when it wouldn't fire, or might not. The rates and rounds are the kits' own
	 * constants; {@code waiting}: shots shown that the synced rounds don't know of yet.
	 */
	private static Shot shot(Minecraft mc, LocalPlayer me, HeroSyncPayload s, int held, boolean press, int waiting) {
		if (hero == null) {
			return null;
		}
		boolean left = (held & P) != 0, right = (held & S) != 0;
		int mode = s.mode();
		int ammo = s.primaryAmmo() - waiting;
		boolean loaded = ammo > 0 && s.primaryReload() < 0;
		switch (hero) {
			case CASSIDY -> {
				int no = dev.overcraft.cassidy.Cassidy.MODE_DEADEYE | dev.overcraft.cassidy.Cassidy.MODE_ROLL | dev.overcraft.cassidy.Cassidy.MODE_FIRING
					| dev.overcraft.cassidy.Cassidy.MODE_CASTING | dev.overcraft.cassidy.Cassidy.MODE_SILVER;
				// (the right button fans, or aims Silver Bullet: the server's)
				return !left || right || !loaded || (mode & no) != 0 ? null : shot("fire", 20 * dev.overcraft.cassidy.CassidyStats.PEACEKEEPER_INTERVAL,
					List.of("cassidy.peacekeeper.fire"), List.of(), List.of(line(mc, me, "cassidy_shot", dev.overcraft.cassidy.CassidyStats.MUZZLE_RIGHT,
						dev.overcraft.cassidy.CassidyStats.MUZZLE_UP, dev.overcraft.cassidy.CassidyStats.MUZZLE_AHEAD, 0)));
			}
			case ASHE -> {
				if (!left || !loaded || (mode & (dev.overcraft.ashe.Ashe.MODE_RELOAD | dev.overcraft.ashe.Ashe.MODE_CASTING)) != 0) {
					return null;
				}
				if (s.meter() >= 1 && right) {
					return shot("ads_fire", 20 * dev.overcraft.ashe.AsheStats.ADS_INTERVAL, List.of("ashe.viper.fire_ads"), List.of(),
						List.of(line(mc, me, "ashe_shot", dev.overcraft.ashe.AsheStats.MUZZLE_RIGHT, dev.overcraft.ashe.AsheStats.MUZZLE_UP, dev.overcraft.ashe.AsheStats.MUZZLE_AHEAD,
							dev.overcraft.ashe.Ashe.SHOT_SCOPED)));
				}
				// from the hip the bullet spreads: its line is the server's
				return s.meter() > 0 || right ? null : shot("fire", 20 * dev.overcraft.ashe.AsheStats.HIP_INTERVAL, List.of("ashe.viper.fire"), List.of(), List.of());
			}
			case WIDOWMAKER -> {
				if (!left || !loaded || (mode & (dev.overcraft.widowmaker.Widowmaker.MODE_RELOAD | dev.overcraft.widowmaker.Widowmaker.MODE_HOOK
					| dev.overcraft.widowmaker.Widowmaker.MODE_CASTING)) != 0) {
					return null;
				}
				if (s.meter() >= 1 && right) {
					float charge = s.secondaryReload();
					int variant = charge >= 1 ? dev.overcraft.widowmaker.Widowmaker.SHOT_FULL
						: charge >= dev.overcraft.widowmaker.WidowmakerStats.CHARGE_SOFT ? dev.overcraft.widowmaker.Widowmaker.SHOT_MID : dev.overcraft.widowmaker.Widowmaker.SHOT_SOFT;
					return shot("ads_fire", 20 * dev.overcraft.widowmaker.WidowmakerStats.SCOPED_RECOVERY,
						List.of(variant == dev.overcraft.widowmaker.Widowmaker.SHOT_FULL ? "widowmaker.kiss.fire_ads"
							: variant == dev.overcraft.widowmaker.Widowmaker.SHOT_MID ? "widowmaker.kiss.fire_ads_mid" : "widowmaker.kiss.fire_ads_low"), List.of(),
						List.of(line(mc, me, "widow_shot", dev.overcraft.widowmaker.WidowmakerStats.MUZZLE_RIGHT, dev.overcraft.widowmaker.WidowmakerStats.MUZZLE_UP,
							dev.overcraft.widowmaker.WidowmakerStats.MUZZLE_AHEAD, variant)),
						"sound:widowmaker.kiss.fire_ads", "sound:widowmaker.kiss.fire_ads_mid", "sound:widowmaker.kiss.fire_ads_low");
				}
				return s.meter() > 0 || right ? null : shot("fire", 20.0 / dev.overcraft.widowmaker.WidowmakerStats.HIP_RATE, List.of("widowmaker.kiss.fire"), List.of(), List.of());
			}
			case ANA -> {
				if (!left || !loaded || s.meter() > 0 && s.meter() < 1) {
					return null;
				}
				boolean scoped = s.meter() >= 1;
				EffectPayload muzzle = muzzle(mc, me, "ana_fire", dev.overcraft.ana.Ana.MUZZLE_RIGHT, dev.overcraft.ana.Ana.MUZZLE_UP, dev.overcraft.ana.Ana.MUZZLE_AHEAD);
				double ticks = 20 * dev.overcraft.ana.AnaStats.RIFLE_RECOVERY;
				return scoped ? shot("fire", ticks, List.of("ana.rifle.bolt", "ana.rifle.scoped.fire"), List.of("ana.rifle.scoped.shot"),
					List.of(muzzle, line(mc, me, "ana_tracer", dev.overcraft.ana.Ana.MUZZLE_RIGHT, dev.overcraft.ana.Ana.MUZZLE_UP, dev.overcraft.ana.Ana.MUZZLE_AHEAD, 0)))
					: shot("fire", ticks, List.of("ana.rifle.bolt", "ana.rifle.fire"), List.of("ana.rifle.dart.shot"), List.of(muzzle));
			}
			case TRACER -> {
				int rounds = s.primaryAmmo() - waiting * dev.overcraft.tracer.TracerStats.AMMO_PER_SHOT;
				return !left || rounds < dev.overcraft.tracer.TracerStats.AMMO_PER_SHOT || s.primaryReload() >= 0 || (mode & dev.overcraft.tracer.Tracer.MODE_RECALL) != 0 ? null
					: shot("fire", 20 / dev.overcraft.tracer.TracerStats.RATE, List.of(first ? "tracer.pistol.fire_first" : "tracer.pistol.fire"), List.of(), List.of(),
					"sound:tracer.pistol.fire_first", "sound:tracer.pistol.fire");
			}
			case SOMBRA -> {
				return !left || !loaded ? null : shot("fire", 20 / dev.overcraft.sombra.SombraStats.PISTOL_RATE, List.of("sombra.pistol.fire"), List.of("sombra.pistol.shot"),
					List.of(muzzle(mc, me, "sombra_fire", dev.overcraft.sombra.Sombra.MUZZLE_RIGHT, dev.overcraft.sombra.Sombra.MUZZLE_UP, dev.overcraft.sombra.Sombra.MUZZLE_AHEAD)));
			}
			case ILLARI -> {
				// (one at a time: the charge it fires is the server's)
				float charge = s.secondaryReload();
				// it charges by itself (Illari.rifle): the server judges this press a round trip after the charge seen here was sent, so it's
				// judged by what it will be then, less a tick to be sure
				double rate = rushRate(s), wait = dev.overcraft.illari.IllariStats.RECOVERY / rate;
				long now = System.nanoTime(), trip = lastTrip > 0 ? Math.min(roundTrip, lastTrip) : roundTrip;
				// a press is judged less a tick, to be sure of its 0.4 (Illari.fires); held, it fires the tick it's full, so a tick ahead:
				// a tick behind, at no lag each held shot came the tick after the server's copy, unshown (1 shown of 4 in 3 s, 2026-12-12)
				long lead = press ? -TICK_NANOS : TICK_NANOS;
				if (charge > 0 && charge < 1) {
					charge = (float) Math.min(1, charge + rate * Math.max(0, trip + lead) / 1e9 / dev.overcraft.illari.IllariStats.CHARGE_TIME);
				} else if (charge <= 0 && illariShotSeen != 0 && now - illariShotSeen < (long) (wait * 1e9) + 2 * TICK_NANOS) {
					// 0 as it's still in its 0.25 s wait after the last shot: from that shot's copy here to the server judging this press is a round
					// trip more than it's been here (Illari.rifle: the wait, then 0 to full in 0.575 s, both hurried by the attack rate)
					double since = (now - illariShotSeen + trip + lead) / 1e9;
					charge = (float) Math.max(0, Math.min(1, (rate * since - dev.overcraft.illari.IllariStats.RECOVERY) / dev.overcraft.illari.IllariStats.CHARGE_TIME));
				}
				if (!left || right || !loaded || waiting > 0 || s.ultActive() || (mode & (dev.overcraft.illari.Illari.MODE_BEAM | dev.overcraft.illari.Illari.MODE_FLIGHT)) != 0
					|| !dev.overcraft.illari.Illari.fires(press, true, charge)) {
					return null;
				}
				EffectPayload line = line(mc, me, "illari_shot", dev.overcraft.illari.IllariStats.MUZZLE_RIGHT, dev.overcraft.illari.IllariStats.MUZZLE_UP, dev.overcraft.illari.IllariStats.MUZZLE_AHEAD, 0);
				return shot("fire", 20 * dev.overcraft.illari.IllariStats.RECOVERY, List.of(charge >= 1 ? "illari.rifle.fire" : "illari.rifle.fire_uncharged"), List.of(), List.of(line),
					"sound:illari.rifle.fire", "sound:illari.rifle.fire_uncharged");
			}
			case SOJOURN -> {
				return !left || right || !loaded || ClientSojourn.locked() ? null : shot("fire", 20 / dev.overcraft.sojourn.SojournStats.RAILGUN_RATE,
					List.of(first ? "sojourn.railgun.fire_first" : "sojourn.railgun.fire"), List.of("sojourn.railgun.projectile"), List.of(),
					"sound:sojourn.railgun.fire_first", "sound:sojourn.railgun.fire");
			}
			case DVA -> {
				int form = mode & dev.overcraft.dva.Dva.FORM_BITS;
				if (form == dev.overcraft.dva.Dva.MECH) {
					// the Fusion Cannons (FusionCannons.tick): no ammo; not under Defense Matrix; Precision Fusion's rate and narrowing spread are the server's
					// nor when the right button is about to raise it: off cooldown with energy left (DefenseMatrix.tick)
					// and up for its least 0.5 s from a press, however short (DefenseMatrix.tick: MATRIX_MIN)
					boolean matrix = right && s.secondaryReload() < 0 && s.meter() > 0
						|| System.nanoTime() - dvaMatrixAt < (long) (dev.overcraft.dva.DvaStats.MATRIX_MIN * 1e9) + TICK_NANOS;
					if (!left || matrix || (mode & (dev.overcraft.dva.Dva.MODE_MATRIX | dev.overcraft.dva.Dva.MODE_PRECISION)) != 0) {
						return null;
					}
					fusionSide = !fusionSide;
					Vec3 eye = me.getEyePosition(mc.getDeltaTracker().getGameTimeDeltaPartialTick(true));
					return shot(null, 20 * dev.overcraft.dva.DvaStats.FUSION_INTERVAL, List.of(first ? "dva.fusion.fire_first" : "dva.fusion.fire"), List.of(),
						List.of(effect("dva_fusion", eye, me.getViewVector(mc.getDeltaTracker().getGameTimeDeltaPartialTick(true)), me.getId(),
							(int) Math.round(dev.overcraft.dva.DvaStats.FUSION_SPREAD * 100) * 2 + (fusionSide ? 1 : 0))),
						"sound:dva.fusion.fire_first", "sound:dva.fusion.fire");
				}
				return !left || !loaded || form != dev.overcraft.dva.Dva.PILOT ? null
					: shot("fire", 20 / dev.overcraft.dva.DvaStats.LIGHT_GUN_RATE, List.of(), List.of("dva.gun.fire"), List.of());
			}
			case KIRIKO -> {
				if (left && loaded) {
					return shot("throw_kunai", 20 * dev.overcraft.kiriko.KirikoStats.KUNAI_RECOVERY, List.of("kiriko.kunai.throw"), List.of(), List.of());
				}
				int each = dev.overcraft.kiriko.KirikoStats.OFUDA_PER_THROW;
				return !right || s.primaryReload() >= 0 || s.secondaryAmmo() - waiting * each < each ? null
					: shot("throw_ofuda", 20.0 / dev.overcraft.kiriko.KirikoStats.OFUDA_THROWS_PER_SECOND, List.of("kiriko.ofuda.throw"), List.of(), List.of());
			}
			case PHARAH -> {
				return !left || !loaded || (mode & dev.overcraft.pharah.Pharah.MODE_BARRAGE) != 0 ? null
					: shot("fire", 20 * dev.overcraft.pharah.PharahStats.RECOVERY, List.of("pharah.rocket.fire"), List.of(),
					List.of(muzzle(mc, me, "pharah_launch", dev.overcraft.pharah.PharahStats.MUZZLE_RIGHT, dev.overcraft.pharah.PharahStats.MUZZLE_UP, dev.overcraft.pharah.PharahStats.MUZZLE_AHEAD)));
			}
			case JUNKRAT -> {
				return !left || !loaded || (mode & dev.overcraft.junkrat.Junkrat.MODE_TIRE) != 0 ? null
					: shot("fire", 20 * dev.overcraft.junkrat.JunkratStats.FRAG_INTERVAL, List.of("junkrat.frag.fire"), List.of(),
					List.of(muzzle(mc, me, "jr_frag_launch", dev.overcraft.junkrat.JunkratStats.MUZZLE_RIGHT, dev.overcraft.junkrat.JunkratStats.MUZZLE_UP, dev.overcraft.junkrat.JunkratStats.MUZZLE_AHEAD)));
			}
			case TORBJORN -> {
				if (System.nanoTime() < torbSwapUntil || (mode & dev.overcraft.torbjorn.Torbjorn.MODE_MOLTEN) != 0) {
					return null;
				}
				if (torbHammer(s)) {
					// the hammer, a swing each 0.6 s held (Torbjorn.hammer), faster by his attack rate
					return left ? torbHammerSwing(s) : null;
				}
				if (s.primaryReload() >= 0) {
					return null;
				}
				double r = dev.overcraft.torbjorn.TorbjornStats.MUZZLE_RIGHT, u = dev.overcraft.torbjorn.TorbjornStats.MUZZLE_UP, a = dev.overcraft.torbjorn.TorbjornStats.MUZZLE_AHEAD;
				if (left && ammo > 0) {
					return shot("fire", 20 * dev.overcraft.torbjorn.TorbjornStats.RIVET_INTERVAL * torbOverload(s), List.of("torbjorn.rivet.fire"), List.of(), List.of(muzzle(mc, me, "torb_muzzle", r, u, a)));
				}
				int each = dev.overcraft.torbjorn.TorbjornStats.ALT_AMMO;
				return !right || s.primaryAmmo() - waiting * each < each ? null
					: shot("fire", 20 * dev.overcraft.torbjorn.TorbjornStats.ALT_INTERVAL * torbOverload(s), List.of("torbjorn.rivet.alt_fire"), List.of(), List.of(muzzle(mc, me, "torb_alt_muzzle", r, u, a)));
			}
			case JUNO -> {
				int each = dev.overcraft.juno.JunoStats.VOLLEY;
				return !left || s.primaryAmmo() - waiting * each <= 0 || s.primaryReload() >= 0 || (mode & dev.overcraft.juno.Juno.MODE_GLIDE) != 0 ? null
					: shot("fire", junoVolleyTicks(s), List.of("juno.mediblaster.volley"),
					List.of("juno.mediblaster.projectile"), List.of());
			}
			case LUCIO -> {
				int each = dev.overcraft.lucio.LucioStats.AMP_PER_VOLLEY;
				return !left || s.primaryAmmo() - waiting * each <= 0 || s.primaryReload() >= 0 ? null
					: shot("fire", 20 * dev.overcraft.lucio.LucioStats.AMP_VOLLEY_TIME, List.of("lucio.amp.fire"), List.of(), List.of());
			}
			case MOIRA -> {
				// Biotic Grasp's heal spray (Moira.grasp): it starts as the left button goes down, unless her right was held first (the beam), she's
				// fading, choosing or throwing an orb (the orb's press holds the gun here), in Coalescence, or her energy is out. Its start (the clip,
				// her own start sound) and its look show here; the loop she hears and the rounds stay the server's (a quick re-press would have the
				// last spray's stop end a loop started here).
				int busy = dev.overcraft.moira.Moira.MODE_CHOOSING | dev.overcraft.moira.Moira.MODE_FADE | dev.overcraft.moira.Moira.MODE_ULT;
				int no = busy | dev.overcraft.moira.Moira.MODE_BEAM | dev.overcraft.moira.Moira.MODE_EMPTIED;
				if (right && !left && (press || first) && (mode & (busy | dev.overcraft.moira.Moira.MODE_SPRAY)) == 0) {
					// her drain beam starts as the right button goes down, whatever it finds (Moira.beamTick): its start shows here, the
					// lock stays the server's (an enemy's place differs between her view and the server's, so a lock shown here would flicker)
					return shot("beam", 1, List.of("moira.beam.start"), List.of(), List.of());
				}
				return !left || !(press || first) || right || (mode & no) != 0 || s.meter() <= 0 ? null
					: shot("spray", 1, List.of("moira.grasp.spray_start"), List.of(), List.of());
			}
			case MERCY -> {
				int no = dev.overcraft.mercy.Mercy.FLAG_SWAP | dev.overcraft.mercy.Mercy.FLAG_RESURRECT | dev.overcraft.mercy.Mercy.FLAG_VALKYRIE_CAST;
				boolean rounds = ammo > 0 || (mode & dev.overcraft.mercy.Mercy.FLAG_VALKYRIE) != 0;
				return !left || !rounds || s.primaryReload() >= 0 || (mode & dev.overcraft.mercy.Mercy.FLAG_BLASTER) == 0 || (mode & no) != 0 ? null
					: shot("fire_blaster", 20 / dev.overcraft.mercy.MercyStats.BLASTER_RATE, List.of(), List.of("mercy.blaster.fire"), List.of());
			}
			case LIFEWEAVER -> {
				int each = dev.overcraft.lifeweaver.LifeweaverStats.THORN_AMMO_PER_VOLLEY;
				return !right || s.secondaryAmmo() - waiting * each < each || s.primaryReload() >= 0 || s.secondaryReload() >= 0
					|| (mode & dev.overcraft.lifeweaver.Lifeweaver.FLAG_THORNS) == 0 || (mode & dev.overcraft.lifeweaver.Lifeweaver.FLAG_SWAP) != 0 ? null
					: shot("fire_thorn", 20 / dev.overcraft.lifeweaver.LifeweaverStats.VOLLEYS_PER_SECOND,
					first ? List.of("lifeweaver.thorn.fire_start", "lifeweaver.thorn.fire") : List.of("lifeweaver.thorn.fire"), List.of("lifeweaver.thorn.shot"), List.of());
			}
			case BRIGITTE -> {
				// the Rocket Flail, a swing each 0.6 s held (Brigitte.startSwing): not with the barrier up or going up (her left button bashes then)
				if (!left || right || (mode & dev.overcraft.brigitte.Brigitte.MODE_BARRIER) != 0) {
					return null;
				}
				return flail(me, s);
			}
			case SIGMA -> {
				// Hyperspheres, a volley each 1.5 s held (Hyperspheres.tick: the second sphere 0.2 s on, then 1.3 s); his hands busy in Grasp,
				// Accretion's gather and Flux fire none (the barrier being sent out too: the server refuses those few)
				int busy = dev.overcraft.sigma.Sigma.MODE_GRASP | dev.overcraft.sigma.Sigma.MODE_GATHER | dev.overcraft.sigma.Sigma.MODE_FLUX_FLIGHT
					| dev.overcraft.sigma.Sigma.MODE_FLUX_RISE;
				// the right button held sends the barrier, for as long as it's held (SigmaBarrier.sending: no range limit)
				if (!left || right || (mode & busy) != 0) {
					return null;
				}
				String clip = "spheres_" + sigmaVolley;
				sigmaVolley = (sigmaVolley + 1) % 3;
				// (Kitsune Rush hurries the 1.3 s reload, not the 0.2 s between the spheres: fire() divides the whole by its rate)
				return shot(clip, 20 * (dev.overcraft.sigma.SigmaStats.VOLLEY_GAP * rushRate(s) + dev.overcraft.sigma.SigmaStats.VOLLEY_RELOAD), List.of("sigma.sphere.volley"), List.of(),
					List.of(effect("sigma_volley", me.getEyePosition(), me.getViewVector(1), me.getId(), 0)), "clip:spheres_0", "clip:spheres_1", "clip:spheres_2");
			}
			case JETPACK_CAT -> {
				return !left || !loaded || s.ultActive() ? null
					: shot("fire", 20 * dev.overcraft.jetpackcat.JetpackCatStats.VOLLEY_TIME, List.of("jetpack_cat.paw.fire"), List.of(), List.of());
			}
			default -> {
				return null;
			}
		}
	}

	// ---- where it leaves and where it ends ----

	/** The gun's muzzle, as the kits place it (fromEyes): from the eyes, right, up and ahead along the aim. */
	private static Vec3 from(Minecraft mc, LocalPlayer me, Vec3 eye, Vec3 look, double right, double up, double ahead) {
		Vec3 side = look.cross(new Vec3(0, 1, 0));
		side = side.lengthSqr() < 1.0E-6 ? new Vec3(1, 0, 0) : side.normalize();
		Vec3 at = eye.add(side.scale(right)).add(side.cross(look).normalize().scale(up)).add(look.scale(ahead));
		return mc.level.clip(new ClipContext(eye, at, ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, me)).getType() == HitResult.Type.MISS ? at : eye;
	}

	private static EffectPayload muzzle(Minecraft mc, LocalPlayer me, String effect, double right, double up, double ahead) {
		Vec3 eye = me.getEyePosition(mc.getDeltaTracker().getGameTimeDeltaPartialTick(true)), look = me.getViewVector(1);
		return effect(effect, from(mc, me, eye, look, right, up, ahead), look, me.getId(), 0);
	}

	/** A bullet's line to the first block or creature (not an ally: they let it through) on the aim, as the last frame drew them. */
	private static EffectPayload line(Minecraft mc, LocalPlayer me, String effect, double right, double up, double ahead, int variant) {
		Vec3 eye = me.getEyePosition(mc.getDeltaTracker().getGameTimeDeltaPartialTick(true)), look = me.getViewVector(1);
		Vec3 from = from(mc, me, eye, look, right, up, ahead);
		Vec3 stop = mc.level.clip(new ClipContext(eye, eye.add(look.scale(RANGE)), ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, me)).getLocation();
		stop = ClientShown.firstHit(mc, me, eye, stop);
		return effect(effect, from, stop.subtract(from), me.getId(), variant);
	}

	/** How far a line is drawn with nothing in its way (the kits' ranges are 70 to 300 m: ours, past what's drawn). */
	private static final double RANGE = 120;

	private static EffectPayload effect(String effect, Vec3 at, Vec3 dir, int entity, int variant) {
		return new EffectPayload(effect, at.x, at.y, at.z, (float) dir.x, (float) dir.y, (float) dir.z, entity, variant, false);
	}
}
