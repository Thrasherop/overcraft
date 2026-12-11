package dev.overcraft.mixin;

import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import com.llamalad7.mixinextras.sugar.Local;
import dev.overcraft.brigitte.Barrier;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.ExplosionDamageCalculator;
import net.minecraft.world.level.ServerExplosion;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import java.util.ArrayDeque;
import java.util.Deque;

/**
 * Explosions and Brigitte's barrier (dev.overcraft.brigitte.Barrier). Before the blast hurts anyone, each barrier in
 * front of it takes it once, by its own distance (Barrier.blast); while it hurts them, its centre, the explosion and who
 * set it off are known to Barrier, so a hit behind a barrier is 0 (a creeper's blast had been judged from the creeper's
 * eyes, #88). Nobody behind a barrier is pushed either, judged by where they are, not by whether they were hurt (a
 * breeze's wind charge hurts no one): Minecraft pushes from an explosion apart from its damage, so a creeper's blast the
 * barrier took whole still threw her 4 m back (found playing).
 */
@Mixin(ServerExplosion.class)
public abstract class ServerExplosionMixin {
	@Shadow
	@Final
	private Vec3 center;
	@Shadow
	@Final
	private float radius;
	@Shadow
	@Final
	private ServerLevel level;
	@Shadow
	@Final
	private @Nullable Entity source;
	@Shadow
	@Final
	private ExplosionDamageCalculator damageCalculator;

	/** The blast state of an explosion set off while another was being dealt (an end crystal's chain), put back after. */
	@Unique
	private static final Deque<Object[]> overcraft$outer = new ArrayDeque<>();

	@Inject(method = "hurtEntities", at = @At("HEAD"))
	private void overcraft$barrierBlast(CallbackInfo ci) {
		overcraft$outer.push(new Object[] {Barrier.blast, Barrier.blastKey, Barrier.blastCause});
		Entity cause = overcraft$cause();
		Barrier.blast = center;
		Barrier.blastKey = this;
		Barrier.blastCause = cause;
		// a wind charge's calculator hurts no one: its barrier takes nothing either
		boolean hurts = !level.players().isEmpty()
			&& damageCalculator.shouldDamageEntity((ServerExplosion) (Object) this, level.players().getFirst());
		Barrier.blast(level, center, radius, cause, hurts);
		// the barriers that are entities (Sigma's) take it the same way, by where they stand
		dev.overcraft.hero.Barriers.blast(level, center, radius, cause, hurts);
	}

	@Inject(method = "hurtEntities", at = @At("RETURN"))
	private void overcraft$barrierBlastEnd(CallbackInfo ci) {
		Object[] outer = overcraft$outer.isEmpty() ? new Object[3] : overcraft$outer.pop();
		Barrier.blast = (Vec3) outer[0];
		Barrier.blastKey = outer[1];
		Barrier.blastCause = (Entity) outer[2];
	}

	/** Who set it off: a creeper, a ghast's fireball's ghast, TNT's lighter. */
	@Unique
	private @Nullable Entity overcraft$cause() {
		if (source instanceof net.minecraft.world.entity.projectile.Projectile p && p.getOwner() != null) {
			return p.getOwner();
		}
		if (source instanceof net.minecraft.world.entity.item.PrimedTnt tnt) {
			return tnt.getOwner();
		}
		return source;
	}

	/** The push each one gets, wherever Minecraft sends it: a mob's own motion, or the client of the player who moves it (since 26.4, a ridden animal's rider's). */
	@ModifyExpressionValue(method = "hurtEntities", at = @At(value = "INVOKE", target = "Lnet/minecraft/world/phys/Vec3;scale(D)Lnet/minecraft/world/phys/Vec3;"))
	private Vec3 overcraft$barrierPush(Vec3 impulse, @Local Entity entity) {
		// a Stalwart tank (Sigma) is pushed 40% less (dev.overcraft.hero.Tank), half that again flying in his Gravitic Flux
		if (Barrier.blocksBlast(entity, center, overcraft$cause())) {
			return Vec3.ZERO;
		}
		Vec3 push = impulse.scale(dev.overcraft.hero.Tank.knockbackFactor(entity) * dev.overcraft.sigma.GraviticFlux.knockbackFactor(entity));
		double kept = overcraft$groundShare(entity);
		return new Vec3(push.x * kept, push.y, push.z * kept);
	}

	/**
	 * A blast that hurt a hero throws them along the ground at the speed Minecraft's own friction leaves after a tick. Through
	 * 26.3 the server's copy of their speed, a tick of that friction old, came right after the blast's and replaced it; 26.4
	 * sends it unslowed, and in hero mode, with almost no drag in the air, a creeper threw Cassidy 3.3 blocks, not 1.1 to 2.0
	 * (measured on both, #199). A blast that hurts no one (a wind charge) never had that second copy: it pushes in full.
	 */
	@Unique
	private static double overcraft$groundShare(Entity entity) {
		if (!entity.syncVelocity || !(entity instanceof net.minecraft.world.entity.player.Player player)
			|| !dev.overcraft.hero.HeroManager.controls(player)) {
			return 1;
		}
		// Minecraft's air drag, and a plain block's friction under their feet (LivingEntity.travelInAir)
		return player.onGround() ? 0.91 * 0.6 : 0.91;
	}
}
