package dev.overcraft.mixin.diag;

import dev.overcraft.diag.ServerDiag;
import java.util.function.BooleanSupplier;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.Entity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Each dimension's tick, and each entity's in it, by type, for the diagnostics (ServerDiag). Two clock reads an entity. */
@Mixin(ServerLevel.class)
public abstract class ServerLevelDiagMixin {
	@Inject(method = "tick", at = @At("HEAD"))
	private void overcraft$levelBegin(BooleanSupplier haveTime, CallbackInfo ci) {
		ServerDiag.levelBegin();
	}

	@Inject(method = "tick", at = @At("RETURN"))
	private void overcraft$levelEnd(BooleanSupplier haveTime, CallbackInfo ci) {
		ServerDiag.levelEnd((ServerLevel) (Object) this);
	}

	@Inject(method = "tickNonPassenger", at = @At("HEAD"))
	private void overcraft$entityBegin(Entity entity, CallbackInfo ci) {
		ServerDiag.entityBegin();
	}

	@Inject(method = "tickNonPassenger", at = @At("RETURN"))
	private void overcraft$entityEnd(Entity entity, CallbackInfo ci) {
		ServerDiag.entityEnd(entity);
	}
}
