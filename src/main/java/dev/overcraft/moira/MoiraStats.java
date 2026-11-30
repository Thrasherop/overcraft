package dev.overcraft.moira;

/**
 * Moira's numbers (#187). Sources: the game data (D: build 154088, tools/reference/moira-map.md and its node-by-node reading
 * E:\Overwatch Archive\research\moira\work_kit\kit_moira.md: the value id or graph node), Blizzard's patch notes (BZ) and the Overwatch
 * wiki (W rev 412940): tools/reference/moira.md has every date. Her last number change is BZ 2026-10-06 (her torso's hit volume) and her
 * last ability change BZ 2026-06-16 (Biotic Orb), both before the data build or matching it, so the data's numbers are the live ones; 2026-11
 * has no line for her. No Workshop recording of her: her movement is the default mover's (D). Confidence: H read in the data and the
 * sources agree, M one link inferred, L a guess; ours where no source gives one.
 */
public final class MoiraStats {
	private MoiraStats() {
	}

	/** Support, Medic: 225 health, no armor or shields (D 0A15, 3E52 #3; W; BZ) H. */
	public static final int HEALTH = 225;

	/** Coalescence's cost: 2700 (D 0AF3 on 1C46 / 014C, M: no graph reads it; W 2700 after BZ 2026-01-08's -7 %) H/M. */
	public static final double ULT_COST = 2700;

	/** Perk XP: 2295 to the minor, 3445 more to the major (D 12BF / 12C0, 3E52 #74; W 2295 / 5740 in all) H. */
	public static final double PERK_MINOR_XP = 2295, PERK_MAJOR_XP = 2295 + 3445;

	/** Medic: her spray's healing (its hit and its heal over time) heals her for 40 % of it (D 01C7 #2566 -> #2576, 23D9; BZ 2026-03-10) H. */
	public static final double MEDIC_SELF_HEAL = 0.40;

	// ---- Biotic Grasp: the heal spray (0F76: the left button) ----
	/** Her biotic energy: 100 (D 0B35, #1157) H; W gives only percentages. */
	public static final double ENERGY = 100;
	/** The spray drains 12.5 a second (D 1026, #1243 / #287 every 0.2 s; W 12.5 %/s) H. */
	public static final double SPRAY_DRAIN = 12.5;
	/** Energy comes back at 2.4 a second (D 1B94, #204; W 2.4 %/s) H value, L its scaling factor v12194 (unread). */
	public static final double ENERGY_REGEN = 2.4;
	/** ... from 0.25 s after the spray stops (D 1DCB; W says 0.45, the data's kept) H/M. */
	public static final double ENERGY_REGEN_DELAY = 0.25;
	/** Emptied, the spray won't start again below 5 energy (D #196 / #200) H/M. */
	public static final double ENERGY_RESTART = 5;
	/** In Coalescence her energy comes back 3x as fast (D 1BDE, 0F76 #669; W +200 %) H. */
	public static final double ULT_ENERGY_REGEN = 3;
	/** The spray is projectiles: 20 a second (D 1BAE), 40 m/s (D 2AC1), out to 15 m (D 1BAD; W 15 m) H. */
	public static final double SPRAY_RATE = 20, SPRAY_SPEED = 40, SPRAY_RANGE = 15;
	/** Each 0.75 m round (D 2AC0 size 0.75, M as its radius), through everyone it meets (pierce 99, D), stopped by blocks and enemy barriers (W) H/M. */
	public static final double SPRAY_RADIUS = 0.75;
	/** 0.08 s from the press to the first (D #586; W 0.08 s startup) H. */
	public static final double SPRAY_STARTUP = 0.08;
	/** 4 a hit (D 1057 -> v420): 80 a second (W 80/s; BZ 2025-06-24 70 -> 80) H. */
	public static final double SPRAY_HEAL = 4;
	/** And per hit, after 0.2 s, 51 over 3 s on the ally: 17 a second, refreshed by each hit, not stacked (D 10E4 / 10E3, 10B3 #170; W 17/s for 3 s) H/M. */
	public static final double SPRAY_HOT = 51, SPRAY_HOT_TIME = 3, SPRAY_HOT_DELAY = 0.2;

	// ---- Biotic Grasp: the damage beam (0F76: the right button) ----
	/** 65 a second to the target (D 100F, #231; W 65/s) H; no headshot (W). */
	public static final double BEAM_DAMAGE = 65;
	/** It heals her 30 a second while it's on an enemy (D 1BAA, #393 / #587; W 30/s) H. */
	public static final double BEAM_SELF_HEAL = 30;
	/** It locks within 19.3 m (D 1B93 x scale, StateTrackTargets #618; W 20 m) H. */
	public static final double BEAM_RANGE = 19.3;
	/** On whatever crosses her aim within 0.7 m (D v12389 0.7, L its unit; W "soft lock-on with a 0.7 m radius") M. */
	public static final double BEAM_LOCK = 0.7;
	/** Kept while its box stays within this of her aim (ours, L: the data re-picks the nearest each check, M; 2 x the pick's width). */
	public static final double BEAM_KEEP = 1.4;
	/**
	 * Energy it gives back: 21.875 a second of damage dealt (W "21.875/s"; the data's 0B34 3.0 per damage event scaled by frame time,
	 * #210, its rate unread) L.
	 */
	public static final double BEAM_ENERGY = 21.875;
	/** Damage orb energy: a third of the beam's per damage (D 0B3A 1.0 against the beam's 0B34 3.0, #1123: the ratio, ours the rate) L. */
	public static final double ORB_ENERGY = BEAM_ENERGY / 3;

	// ---- Biotic Orb (10E4; orbs 1E60 heal / 1E61 damage) ----
	/** E, then 0.1 s before the left (heal) or the right (damage) button picks; the throw 0.4 s; E again cancels in 0.25 s (D #222 / #130 / #132, #223 / #224, #225) H. */
	public static final double ORB_CHOOSE = 0.1, ORB_THROW = 0.4, ORB_CANCEL = 0.25;
	/** It leaves her hand at 20 m/s (D 2AC2; W) H and lasts 7 s (D 1BC2, 10FF #605; W) H. */
	public static final double ORB_SPEED = 20, ORB_TIME = 7;
	/** With a target in reach it slows to x0.275, 5.5 m/s (D 0DCA / 0EBD, #532; W 5.5 m/s) H/M. */
	public static final double ORB_SLOW = 0.275;
	/**
	 * It bounces off blocks up to 99 times (D m_360294F0 99) H; keeping its speed (ours, L: the bounce block's m_EB9D57C8 0.5 / m_1DB42474 25
	 * have no named reader in her graphs and no other hero's map reads them; a damping of 0.5 would halve a 20 m/s orb to near nothing in
	 * three bounces, which the game's own tip 70A1, "very effective when it can bounce around in small rooms", doesn't fit: left unread).
	 */
	public static final int ORB_BOUNCES = 99;
	/** Its box, 0.3 m round (ours: no model, the effect's size). */
	public static final float ORB_SIZE = 0.3f;
	/** 8 s from the throw (D 1183, #106 set at #212, M; W 8 s) H/M. */
	public static final double ORB_COOLDOWN = 8;
	/** Heal: 75 a second to each ally in 5 m short of full, until 300 is given (D 1BC4 / 1BD9 / 1BC5, 1102 #86, #518; W; BZ 2026-06-16 65 -> 75) H. */
	public static final double ORB_HEAL = 75, ORB_HEAL_RADIUS = 5, ORB_HEAL_POOL = 300;
	/** Damage: 60 a second to each enemy in 4 m, until 250 is dealt (D 1BB9 / 1BDA / 1BBA, 1101 #86; W; BZ 2026-06-16 50 -> 60, 200 -> 250) H. */
	public static final double ORB_DAMAGE = 60, ORB_DAMAGE_RADIUS = 4, ORB_DAMAGE_POOL = 250;

	// ---- Fade (0F7C) ----
	/** 0.75 s (D 1033, #473; W 0.752 + 0.048 s recovery) H. */
	public static final double FADE_TIME = 0.75;
	/** +250 % speed: 19.25 m/s (D 1BB5, #115, M the field; W) H/M. */
	public static final double FADE_SPEED = 2.5;
	/** Jumps 6 m/s stronger: about 4 m (D 0DC6; W "+6 m/s, 4 m") H. */
	public static final double FADE_JUMP = 6;
	/** 6 s (D 1BB2 -> v70092, #106 / #316; W) H; counted from its end (ours: the data's start node unread, M). */
	public static final double FADE_COOLDOWN = 6;
	/** Phantom Step: +0.5 s, the jump x1.5, and Shift ends it from 0.3 s in (D 5164 #371 / #374, 0F7C #478 / #488; W) H. */
	public static final double PHANTOM_TIME = 0.5, PHANTOM_JUMP = 1.5, PHANTOM_CANCEL_AFTER = 0.3;

	// ---- Coalescence (1007) ----
	/** A 0.5 s cast (D #624), then 8 s (D 1BC8; W) H. */
	public static final double ULT_CAST = 0.5, ULT_TIME = 8;
	/** Its beam: 30 m (D 1BC9; W) H, 1.375 m round (W radius 1.375; D width field 4, L its unit) M. */
	public static final double ULT_RANGE = 30, ULT_RADIUS = 1.375;
	/** Allies 140 a second, enemies 85, her own 55 (D 116F / 116E / 1170, #202 / #205 / #196; W) H; through everything (D: every target in the beam; W pierces barriers) H/M. */
	public static final double ULT_HEAL = 140, ULT_DAMAGE = 85, ULT_SELF_HEAL = 55;
	/** She moves 40 % faster (D 1BCB, #182; W 7.7 m/s) H. */
	public static final double ULT_SPEED = 0.4;
	/**
	 * Destruction's Divide: in Coalescence the left button heals only, the right damages only, x1.3 (D 1007 #531 / #532, v65930 0.3; BZ
	 * 2026-02-10) H. Held, not toggled: #531 / #532 are StateLogicalButton states whose live output stacks the other side's flag to 0
	 * (StateStack #526 / #525: a stack lasts while its state does, so it lifts with the button) M; the perk's text says "toggled".
	 */
	public static final double DIVIDE = 0.3;
	/** Ethical Nourishment: the heal orb's first 30 on each ally at once (D 1102 #187; W) H. */
	// Reversal (D 10E4 #761): E again turns her orb back, once an orb (ours, L: the data's message chain past the gate isn't read)
	public static final double NOURISH = 30;

	/** Where her hands are from her eyes (m: right, up, ahead; ours, by her model: hp 000A Weapon_R / 000B Weapon_L). */
	public static final double HAND_RIGHT = 0.3, HAND_UP = -0.25, HAND_AHEAD = 0.45;
}
