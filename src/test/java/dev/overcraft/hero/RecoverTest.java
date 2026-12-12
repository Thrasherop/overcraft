package dev.overcraft.hero;

import static org.junit.jupiter.api.Assertions.assertEquals;

import org.junit.jupiter.api.Test;

/**
 * A gun's wait between shots (Combat.recover, #211): the fraction a tick overshoots is kept, so Kitsune Rush's +50 % reaches a rate the
 * 20 ticks don't divide. What it does in the game: techniques/minecraft/minecraft_26.md (fire rates).
 */
class RecoverTest {
	/** Shots in {@code ticks} ticks with the button held: a wait of {@code interval} ticks counted down at {@code rate}, as the guns do. */
	private static int shots(double interval, double rate, int ticks, boolean loop) {
		double wait = 0;
		int shots = 0;
		for (int t = 0; t < ticks; t++) {
			wait = Combat.recover(wait, rate);
			if (wait <= 0) {
				do {
					shots++;
					wait += interval;
				} while (loop && wait <= 0);
			}
		}
		return shots;
	}

	@Test
	void widowmakersHipFireGainsHalfInRush() {
		// 10 a second (2 ticks): 20 in 2 s; in Rush 30, where the clamp at 0 left it at 20
		assertEquals(20, shots(2, 1, 40, false));
		assertEquals(30, shots(2, 1.5, 40, false), 1); // (±1: where the window ends against the schedule)
	}

	@Test
	void aOneTickGunNeedsItsLoopOverTwentyASecond() {
		// Sombra's 20 a second: 30 in Rush only with more than one shot a tick (Sombra.tick, Tracer.pistols)
		assertEquals(20, shots(1, 1, 20, true));
		assertEquals(30, shots(1, 1.5, 20, true), 1);
		assertEquals(20, shots(1, 1.5, 20, false));
	}

	@Test
	void aWholeRateIsUnchanged() {
		// Cassidy's 10 ticks at the rate of 1: a shot every 10 ticks, as before the carry
		assertEquals(4, shots(10, 1, 40, false));
	}

	@Test
	void anIdleWaitBanksNothing() {
		// left at 0 while nothing fires, it doesn't go on below it: the next press can't fire two at once
		double wait = 0;
		for (int t = 0; t < 100; t++) {
			wait = Combat.recover(wait, 1.5);
		}
		assertEquals(0, wait, 1.0E-9);
		// and below 0 only by what the one tick overshot
		assertEquals(-1, Combat.recover(0.5, 1.5), 1.0E-9);
	}
}
