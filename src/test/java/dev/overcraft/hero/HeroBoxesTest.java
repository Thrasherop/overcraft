package dev.overcraft.hero;

import com.google.gson.JsonArray;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import net.minecraft.world.phys.Vec3;
import org.junit.jupiter.api.Test;

import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** Every hero has a body for shots in every stance, the right way round (tools/hero_boxes.py, #194). */
class HeroBoxesTest {
	private static JsonObject table() {
		return JsonParser.parseReader(new InputStreamReader(HeroBoxesTest.class.getResourceAsStream("/overcraft/hero_boxes.json"), StandardCharsets.UTF_8)).getAsJsonObject();
	}

	@Test
	void everyHeroHasEveryStance() {
		JsonObject table = table();
		for (Hero hero : Hero.values()) {
			JsonObject stances = table.getAsJsonObject(hero.id);
			assertNotNull(stances, hero.id);
			for (String stance : List.of("stand", "ahead", "back", "left", "right", "air", "down")) {
				JsonObject shape = stances.getAsJsonObject(stance);
				assertNotNull(shape, hero.id + " " + stance);
				assertTrue(shape.getAsJsonArray("body").size() >= 3, hero.id + " " + stance);
				for (var b : shape.getAsJsonArray("body")) {
					JsonArray box = b.getAsJsonArray();
					for (int i = 0; i < 3; i++) {
						assertTrue(box.get(i).getAsDouble() < box.get(i + 3).getAsDouble(), hero.id + " " + stance + " " + box);
					}
				}
			}
		}
	}

	@Test
	void aRunnerLeansAhead() {
		// (the plain clips had Ana facing backwards)
		JsonArray head = table().getAsJsonObject("ana").getAsJsonObject("ahead").getAsJsonArray("head");
		assertTrue(head.get(2).getAsDouble() + head.get(5).getAsDouble() > 0.4, head.toString());
	}

	@Test
	void turnsAsMinecraftDoes() {
		// yaw 90 looks west (-x); the left hand is then south (+z)
		Vec3 ahead = HeroBoxes.turn(new Vec3(0, 0, 1), 90), left = HeroBoxes.turn(new Vec3(1, 0, 0), 90);
		assertEquals(-1, ahead.x, 1.0E-9);
		assertEquals(1, left.z, 1.0E-9);
	}
}
