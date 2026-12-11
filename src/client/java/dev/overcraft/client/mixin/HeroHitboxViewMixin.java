package dev.overcraft.client.mixin;

import dev.overcraft.hero.HeroBoxes;
import net.minecraft.client.renderer.debug.EntityHitboxDebugRenderer;
import net.minecraft.gizmos.Gizmos;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Minecraft's hitbox view (F3+B) shows a hero's body as shots see it too (#194, HeroBoxes): the body green, the head red. */
@Mixin(EntityHitboxDebugRenderer.class)
public abstract class HeroHitboxViewMixin {
	@Inject(method = "showHitboxes", at = @At("TAIL"))
	private void overcraft$hero(Entity entity, float partialTicks, boolean isServerEntity, CallbackInfo ci) {
		// in single player the server's own, the ones shots are tested on
		var server = net.minecraft.client.Minecraft.getInstance().getSingleplayerServer();
		var level = server == null ? null : server.getLevel(entity.level().dimension());
		Entity real = level == null ? null : level.getEntity(entity.getId());
		HeroBoxes.Shape shape = HeroBoxes.of(real == null ? entity : real);
		if (shape == null || !(entity instanceof LivingEntity living)) {
			return;
		}
		Vec3 at = entity.getPosition(partialTicks);
		float yaw = net.minecraft.util.Mth.rotLerp(partialTicks, living.yHeadRotO, living.yHeadRot);
		for (AABB box : shape.body()) {
			overcraft$box(box, at, yaw, 0xFF40FF60);
		}
		if (shape.head() != null) {
			overcraft$box(shape.head(), at, yaw, 0xFFFF4040);
		}
	}

	private static void overcraft$box(AABB b, Vec3 at, float yaw, int argb) {
		Vec3[] c = new Vec3[8];
		for (int i = 0; i < 8; i++) {
			c[i] = HeroBoxes.turn(new Vec3((i & 1) == 0 ? b.minX : b.maxX, (i & 2) == 0 ? b.minY : b.maxY, (i & 4) == 0 ? b.minZ : b.maxZ), yaw).add(at);
		}
		for (int i = 0; i < 8; i++) {
			for (int bit = 1; bit < 8; bit <<= 1) {
				if ((i & bit) == 0) {
					Gizmos.line(c[i], c[i | bit], argb);
				}
			}
		}
	}
}
