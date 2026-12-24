package dev.overcraft.client.sound;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.JsonObject;
import dev.overcraft.Overcraft;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.client.Minecraft;
import net.minecraft.resources.Identifier;
import net.minecraft.sounds.SoundSource;

import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.HashMap;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

/**
 * How loud each Overcraft sound plays: the game data's balance times the player's Overcraft sound settings
 * (SoundEngineVolumeMixin applies it where Minecraft works out a sound's gain, after Minecraft's own sliders).
 * <p>
 * The balance (sound_balance.json, written by tools/sound_balance.py from the sound maps): the asset pack builds each
 * hero's sounds from the data's net gains plus one offset per family that brought the family's loudest layer to full
 * scale, so a family that is quiet in the data was pushed up as far as a loud one (Lúcio's songs 15 dB over his gun's
 * level, the songs others hear 31 dB). Each event's cut takes that back, in the game, so the pack players already have
 * needs no rebuild (owner, 2026-12-24: "balance all the audio volumes (e.g., lucio's music is far too loud) based on
 * the game data").
 * <p>
 * The settings (owner, same day: "add a sound setting screen that allows the player to change overcraft sounds"): the
 * Overwatch options screen's SOUND tab, also reached from Minecraft's Music &amp; Sounds screen; saved in
 * config/overcraft-sounds.json.
 */
public final class SoundVolumes {
	private static final Path FILE = FabricLoader.getInstance().getConfigDir().resolve("overcraft-sounds.json");
	private static final Gson GSON = new GsonBuilder().setPrettyPrinting().create();

	/** A slider: all of Overcraft's sounds, or one kind of them. */
	public enum Category {
		ALL, ABILITIES, MUSIC, VOICE, EMOTES;

		public String key() {
			return name().toLowerCase(java.util.Locale.ROOT);
		}

		/** Which kind an Overcraft sound event is, by its id. */
		static Category of(String path) {
			if (path.startsWith("music.") || path.startsWith("lucio.song.") || path.startsWith("lucio.crossfade.")) {
				return MUSIC;
			}
			if (path.startsWith("announcer.") || path.contains(".voice.") || path.contains(".voiceline.")) {
				return VOICE;
			}
			if (path.contains(".emote.")) {
				return EMOTES;
			}
			return ABILITIES;
		}
	}

	/** The saved values, percent (field names are the JSON keys). */
	public static final class Values {
		public int all = 100;
		public int abilities = 100;
		public int music = 100;
		public int voice = 100;
		public int emotes = 100;
	}

	private static Values values = new Values();
	/** The data balance: event path to a linear gain (absent: 1). */
	private static final Map<String, Float> BALANCE = new HashMap<>();
	/** Each event's whole factor (balance times sliders), until a slider changes. */
	private static final Map<Identifier, Float> FACTOR = new ConcurrentHashMap<>();

	private SoundVolumes() {
	}

	public static void load() {
		try (InputStream in = SoundVolumes.class.getResourceAsStream("/assets/overcraft/sound_balance.json")) {
			if (in != null) {
				JsonObject cuts = GSON.fromJson(new InputStreamReader(in, StandardCharsets.UTF_8), JsonObject.class).getAsJsonObject("cuts_db");
				cuts.entrySet().forEach(e -> BALANCE.put(e.getKey(), (float) Math.pow(10, e.getValue().getAsDouble() / 20)));
			}
		} catch (IOException | RuntimeException e) {
			Overcraft.LOG.warn("Couldn't read the sound balance: {}", e.toString());
		}
		if (Files.exists(FILE)) {
			try {
				Values read = GSON.fromJson(Files.readString(FILE), Values.class);
				if (read != null) {
					values = read;
				}
			} catch (IOException | RuntimeException e) {
				Overcraft.LOG.warn("Couldn't read {}: {}", FILE, e.toString());
			}
		}
		FACTOR.clear();
	}

	/** The gain to multiply an Overcraft sound's by (1 for anything else). */
	public static float factor(Identifier id) {
		if (!Overcraft.MOD_ID.equals(id.getNamespace())) {
			return 1;
		}
		return FACTOR.computeIfAbsent(id, i -> {
			String path = i.getPath();
			return BALANCE.getOrDefault(path, 1f) * get(Category.ALL) / 100f * get(Category.of(path)) / 100f;
		});
	}

	public static int get(Category category) {
		return switch (category) {
			case ALL -> values.all;
			case ABILITIES -> values.abilities;
			case MUSIC -> values.music;
			case VOICE -> values.voice;
			case EMOTES -> values.emotes;
		};
	}

	public static void set(Category category, int percent) {
		int v = Math.clamp(percent, 0, 100);
		switch (category) {
			case ALL -> values.all = v;
			case ABILITIES -> values.abilities = v;
			case MUSIC -> values.music = v;
			case VOICE -> values.voice = v;
			case EMOTES -> values.emotes = v;
		}
		changed();
	}

	public static void reset() {
		values = new Values();
		changed();
	}

	/** Saves, and sets the sounds already playing (Lúcio's song, a loop) to the new levels at once. */
	private static void changed() {
		FACTOR.clear();
		try {
			Files.writeString(FILE, GSON.toJson(values));
		} catch (IOException e) {
			Overcraft.LOG.warn("Couldn't save {}: {}", FILE, e.toString());
		}
		Minecraft.getInstance().getSoundManager().refreshCategoryVolume(SoundSource.MASTER);
	}
}
