package dev.overcraft.client.model;

import org.junit.jupiter.api.Test;

import java.util.HashSet;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotEquals;

/** The coarser copies' grid: every cell its own key, and how coarse a crowd may be (#202). */
class HeroLodTest {
	@Test
	void mirroredCellsStayApart() {
		// as XORed primes both came to the same number: a left leg's corner welded to the right leg's
		long old = 7 * 73856093L ^ 20 * 19349663L ^ 5 * 83492791L;
		long oldMirrored = -7 * 73856093L ^ 20 * 19349663L ^ -5 * 83492791L;
		assertEquals(old, oldMirrored);
		assertNotEquals(HeroLod.cellKey(7, 20, 5, 14), HeroLod.cellKey(-7, 20, -5, 14));
	}

	@Test
	void everyCellItsOwnKey() {
		Set<Long> keys = new HashSet<>();
		int cells = 0;
		for (int x = -30; x <= 30; x++) {
			for (int y = -2; y <= 60; y++) {
				for (int z = -30; z <= 30; z++) {
					keys.add(HeroLod.cellKey(x, y, z, 14));
					cells++;
				}
			}
		}
		assertEquals(cells, keys.size());
	}

	@Test
	void aWeldKeepsMirroredTrianglesApart() {
		// two triangles at mirrored places (x, z) and (-x, -z): two triangles out, whole
		float[] pos = {0.105f, 0.3f, 0.075f, 0.2f, 0.3f, 0.075f, 0.105f, 0.5f, 0.075f, -0.105f, 0.3f, -0.075f, -0.2f, 0.3f, -0.075f, -0.105f, 0.5f, -0.075f};
		int n = 6;
		SkinnedModel.Piece piece = new SkinnedModel.Piece(pos, new float[n * 3], new float[n * 2], new int[n * 4], new float[n * 4],
			new int[]{0, 1, 2, 3, 4, 5, 0, 0, 1, 1, 1, 2}, 0, "", "");
		SkinnedModel.Piece out = HeroLod.weld(piece, 0.015f);
		assertEquals(6, out.vertexCount());
		assertEquals(6, out.indices().length);
	}

	@Test
	void twoHeroesAsAloneThenCoarserToFourPixels() {
		assertEquals(1, HeroLod.tolerance(0));
		assertEquals(1, HeroLod.tolerance(2));
		assertEquals(2.05f, HeroLod.tolerance(5), 1e-4);
		assertEquals(4, HeroLod.tolerance(30));
	}
}
