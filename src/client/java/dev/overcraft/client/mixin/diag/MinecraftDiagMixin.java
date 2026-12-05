package dev.overcraft.client.mixin.diag;

import dev.overcraft.client.diag.ClientDiag;
import net.minecraft.client.Minecraft;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Each frame's clock for the diagnostics (ClientDiag): Minecraft.runTick is one frame, its game ticks and its drawing. */
@Mixin(Minecraft.class)
public abstract class MinecraftDiagMixin {
	@Inject(method = "runTick", at = @At("HEAD"))
	private void overcraft$frameBegin(boolean advanceGameTime, CallbackInfo ci) {
		ClientDiag.frameBegin();
	}

	@Inject(method = "runTick", at = @At("RETURN"))
	private void overcraft$frameEnd(boolean advanceGameTime, CallbackInfo ci) {
		ClientDiag.frameEnd();
	}
}
