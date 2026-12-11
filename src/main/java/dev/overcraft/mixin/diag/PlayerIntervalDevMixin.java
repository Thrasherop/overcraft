package dev.overcraft.mixin.diag;

import dev.overcraft.diag.ServerDiag;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EntityTypes;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** Dev only ("pvp interval 1"): players sent every tick instead of every second one, to measure what it saves. Off by default. */
@Mixin(EntityType.class)
public abstract class PlayerIntervalDevMixin {
	@Inject(method = "updateInterval", at = @At("HEAD"), cancellable = true)
	private void overcraft$devInterval(CallbackInfoReturnable<Integer> cir) {
		if (ServerDiag.devPlayerInterval > 0 && (Object) this == EntityTypes.PLAYER) {
			cir.setReturnValue(ServerDiag.devPlayerInterval);
		}
	}
}
