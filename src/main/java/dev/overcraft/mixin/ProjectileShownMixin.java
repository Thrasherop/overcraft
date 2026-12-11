package dev.overcraft.mixin;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import dev.overcraft.entity.OwProjectile;
import dev.overcraft.hero.Shown;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.Entity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

/** A player's projectile flies among the creatures as that player sees them (#194: Shown.flying). */
@Mixin(ServerLevel.class)
public abstract class ProjectileShownMixin {
	@WrapOperation(method = "tickNonPassenger", at = @At(value = "INVOKE", target = "Lnet/minecraft/world/entity/Entity;tick()V"))
	private void overcraft$shown(Entity entity, Operation<Void> tick) {
		if (entity instanceof OwProjectile projectile) {
			Shown.flying(projectile, () -> tick.call(entity));
		} else {
			tick.call(entity);
		}
	}
}
