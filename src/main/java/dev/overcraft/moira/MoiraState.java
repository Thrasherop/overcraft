package dev.overcraft.moira;

import net.minecraft.resources.ResourceKey;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

/** Moira's kit state (dev.overcraft.moira.Moira), on the server. Times in ticks unless they say otherwise. */
public final class MoiraState {
	/** Biotic energy, 0..100. */
	public double energy = MoiraStats.ENERGY;
	/** Ticks before it comes back. */
	public int energyWait;
	/** Run dry: the spray waits for 5. */
	public boolean emptied;

	/** The spray: on, how long it has been held (ticks: its 0.08 s start), the share of a round owed (20 a second at 20 ticks). */
	public boolean spraying;
	public int sprayHeld;
	public double sprayOwed;
	/** Its rounds in flight. */
	public final List<Round> rounds = new ArrayList<>();

	/** The beam: on, and its target's id (-1 none). */
	public boolean beaming;
	public int beamTarget = -1;

	/** Biotic Orb: choosing (ticks since E, -1 not), a throw under way (ticks, -1 not) and which, a cancel (ticks, -1). */
	public int choosing = -1;
	public int throwing = -1;
	public boolean throwHeal;
	public int cancelling = -1;
	/** The orb out (its id), whether Reversal has turned it yet. */
	public @Nullable UUID orb;
	public boolean reversed;

	/** Fade: ticks in (-1 not), its length. */
	public int fade = -1;
	public int fadeTicks;

	/** Coalescence: ticks since the cast (-1 not). */
	public int ult = -1;

	/** Last tick's buttons, for presses. */
	public boolean leftWas, rightWas;
	public @Nullable ResourceKey<Level> level;

	/** One round of the spray: where it is, its way, how far it has gone, who it has healed. */
	public static final class Round {
		public Vec3 at;
		public final Vec3 dir;
		public double travelled;
		public final java.util.Set<Integer> hit = new java.util.HashSet<>();

		public Round(Vec3 at, Vec3 dir) {
			this.at = at;
			this.dir = dir;
		}
	}

	public void clear() {
		energy = MoiraStats.ENERGY;
		energyWait = 0;
		emptied = false;
		spraying = false;
		sprayHeld = 0;
		sprayOwed = 0;
		rounds.clear();
		beaming = false;
		beamTarget = -1;
		choosing = -1;
		throwing = -1;
		cancelling = -1;
		orb = null;
		reversed = false;
		fade = -1;
		ult = -1;
		leftWas = false;
		rightWas = false;
	}
}
