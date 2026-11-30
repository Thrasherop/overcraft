package dev.overcraft;

import dev.overcraft.moira.Moira;
import dev.overcraft.moira.MoiraStats;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;

/** Moira's numbers (MoiraStats) through her kit's math. */
class MoiraMathTest {
	@Test
	void sprayHealsEightyASecondAndSeventeenAfter() {
		// 20 rounds a second at 4 (D 1BAE / 1057; W 80/s), then 51 over 3 s (D 10E4 / 10E3; W 17/s)
		assertEquals(80, MoiraStats.SPRAY_RATE * MoiraStats.SPRAY_HEAL, 1e-9);
		assertEquals(17, MoiraStats.SPRAY_HOT / MoiraStats.SPRAY_HOT_TIME, 1e-9);
		// 8 s of spray from full (D 0B35 / 1026; W 12.5 %/s)
		assertEquals(8, MoiraStats.ENERGY / MoiraStats.SPRAY_DRAIN, 1e-9);
		// a round goes its 15 m in 0.375 s, 2 m a tick
		assertEquals(2, MoiraStats.SPRAY_SPEED / 20, 1e-9);
	}

	@Test
	void fadeMovesHerThreeAndAHalfTimesAndJumpsHigher() {
		// +250 %: 19.25 m/s (D 1BB5; W); +6 m/s, 9 with Phantom Step (D 0DC6, 5164 #374)
		assertEquals(19.25, 5.5 * Moira.fadeSpeedScale(Moira.LOOK_FADE), 1e-9);
		assertEquals(1, Moira.fadeSpeedScale(Moira.LOOK_SPRAY), 1e-9);
		assertEquals(6, Moira.fadeJump(Moira.LOOK_FADE), 1e-9);
		assertEquals(9, Moira.fadeJump(Moira.LOOK_FADE | Moira.LOOK_PHANTOM), 1e-9);
		assertEquals(0, Moira.fadeJump(Moira.LOOK_PHANTOM), 1e-9);
	}

	@Test
	void orbsRunOutOfTheirPools() {
		// a heal orb on one ally gives its 300 in 4 s; a damage orb its 250 in 4.17 s: both inside its 7 s (D 1BC4 / 1BC5, 1BB9 / 1BBA)
		assertEquals(4, MoiraStats.ORB_HEAL_POOL / MoiraStats.ORB_HEAL, 1e-9);
		assertEquals(250 / 60.0, MoiraStats.ORB_DAMAGE_POOL / MoiraStats.ORB_DAMAGE, 1e-9);
		// 5.5 m/s with a target (D x0.275)
		assertEquals(5.5, MoiraStats.ORB_SPEED * MoiraStats.ORB_SLOW, 1e-9);
	}

	@Test
	void coalescence() {
		// 8 s of 140 / 85 / 55: 1120 to an ally, 680 to an enemy; Destruction's Divide x1.3 (D 1BC8, 116F / 116E / 1170, v65930)
		assertEquals(1120, MoiraStats.ULT_HEAL * MoiraStats.ULT_TIME, 1e-9);
		assertEquals(680, MoiraStats.ULT_DAMAGE * MoiraStats.ULT_TIME, 1e-9);
		assertEquals(182, MoiraStats.ULT_HEAL * (1 + MoiraStats.DIVIDE), 1e-9);
		assertEquals(5740, MoiraStats.PERK_MAJOR_XP, 1e-9);
	}
}
