package dev.overcraft.mixin;

import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.goal.AvoidEntityGoal;
import net.minecraft.world.entity.monster.Creeper;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.level.Level;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * Creepers flee Jetpack Cat as they flee a cat or an ocelot (#206, the owner): Minecraft's own goal, with its numbers
 * (Creeper.registerGoals: within 6 blocks, at 1.0 walking and 1.2 when close), for a player playing her in hero mode and
 * for the enemy Jetpack Cat (JetpackCat.scaresCreepers).
 */
@Mixin(Creeper.class)
public abstract class CreeperMixin extends Monster {
	protected CreeperMixin(EntityType<? extends Monster> type, Level level) {
		super(type, level);
	}

	@Inject(method = "registerGoals", at = @At("TAIL"))
	private void overcraft$fleeJetpackCat(CallbackInfo ci) {
		this.goalSelector.addGoal(3, new AvoidEntityGoal<>(this, LivingEntity.class, dev.overcraft.jetpackcat.JetpackCat::scaresCreepers,
			6.0F, 1.0, 1.2, net.minecraft.world.entity.EntitySelector.NO_CREATIVE_OR_SPECTATOR::test));
	}
}
