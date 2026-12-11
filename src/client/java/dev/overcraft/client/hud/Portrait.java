package dev.overcraft.client.hud;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.state.EntityRenderState;
import net.minecraft.client.renderer.entity.state.LivingEntityRenderState;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Pose;
import org.joml.Quaternionf;
import org.joml.Vector3f;

/**
 * An entity drawn on the screen, turned toward a point: Minecraft 26.3's InventoryScreen.extractEntityInInventoryFollowsMouse. 26.4's
 * (EntityPortraitWidget) turns only toward the real mouse, and centres the eyes instead of the middle, which our framing is measured from.
 */
public final class Portrait {
	private Portrait() {
	}

	public static void draw(GuiGraphicsExtractor graphics, int x0, int y0, int x1, int y1, int size, float offsetY, float towardX, float towardY, LivingEntity entity) {
		float xAngle = (float) Math.atan(((x0 + x1) / 2f - towardX) / 40);
		float yAngle = (float) Math.atan(((y0 + y1) / 2f - towardY) / 40);
		Quaternionf rotation = new Quaternionf().rotateZ((float) Math.PI);
		Quaternionf xRotation = new Quaternionf().rotateX((float) Math.toRadians(yAngle * 20));
		rotation.mul(xRotation);
		EntityRenderer<? super LivingEntity, ?> renderer = Minecraft.getInstance().getEntityRenderDispatcher().getRenderer(entity);
		EntityRenderState state = renderer.createRenderState(entity, 1);
		state.shadowPieces.clear();
		state.outlineColor = 0;
		if (state instanceof LivingEntityRenderState living) {
			living.bodyRot = 180 + xAngle * 20;
			living.yRot = xAngle * 20;
			living.xRot = living.pose == Pose.FALL_FLYING ? 0 : -yAngle * 20;
			living.boundingBoxWidth /= living.scale;
			living.boundingBoxHeight /= living.scale;
			living.scale = 1;
		}
		graphics.entity(state, size, new Vector3f(0, state.boundingBoxHeight / 2 + offsetY, 0), rotation, xRotation, x0, y0, x1, y1);
	}
}
