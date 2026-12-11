package dev.overcraft.client;

import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.core.Holder;
import net.minecraft.sounds.SoundEvent;

/** An interface sound of ours: SimpleSoundInstance.forUI takes only holders since Minecraft 26.4. */
public final class UiSound {
	private UiSound() {
	}

	/** At the interface's own loudness (forUI's default). */
	public static SimpleSoundInstance of(SoundEvent sound, float pitch) {
		return of(sound, pitch, 0.25f);
	}

	public static SimpleSoundInstance of(SoundEvent sound, float pitch, float volume) {
		return SimpleSoundInstance.forUI(Holder.direct(sound), pitch, volume);
	}
}
