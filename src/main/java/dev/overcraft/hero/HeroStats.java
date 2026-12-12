package dev.overcraft.hero;

import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.stats.StatFormatter;
import net.minecraft.stats.Stats;

import java.util.EnumMap;
import java.util.Map;

/**
 * Time played as each hero, as Minecraft's own statistics (#208, the owner): "Time as Kiriko" (her picked, in either mode)
 * and "Time in Hero Mode as Kiriko", plus "Time in Hero Mode" for all of them. They count in ticks like Minecraft's play
 * time (ServerPlayer.doTick awards Stats.PLAY_TIME each tick), are kept in the world's stats file with the rest, and show on
 * Minecraft's Statistics screen, General tab, as hours, minutes and seconds.
 */
public final class HeroStats {
	private static final Map<Hero, Identifier> AS = new EnumMap<>(Hero.class);
	private static final Map<Hero, Identifier> IN_HERO_MODE = new EnumMap<>(Hero.class);
	private static Identifier heroMode;

	private HeroStats() {
	}

	/** Registers the statistics (while the registries are open: the mod's init). */
	public static void init() {
		heroMode = register("time_in_hero_mode");
		for (Hero hero : Hero.values()) {
			if (hero.playable) {
				AS.put(hero, register("time_as_" + hero.id));
				IN_HERO_MODE.put(hero, register("time_in_hero_mode_as_" + hero.id));
			}
		}
	}

	private static Identifier register(String name) {
		Identifier id = dev.overcraft.Overcraft.id(name);
		Registry.register(BuiltInRegistries.CUSTOM_STAT, id, id);
		Stats.CUSTOM.get(id, StatFormatter.TIME);
		return id;
	}

	/** A tick played as {@code hero} (HeroManager.tick, every player with a hero picked). */
	public static void tick(ServerPlayer player, Hero hero, boolean inHeroMode) {
		Identifier as = AS.get(hero);
		if (as == null) {
			return;
		}
		player.awardStat(as);
		if (inHeroMode) {
			player.awardStat(IN_HERO_MODE.get(hero));
			player.awardStat(heroMode);
		}
	}
}
