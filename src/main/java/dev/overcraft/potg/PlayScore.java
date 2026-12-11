package dev.overcraft.potg;

import dev.overcraft.Overcraft;
import dev.overcraft.Ow;
import dev.overcraft.hero.Allies;
import dev.overcraft.hero.Blow;
import dev.overcraft.hero.Combat;
import dev.overcraft.hero.Hero;
import dev.overcraft.hero.HeroManager;
import dev.overcraft.hero.HeroState;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.boss.enderdragon.EnderDragon;
import net.minecraft.world.entity.monster.Creeper;
import net.minecraft.world.entity.player.Player;
import org.jspecify.annotations.Nullable;

import java.util.HashMap;
import java.util.Locale;
import java.util.Map;
import java.util.UUID;

/**
 * Play of the Game's scoring (techniques/potg/design.md, "Scoring from what the mod knows"): the patent's method, US
 * 10,456,680 B2 (BZ H): each hero's events scored per category, a 12 s window (W H: the replay's length) slid over them
 * in 1 s steps; each window's category is the patent's pick (the highest, High Score falling to the others under a
 * threshold), and each player's 5 best windows are kept as their highlights (Highlights: owner, 2026-11-11, "the top 5
 * highlight scores from each player"), with their place in the player's recording (PotgRecorder). **Every weight here is
 * ours**: no public source gives Blizzard's. Only heroes in hero mode score (owner, 2026-11-11: Minecraft-mode kills
 * don't count), the whole run, in any dimension (owner, 2026-11-11: "Do the whole time").
 */
public final class PlayScore {
	private PlayScore() {
	}

	public enum Category {
		// the names as the game has them (D: strings C27F "High Score", 405D LIFESAVER, 38F4 SHARPSHOOTER, 362B SHUTDOWN)
		HIGH_SCORE("High Score"), LIFE_SAVER("Lifesaver"), SHARPSHOOTER("Sharpshooter"), SHUTDOWN("Shutdown");

		public final String title;

		Category(String title) {
			this.title = title;
		}
	}

	/** Seconds in a window: PotgValues (W: the 12 s replay). */
	public static final int WINDOW = PotgValues.WINDOW_SECONDS;
	static final double HIGH_SCORE_FLOOR = PotgValues.HIGH_SCORE_FLOOR;

	/** One hero's rows: this second's points and the last WINDOW seconds. */
	static final class Rows {
		final double[] now = new double[4];
		final double[][] seconds = new double[4][WINDOW];
		/** The dimension each of those seconds ended in. */
		final String[] where = new String[WINDOW];
		int head;
		String name = "";
		double lastUlt;
		/** The hero lastUlt was charged as: a hero change zeroes the charge, which isn't an ult (the POTG critique's 6). */
		dev.overcraft.hero.Hero lastHero;
		/** The server tick of a death whose kept window is taken again a second later. */
		int diedAt = -1;
	}

	private static final Map<UUID, Rows> ROWS = new HashMap<>();
	private static boolean open;
	private static long nanos;
	private static long ticks;
	private static long maxTickNanos;
	private static long tickNanos;

	/** Scoring runs while the tap is armed, until the dragon's death closes it ("Scoring stops", the note's timeline). */
	public static void open() {
		ROWS.clear();
		open = true;
		nanos = ticks = maxTickNanos = tickNanos = 0;
	}

	/** The fight is over: the second under way is counted (the dragon's kill is in it), and nothing more. */
	public static void close(MinecraftServer server) {
		if (open) {
			for (Map.Entry<UUID, Rows> e : ROWS.entrySet()) {
				step(server, e.getKey(), e.getValue());
			}
		}
		open = false;
	}

	public static void clear() {
		ROWS.clear();
		open = false;
	}

	private static @Nullable Rows rows(@Nullable Entity who) {
		return rows(who, true);
	}

	/** heroMode: the row only while the player is in hero mode (fights); false: any time a hero is picked (progression). */
	private static @Nullable Rows rows(@Nullable Entity who, boolean heroMode) {
		if (!open || !(who instanceof ServerPlayer player)) {
			return null;
		}
		if (HeroManager.hero(player) == null || heroMode && !HeroManager.heroMode(player)) {
			return null;
		}
		Rows r = ROWS.computeIfAbsent(player.getUUID(), k -> new Rows());
		r.name = player.getName().getString();
		return r;
	}

	/** Combat.deal: a hero's damage landed (Overwatch HP). */
	public static void damage(@Nullable Entity attacker, LivingEntity target, double dealt, Blow blow) {
		long t0 = System.nanoTime();
		Rows r = rows(attacker);
		// only those in the fight (Allies.threatens): an ally hurt with friendly fire on scores nothing (#172), nor does a cow (the owner, 2026-11-12)
		if (r != null && dealt > 0 && target != attacker && Allies.threatens((LivingEntity) attacker, target)) {
			r.now[Category.HIGH_SCORE.ordinal()] += dealt * PotgValues.DAMAGE_PER_HP;
			PlayerStats.damage((ServerPlayer) attacker, dealt);
			if (blow.crit()) {
				r.now[Category.SHARPSHOOTER.ordinal()] += dealt * (1 + attacker.distanceTo(target) / PotgValues.SHARP_METRES);
			}
		}
		tickNanos += System.nanoTime() - t0;
	}

	/**
	 * KillFeed.onDeath: a kill, with the hero who made it. A calm mob's (Allies.threatens) scores nothing, except a
	 * run's mob with its own bonus: an enderman killed before it turns on you is still the run's pearl (owner's values,
	 * 2026-11-11; seen in game: a one-blow enderman scored 0).
	 */
	public static void kill(@Nullable Entity killer, LivingEntity victim) {
		long t0 = System.nanoTime();
		Rows r = rows(killer);
		String type = net.minecraft.world.entity.EntityType.getKey(victim.getType()).toString();
		if (r != null && killer != victim && !Allies.wasAlly((LivingEntity) killer, victim)
			&& (Allies.threatens((LivingEntity) killer, victim) || PotgValues.KILL_BONUS.containsKey(type))) {
			double worth = killWorth(type, Ow.toOw(victim.getMaxHealth()));
			r.now[Category.HIGH_SCORE.ordinal()] += worth;
			logEvent(r, worth, "kill " + type);
			PlayerStats.kill((ServerPlayer) killer);
			if (dangerous(victim)) {
				r.now[Category.SHUTDOWN.ordinal()] += PotgValues.SHUTDOWN_KILL;
			}
		}
		tickNanos += System.nanoTime() - t0;
	}

	/** A kill's High Score: the victim's health in Overwatch HP, capped, and its type's bonus (PotgValues.KILL_BONUS). */
	static double killWorth(String typeId, double owHealth) {
		return Math.min(PotgValues.KILL_CAP, owHealth) + PotgValues.KILL_BONUS.getOrDefault(typeId, 0.0);
	}

	private static boolean dangerous(LivingEntity victim) {
		if (victim instanceof Creeper creeper) {
			return creeper.getSwellDir() > 0 || creeper.isIgnited();
		}
		return victim instanceof ServerPlayer p && HeroManager.state(p) instanceof HeroState s && s.ultActive > 0;
	}

	/**
	 * Entity.spawnAtLocation: a dying mob dropped an item; tagged when it's the drop PotgValues.PICKUP_FROM names, so
	 * only that pickup scores (an item a player drops or re-drops is a new, untagged entity).
	 */
	public static void dropped(Entity mob, net.minecraft.world.entity.item.ItemEntity drop) {
		if (mob instanceof net.minecraft.world.entity.LivingEntity living && living.isDeadOrDying()) {
			String id = net.minecraft.core.registries.BuiltInRegistries.ITEM.getKey(drop.getItem().getItem()).toString();
			String from = PotgValues.PICKUP_FROM.get(id);
			if (from != null && from.equals(net.minecraft.core.registries.BuiltInRegistries.ENTITY_TYPE.getKey(mob.getType()).toString())) {
				drop.addTag(PotgValues.DROP_TAG);
			}
		}
	}

	/** ItemEntity.playerTouch: a hero picked up {@code count} of a mob's drop; each worth what PotgValues.PICKUP says. */
	public static void pickup(Player hero, net.minecraft.world.entity.item.ItemEntity drop, net.minecraft.world.item.Item item, int count) {
		if (!drop.entityTags().contains(PotgValues.DROP_TAG)) {
			return;
		}
		String id = net.minecraft.core.registries.BuiltInRegistries.ITEM.getKey(item).toString();
		Double worth = PotgValues.PICKUP.get(id);
		Rows r = worth == null || count <= 0 ? null : rows(hero);
		if (r != null) {
			r.now[Category.HIGH_SCORE.ordinal()] += worth * count;
			logEvent(r, worth * count, "pickup " + count + " " + id);
		}
	}

	/**
	 * A progression event (PotgValues: a crystal, an eye, the portal, a first entry) by this player, to High Score. In either
	 * mode while a hero is picked: an eye of ender only goes in from Minecraft mode, since hero mode's interact no longer uses the
	 * held item (0.3.104), so the hero-mode-only rule left eyes scoring nothing (#172).
	 */
	public static void progress(@Nullable Entity who, double worth, String what) {
		Rows r = rows(who, false);
		if (r != null) {
			r.now[Category.HIGH_SCORE.ordinal()] += worth;
			logEvent(r, worth, what);
		}
	}

	/** Whether this player scores now (scoring open, a hero in hero mode). */
	public static boolean scores(@Nullable Entity who) {
		return open && who instanceof ServerPlayer player && HeroManager.hero(player) != null && HeroManager.heroMode(player);
	}

	/** One line per scored kill, pickup and progression event (not damage or healing: too many), to read a run back. */
	private static void logEvent(Rows r, double worth, String what) {
		Overcraft.LOG.info(String.format(Locale.ROOT, "[POTG] %s: +%.0f High Score (%s)", r.name, worth, what));
	}

	/** Combat.addFireForHealing: a hero healed someone (Overwatch HP). */
	public static void heal(Player hero, double healed) {
		long t0 = System.nanoTime();
		Rows r = rows(hero);
		if (r != null && healed > 0) {
			r.now[Category.LIFE_SAVER.ordinal()] += healed * PotgValues.HEAL_PER_HP;
			PlayerStats.healing((ServerPlayer) hero, healed);
		}
		tickNanos += System.nanoTime() - t0;
	}

	/**
	 * END_SERVER_TICK: an ult's start (the charge spent: the one place that sees every kit's, since the kits' own
	 * afterUlt calls take no player), and each second the window's step.
	 */
	public static void tick(MinecraftServer server) {
		if (!open) {
			return;
		}
		long t0 = System.nanoTime();
		for (ServerPlayer player : server.getPlayerList().getPlayers()) {
			Rows r = rows(player);
			HeroState s = HeroManager.state(player);
			if (r == null || s == null || s.hero == null) {
				continue;
			}
			double cost = Combat.ultCost(s);
			// D.Va's mech breaking keeps its charge for the next mech (Dva.eject: dvaMechUlt) and zeroes the pilot's: not an ult
			// (#172: it scored one, the cost dropping to the pilot's in the same tick). Self-Destruct spends it first: dvaMechUlt 0.
			boolean mechKept = s.hero == dev.overcraft.hero.Hero.DVA && s.dvaEjectedAt == player.level().getGameTime() && s.dvaMechUlt > 0;
			if (r.lastUlt >= cost && s.ultCharge < r.lastUlt - cost * 0.5 && r.lastHero == s.hero && !mechKept) {
				r.now[Category.HIGH_SCORE.ordinal()] += PotgValues.ULT_START * PotgValues.ULT_SHARE;
				Overcraft.LOG.info(String.format(Locale.ROOT, "[POTG] %s: +%.0f High Score (ult)", r.name, PotgValues.ULT_START * PotgValues.ULT_SHARE));
			}
			r.lastUlt = s.ultCharge;
			r.lastHero = s.hero;
		}
		for (Map.Entry<UUID, Rows> e : ROWS.entrySet()) {
			repinAfterDeath(server, e.getKey(), e.getValue());
		}
		if (server.getTickCount() % 20 == 0) {
			MobStats.flush(server);
			for (Map.Entry<UUID, Rows> e : ROWS.entrySet()) {
				step(server, e.getKey(), e.getValue());
			}
		}
		long d = System.nanoTime() - t0 + tickNanos;
		tickNanos = 0;
		nanos += d;
		ticks++;
		maxTickNanos = Math.max(maxTickNanos, d);
	}

	/**
	 * Whether this player scored anything in the last WINDOW seconds: a play may be going on, so their recorder doesn't roll
	 * its segment now (PotgRecorder; #170, the critique's 5: a window across a roll lost its start).
	 */
	public static boolean busy(UUID id) {
		Rows r = ROWS.get(id);
		if (!open || r == null) {
			return false;
		}
		for (int c = 0; c < 4; c++) {
			if (r.now[c] > 0 || windowSum(r.seconds[c]) > 0) {
				return true;
			}
		}
		return false;
	}

	private static void step(MinecraftServer server, UUID id, Rows r) {
		double[] sums = new double[4];
		for (int c = 0; c < 4; c++) {
			r.seconds[c][r.head] = r.now[c];
			r.now[c] = 0;
		}
		ServerPlayer player = server.getPlayerList().getPlayer(id);
		r.where[r.head] = player == null ? null : player.level().dimension().identifier().toString();
		r.head = (r.head + 1) % WINDOW;
		for (int c = 0; c < 4; c++) {
			sums[c] = windowSum(r.seconds[c]);
		}
		int c = pick(sums);
		if (c < 0 || player == null) {
			return;
		}
		Hero hero = HeroManager.hero(player);
		Highlights.Highlight kept = Highlights.offer(player, Category.values()[c], sums[c], hero == null ? "" : hero.id, place(r.where));
		if (kept != null) {
			Overcraft.LOG.info(String.format(Locale.ROOT, "[POTG] %s: highlight %s %.0f (%s)", r.name, kept.category, kept.score, kept.segment));
		}
	}

	/**
	 * Where a play happened: where most of its seconds were, since those are what the replay shows. Not where the player is as it's scored: a fight in
	 * the Overworld, then the portal, was listed as THE END (#205); nor where its best second was, as a first entry outscores most fights.
	 */
	static @Nullable String place(String[] where) {
		String best = null;
		int most = 0;
		for (String one : where) {
			int n = 0;
			for (String other : where) {
				n += one != null && one.equals(other) ? 1 : 0;
			}
			if (n > most) {
				most = n;
				best = one;
			}
		}
		return best;
	}

	/** How long after a best window a death still belongs to it, and how long after the death its pin is taken again (ours). */
	static final int DEATH_REACH = PotgValues.DEATH_REACH_TICKS;
	static final int DEATH_TAIL = PotgValues.DEATH_TAIL_TICKS;

	/**
	 * A hero died (AFTER_DEATH). A play that ended just before it is taken again a second after it, so the kept play shows
	 * the death, as Overwatch's often do; its first seconds give way. The copy is made from the ring as it is then: its
	 * keyframes from before the death are whole (a dead hero's are empty: step 1).
	 */
	public static void died(ServerPlayer player) {
		Rows r = ROWS.get(player.getUUID());
		if (r != null && open) {
			r.diedAt = player.level().getServer().getTickCount();
		}
	}

	private static void repinAfterDeath(MinecraftServer server, UUID id, Rows r) {
		int now = server.getTickCount();
		if (r.diedAt < 0 || now < r.diedAt + DEATH_TAIL) {
			return;
		}
		ServerPlayer player = server.getPlayerList().getPlayer(id);
		if (player != null) {
			Highlights.extend(player, DEATH_REACH + DEATH_TAIL);
		}
		r.diedAt = -1;
	}

	/** The sum of a category's seconds in the window. */
	static double windowSum(double[] seconds) {
		double s = 0;
		for (double v : seconds) {
			s += v;
		}
		return s;
	}

	/**
	 * Which category wins from the bests (the patent's rule): the highest, unless it's High Score under the floor and
	 * another scored. -1 when nothing scored.
	 */
	static int pick(double[] bests) {
		int top = -1;
		for (int c = 0; c < bests.length; c++) {
			if (bests[c] > 0 && (top < 0 || bests[c] > bests[top])) {
				top = c;
			}
		}
		if (top == Category.HIGH_SCORE.ordinal() && bests[top] < HIGH_SCORE_FLOOR) {
			int other = -1;
			for (int c = 0; c < bests.length; c++) {
				if (c != top && bests[c] > 0 && (other < 0 || bests[c] > bests[other])) {
					other = c;
				}
			}
			if (other >= 0) {
				return other;
			}
		}
		return top;
	}

	/** The play chosen: whose, which category, its score, the highlight (its place in a recording) and where. */
	public record Choice(String player, UUID owner, String hero, String category, double score, Highlights.Highlight highlight,
						 String table) {
	}

	/** The best highlight of anyone's made since {@code sinceMs} (owner: the POTG is the best across everyone). */
	public static @Nullable Choice choose(MinecraftServer server, long sinceMs) {
		Highlights.Highlight best = Highlights.best(server, sinceMs);
		if (best == null || Highlights.bestOwner == null) {
			return null;
		}
		return new Choice(best.player, Highlights.bestOwner, best.hero, best.category, best.score, best, Highlights.table(server));
	}

	public static String costReport() {
		return String.format(Locale.ROOT, "scoring ms/tick: mean %.4f max %.3f over %d ticks", ticks == 0 ? 0 : nanos / 1e6 / ticks,
			maxTickNanos / 1e6, ticks);
	}
}
