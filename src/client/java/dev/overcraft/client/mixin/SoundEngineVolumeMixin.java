package dev.overcraft.client.mixin;

import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import com.llamalad7.mixinextras.sugar.Local;
import dev.overcraft.client.sound.SoundVolumes;
import net.minecraft.client.resources.sounds.SoundInstance;
import net.minecraft.client.sounds.SoundEngine;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * Overcraft's sound levels (SoundVolumes: the data balance and the player's sliders), on top of the gain Minecraft
 * works out (its own sliders, and an instance volume clamped to 1: above 1 it only widens the range). Both places it is
 * worked out: when a sound starts, and for a playing one (ticking sounds, a slider moved).
 */
@Mixin(SoundEngine.class)
abstract class SoundEngineVolumeMixin {
	@ModifyExpressionValue(method = "play", at = @At(value = "INVOKE",
		target = "Lnet/minecraft/client/sounds/SoundEngine;calculateVolume(FLnet/minecraft/sounds/SoundSource;)F"))
	private float overcraft$startVolume(float volume, @Local(argsOnly = true) SoundInstance instance) {
		return volume * SoundVolumes.factor(instance.getIdentifier());
	}

	@Inject(method = "calculateVolume(Lnet/minecraft/client/resources/sounds/SoundInstance;)F", at = @At("RETURN"), cancellable = true)
	private void overcraft$playingVolume(SoundInstance instance, CallbackInfoReturnable<Float> cir) {
		float factor = SoundVolumes.factor(instance.getIdentifier());
		if (factor != 1) {
			cir.setReturnValue(cir.getReturnValueF() * factor);
		}
	}
}
