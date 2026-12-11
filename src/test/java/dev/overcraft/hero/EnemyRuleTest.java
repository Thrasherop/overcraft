package dev.overcraft.hero;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

/** The owner's rule (#190): what isn't explicitly friendly is an enemy, whether or not it's fighting. */
class EnemyRuleTest {
	@Test
	void aCalmMobIsAPlayersEnemy() {
		assertTrue(Allies.enemyRule(false, false, true, false));
	}

	@Test
	void anAllyIsNot() {
		assertFalse(Allies.enemyRule(true, false, true, true));
	}

	@Test
	void anArmorStandIsAThing() {
		assertFalse(Allies.enemyRule(false, true, true, false));
	}

	@Test
	void anEnemyHeroLeavesLivestockAlone() {
		assertFalse(Allies.enemyRule(false, false, false, false));
		assertTrue(Allies.enemyRule(false, false, false, true));
	}
}
