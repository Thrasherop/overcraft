package dev.overcraft.mixin.diag;

import dev.overcraft.diag.ServerDiag;
import net.minecraft.server.MinecraftServer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** The server tick's clock for the diagnostics (ServerDiag): the whole tick with its queued packets, and its autosaves. */
@Mixin(MinecraftServer.class)
public abstract class MinecraftServerDiagMixin {
	@Unique
	private long overcraft$saveStart;

	@Inject(method = "processPacketsAndTick", at = @At("HEAD"))
	private void overcraft$tickBegin(boolean sprinting, CallbackInfo ci) {
		ServerDiag.tickBegin();
	}

	@Inject(method = "processPacketsAndTick", at = @At("RETURN"))
	private void overcraft$tickEnd(boolean sprinting, CallbackInfo ci) {
		ServerDiag.tickEnd((MinecraftServer) (Object) this);
	}

	// after the queued packets, not at tickServer's head: an integrated server that's paused (a join's loading screen, the
	// pause menu) never calls MinecraftServer.tickServer, and its packets went unmeasured (found testing, 2026-12-05)
	@Inject(method = "processPacketsAndTick", at = @At(value = "INVOKE", target = "Lnet/minecraft/network/PacketProcessor;processQueuedPackets()V", shift = At.Shift.AFTER))
	private void overcraft$packetsDone(boolean sprinting, CallbackInfo ci) {
		ServerDiag.packetsDone();
	}

	@Inject(method = "pollTask", at = @At("HEAD"))
	private void overcraft$taskBegin(CallbackInfoReturnable<Boolean> cir) {
		ServerDiag.taskBegin();
	}

	@Inject(method = "pollTask", at = @At("RETURN"))
	private void overcraft$taskEnd(CallbackInfoReturnable<Boolean> cir) {
		ServerDiag.taskEnd();
	}

	@Inject(method = "autoSave", at = @At("HEAD"))
	private void overcraft$saveBegin(CallbackInfo ci) {
		overcraft$saveStart = System.nanoTime();
	}

	@Inject(method = "autoSave", at = @At("RETURN"))
	private void overcraft$saveEnd(CallbackInfo ci) {
		ServerDiag.autosave(System.nanoTime() - overcraft$saveStart);
	}
}
