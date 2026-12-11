package dev.overcraft.hero;

import net.minecraft.world.phys.AABB;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** How a slept, knocked down or stunned creature falls, lies and gets up (#203), off 224E's times. */
class HeldTest {
	@Test
	void aSleeperFallsLiesAndGetsUpInTheLastSecond() {
		Held h = Held.of(null, Holds.sleep(100, 200), 100);
		assertEquals(Held.FALLING, h.phase(110));
		assertEquals(123, h.down());
		assertEquals(Held.LYING, h.phase(150));
		assertEquals(Held.RISING, h.phase(181));
		assertEquals(180, h.rise());
		assertEquals(0, h.over(100));
		assertEquals(1, h.over(150));
		assertEquals(0, h.over(200), 1.0E-6);
	}

	@Test
	void aShortKnockDownFallsForHalfAndGetsUpForHalf() {
		Held h = Held.of(null, Holds.stun(0, 20, true, 1), 0);
		assertEquals(10, h.down());
		assertEquals(10, h.rise());
		assertEquals(Held.FALLING, h.phase(9));
		assertEquals(Held.RISING, h.phase(10));
	}

	@Test
	void aStunStaysOnItsFeet() {
		Held h = Held.of(null, Holds.stun(0, 12, false, 1), 0);
		assertEquals(Held.REELING, h.phase(5));
		assertEquals(0, h.over(5));
		assertNull(h.dead(5));
	}

	@Test
	void theDeadStayLying() {
		Held h = Held.of(null, Holds.sleep(0, 100), 0);
		Held dead = h.dead(50);
		assertNotNull(dead);
		assertEquals(Held.LYING, dead.phase(100000));
		assertNull(h.dead(90));
	}

	@Test
	void lyingOnItsBackItsHeadIsBehindAndItsMiddleOnItsSpot() {
		AABB zombie = new AABB(-0.3, 0, -0.3, 0.3, 1.95, 0.3), flat = Held.lain(zombie, Held.Way.BACK, 0.6, 1.95);
		assertEquals(-0.975, flat.minZ, 1.0E-6);
		assertEquals(0.975, flat.maxZ, 1.0E-6);
		AABB head = Held.lain(new AABB(-0.25, 1.5, -0.25, 0.25, 1.95, 0.25), Held.Way.BACK, 0.6, 1.95);
		assertTrue(head.maxZ < -0.5, head.toString());
	}
}
