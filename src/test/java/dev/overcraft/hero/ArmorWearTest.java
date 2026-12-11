package dev.overcraft.hero;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** Heroes' hits wear armour at Minecraft's own pace: at most once in the half second it leaves between two hits (#202). */
class ArmorWearTest {
	@Test
	void theFirstHitWears() {
		assertTrue(ArmorWear.due(Long.MIN_VALUE, 0));
		assertTrue(ArmorWear.due(Long.MIN_VALUE, -5));
	}

	@Test
	void oncePerGap() {
		assertFalse(ArmorWear.due(100, 100));
		assertFalse(ArmorWear.due(100, 109));
		assertTrue(ArmorWear.due(100, 110));
	}

	@Test
	void aBeamWearsTwiceASecond() {
		long last = Long.MIN_VALUE;
		int worn = 0;
		for (long now = 0; now < 200; now++) {
			if (ArmorWear.due(last, now)) {
				last = now;
				worn++;
			}
		}
		assertEquals(20, worn);
	}

	@Test
	void aClockSetBackDoesNotStopIt() {
		assertTrue(ArmorWear.due(1000, 5));
	}
}
