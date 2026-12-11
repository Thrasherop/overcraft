package dev.overcraft.mixin;

import dev.overcraft.hero.HeroHunger;
import net.minecraft.server.level.ServerPlayer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** A hero's running costs hunger, which Minecraft charges only to a sprinting player ({@link HeroHunger}). */
@Mixin(ServerPlayer.class)
public abstract class HeroHungerMixin {
	@Inject(method = "checkMovementStatistics", at = @At("HEAD"))
	private void overcraft$heroRunning(double dx, double dy, double dz, CallbackInfo ci) {
		HeroHunger.moved((ServerPlayer) (Object) this, dx, dz);
	}
}
