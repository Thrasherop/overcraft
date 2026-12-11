package dev.overcraft.client;

import dev.overcraft.moira.Moira;
import dev.overcraft.moira.MoiraSounds;
import net.minecraft.client.Minecraft;
import net.minecraft.client.resources.sounds.EntityBoundSoundInstance;
import net.minecraft.client.resources.sounds.SoundInstance;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.LivingEntity;

import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;

/**
 * The loops the other Moiras are heard by, players and enemies alike: the spray, the beam and Coalescence, each on her, for as long as
 * her synced look (HeroManager.MOIRA_LOOK) says so. The server used to start them and stop them by name for everyone, so one Moira
 * letting go of her beam silenced every other's (two on one target: no sound in half the samples). Her own she hears from the server.
 */
final class MoiraLoops {
	/** Heard out to, m: what the server played them at (the spray and beam 30, Coalescence 60). */
	private enum Loop {
		SPRAY("grasp.spray_loop_3p", Moira.LOOK_SPRAY, 30), BEAM("beam.loop_3p", Moira.LOOK_BEAM, 30), ULT("ult.loop_3p", Moira.LOOK_ULT, 60);

		final String sound;
		final int flag;
		final float volume;

		Loop(String sound, int flag, double metres) {
			this.sound = sound;
			this.flag = flag;
			volume = (float) Math.max(1, metres / 16);
		}
	}

	/** Per Moira (entity id) and loop: what's playing. */
	private static final Map<Integer, SoundInstance[]> PLAYING = new HashMap<>();
	private static final Set<Integer> SEEN = new HashSet<>();

	private MoiraLoops() {
	}

	/** Each client tick, for each Moira: {@code look} 0 when she isn't one, or is dead. */
	static void follow(Minecraft mc, LivingEntity moira, int look) {
		if (moira == mc.player) {
			return;
		}
		SoundInstance[] hers = PLAYING.get(moira.getId());
		if (hers == null && (look & (Moira.LOOK_SPRAY | Moira.LOOK_BEAM | Moira.LOOK_ULT)) == 0) {
			return;
		}
		if (hers == null) {
			PLAYING.put(moira.getId(), hers = new SoundInstance[Loop.values().length]);
		}
		SEEN.add(moira.getId());
		for (Loop loop : Loop.values()) {
			SoundInstance playing = hers[loop.ordinal()];
			if ((look & loop.flag) == 0) {
				if (playing != null) {
					mc.getSoundManager().stop(playing);
					hers[loop.ordinal()] = null;
				}
			} else if (playing == null || !mc.getSoundManager().isActive(playing)) {
				hers[loop.ordinal()] = start(mc, moira, loop);
			}
		}
	}

	/** After every Moira's follow: the loops of those who are gone stop. */
	static void sweep(Minecraft mc) {
		PLAYING.entrySet().removeIf(e -> {
			if (SEEN.contains(e.getKey())) {
				return false;
			}
			stop(mc, e.getValue());
			return true;
		});
		SEEN.clear();
	}

	static void clear(Minecraft mc) {
		PLAYING.values().forEach(hers -> stop(mc, hers));
		PLAYING.clear();
	}

	private static void stop(Minecraft mc, SoundInstance[] hers) {
		for (SoundInstance sound : hers) {
			if (sound != null) {
				mc.getSoundManager().stop(sound);
			}
		}
	}

	/** Null without the local pack (the jar's stand-in events are empty). */
	private static SoundInstance start(Minecraft mc, LivingEntity moira, Loop loop) {
		SoundEvent event = MoiraSounds.of(loop.sound);
		var registered = event == null ? null : mc.getSoundManager().getSoundEvent(event.location());
		if (registered == null || registered.getSound(SoundInstance.createUnseededRandom()) == null) {
			return null;
		}
		SoundInstance sound = new EntityBoundSoundInstance(event, SoundSource.PLAYERS, loop.volume, 1, moira, moira.getRandom().nextLong());
		mc.getSoundManager().play(sound);
		return sound;
	}
}
