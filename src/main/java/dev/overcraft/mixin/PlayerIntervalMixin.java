package dev.overcraft.mixin;

import dev.overcraft.diag.ServerDiag;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EntityTypes;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * Players' places are sent every tick, not every second one as Minecraft's are (EntityTypes.PLAYER, updateInterval(2)): an enemy is
 * drawn 50 ms nearer where the server has them (measured: 130 to 80 ms, techniques/minecraft/pvp_latency.md, #194 idea 6), so
 * dodging and tracking a moving player feel closer to Overwatch's. About 13 KB/s more for a whole server of ten. Read when a player
 * starts being tracked (ChunkMap.addEntity). "pvp interval 2" (dev) puts Minecraft's back, for comparisons.
 */
@Mixin(EntityType.class)
public abstract class PlayerIntervalMixin {
	/** Ticks between two of a player's place updates. */
	private static final int PLAYER_INTERVAL = 1;

	@Inject(method = "updateInterval", at = @At("HEAD"), cancellable = true)
	private void overcraft$playerInterval(CallbackInfoReturnable<Integer> cir) {
		if ((Object) this == EntityTypes.PLAYER) {
			cir.setReturnValue(ServerDiag.devPlayerInterval > 0 ? ServerDiag.devPlayerInterval : PLAYER_INTERVAL);
		}
	}
}
