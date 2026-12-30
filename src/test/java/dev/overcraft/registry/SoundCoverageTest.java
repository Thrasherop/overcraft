package dev.overcraft.registry;

import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import net.minecraft.SharedConstants;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.server.Bootstrap;
import org.junit.jupiter.api.Test;

import java.lang.reflect.Field;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.TreeSet;
import java.util.stream.Stream;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Every sound event the mod registers has something behind it: a sound map (the asset pack is built from those) or an entry
 * in the jar's sounds.json. Five heroes' "Good job" had neither for two months, and were silent (0.3.179).
 */
class SoundCoverageTest {
	@Test
	void everyRegisteredSoundHasASource() throws Exception {
		SharedConstants.tryDetectVersion();
		// the registries only open once Minecraft says it has started, and its real start-up closes them to mods: just the flag
		Field started = Bootstrap.class.getDeclaredField("isBootstrapped");
		started.setAccessible(true);
		started.set(null, true);
		OcSounds.init();
		Set<String> registered = new TreeSet<>();
		BuiltInRegistries.SOUND_EVENT.keySet().stream().filter(id -> id.getNamespace().equals("overcraft"))
			.forEach(id -> registered.add(id.getPath()));
		assertTrue(registered.size() > 1000, "registered: " + registered.size());

		JsonObject jar = JsonParser.parseString(Files.readString(Path.of("src/main/resources/assets/overcraft/sounds.json")))
			.getAsJsonObject();
		Set<String> sources = new HashSet<>(jar.keySet());
		sources.add("lifeweaver.ult.freak"); // the owner's own recording (build_asset_pack.py FREAK_SOUNDS)
		List<Path> maps;
		try (Stream<Path> files = Files.list(Path.of("tools/soundmaps"))) {
			maps = files.filter(f -> f.toString().endsWith(".txt")).toList();
		}
		for (Path map : maps) {
			for (String line : Files.readAllLines(map)) {
				String text = line.strip();
				int eq = text.indexOf('=');
				if (eq > 0 && !text.startsWith("#") && !text.startsWith("$")) {
					sources.add(text.substring(text.startsWith("@") ? 1 : 0, eq).strip());
				}
			}
		}
		registered.removeAll(sources);
		assertEquals(Set.of(), registered, "registered, but in no sound map nor the jar's sounds.json: silent in game");
	}
}
