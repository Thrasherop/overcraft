package dev.overcraft.mixin.diag;

import dev.overcraft.diag.ServerDiag;
import net.minecraft.server.MinecraftServer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * Dev only: an integrated server always allows flight, so Minecraft's "floating too long" kick never happens in single
 * player. /ocdiagtest noflight true (registered only with -Dovercraft.dev) makes it answer as a dedicated server with
 * allow-flight=false would, to reproduce #188. Off by default: nothing changes for players.
 */
@Mixin(MinecraftServer.class)
public abstract class AllowFlightDevMixin {
	@Inject(method = "allowFlight", at = @At("HEAD"), cancellable = true)
	private void overcraft$devNoFlight(CallbackInfoReturnable<Boolean> cir) {
		if (ServerDiag.devNoFlight) {
			cir.setReturnValue(false);
		}
	}
}
