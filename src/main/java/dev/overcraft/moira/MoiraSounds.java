package dev.overcraft.moira;

import dev.overcraft.Overcraft;
import dev.overcraft.hero.HeroSounds;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;

/**
 * Moira's sounds the server plays (tools/soundmaps/moira_sfx.txt; registered by OcSounds.MOIRA_SOUNDS), as D.Va's: "own" in
 * the head of the player named, "_3p" at the source for everyone else, the rest once for everyone. A name the pack lacks is
 * silent, so the kit plays as it is while her sound map is built.
 */
public final class MoiraSounds {
	private MoiraSounds() {
	}

	/** Her sound "moira." + name, or null when it isn't registered. */
	public static @Nullable SoundEvent of(String name) {
		return BuiltInRegistries.SOUND_EVENT.getValue(Overcraft.id("moira." + name));
	}

	/** {@code name} in her head, {@code name}_3p at {@code at} for everyone else out to {@code metres}. */
	public static void split(ServerPlayer moira, String name, Vec3 at, double metres) {
		SoundEvent own = of(name), others = of(name + "_3p");
		if (own != null) {
			HeroSounds.toOwner(moira, own);
		}
		if (others != null) {
			HeroSounds.at(moira.level(), others, at, metres, moira);
		}
	}

	/** One copy for everyone at {@code at} (but {@code except}). */
	public static void at(ServerLevel level, String name, Vec3 at, double metres, Player... except) {
		SoundEvent sound = of(name);
		if (sound != null) {
			HeroSounds.at(level, sound, at, metres, except);
		}
	}

	/** One copy for everyone at {@code at} ('both' in the map). */
	public static void all(ServerLevel level, String name, Vec3 at, double metres) {
		at(level, name, at, metres);
	}

	/** Stops "moira." + {@code name} and its _3p copy for everyone in her world (her loops: the spray, the beam, the orb, Coalescence). */
	public static void stop(ServerPlayer moira, String name) {
		for (String n : new String[] {name, name + "_3p"}) {
			SoundEvent sound = of(n);
			if (sound == null) {
				continue;
			}
			for (ServerPlayer listener : moira.level().players()) {
				listener.connection.send(new net.minecraft.network.protocol.game.ClientboundStopSoundPacket(sound.location(),
					net.minecraft.sounds.SoundSource.PLAYERS));
			}
		}
	}

	/** In this player's head only. */
	public static void own(ServerPlayer player, String name) {
		SoundEvent sound = of(name);
		if (sound != null) {
			HeroSounds.toOwner(player, sound);
		}
	}
}
