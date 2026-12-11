package dev.overcraft.diag;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

class BugLogTest {
	@Test
	void takesOutTheAccountNameAndAddresses() {
		assertEquals("at C:\\Users\\<user>\\AppData\\x.txt", BugLog.redact("at C:\\Users\\Some Name\\AppData\\x.txt"));
		assertEquals("at C:/Users/<user>/.minecraft", BugLog.redact("at C:/Users/name/.minecraft"));
		assertEquals("in /home/<user>/mc and /Users/<user>", BugLog.redact("in /home/name/mc and /Users/name"));
		assertEquals("Connecting to <ip>:25565, <ip>", BugLog.redact("Connecting to 203.0.113.7:25565, 2001:db8:0:0:1:2:3:4"));
	}

	@Test
	void leavesTimesVersionsAndPlaces() {
		String line = "2026-12-10 15:08:20.123 [C] mod 0.3.142 fabric-api 0.165.0+26.3 java 25.0.1.1 on 127.0.0.1:25599 at 6 -60 2, 12.50 -60.00 3.25";
		assertEquals(line, BugLog.redact(line));
	}

	@Test
	void unpacksNoMoreThanTheCeiling() throws Exception {
		assertEquals("héllo", BugLog.unpack(BugLog.pack("héllo"), 100));
		// a megabyte of one letter packs to about a kilobyte
		String out = BugLog.unpack(BugLog.pack("a".repeat(1_000_000)), 1000);
		assertTrue(out.startsWith("a".repeat(1000) + "\n(cut off"));
		assertTrue(out.length() < 1100);
	}
}
