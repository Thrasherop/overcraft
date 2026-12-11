package dev.overcraft.client.mixin;

import com.mojang.blaze3d.vertex.PoseStack;
import dev.overcraft.client.effect.Cleansed;
import dev.overcraft.client.model.HeroModelRenderer;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.entity.LivingEntityRenderer;
import net.minecraft.client.renderer.entity.state.LivingEntityRenderState;
import net.minecraft.client.renderer.state.level.CameraRenderState;
import net.minecraft.world.entity.LivingEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(LivingEntityRenderer.class)
public abstract class LivingEntityRendererMixin {
	/** Protection Suzu's white flash on whoever it cleansed (client/effect/Cleansed), carried in the render state. */
	@Inject(method = "extractRenderState(Lnet/minecraft/world/entity/LivingEntity;Lnet/minecraft/client/renderer/entity/state/LivingEntityRenderState;F)V",
		at = @At("TAIL"))
	private void overcraft$cleansed(LivingEntity entity, LivingEntityRenderState state, float partialTicks, CallbackInfo ci) {
		state.setData(HeroModelRenderer.WHITE, Cleansed.white(entity.getId()));
	}

	/** ...drawn as Minecraft's white overlay (a creeper's flash). */
	@Inject(method = "getWhiteOverlayProgress", at = @At("RETURN"), cancellable = true)
	private void overcraft$white(LivingEntityRenderState state, CallbackInfoReturnable<Float> cir) {
		Float white = state.getData(HeroModelRenderer.WHITE);
		if (white != null && white > cir.getReturnValueF()) {
			cir.setReturnValue(white);
		}
	}

	/** Hanging on a Lifeline, ours: a body leans along the rope, from the point it hangs by (JetpackCatFx.tilt), carried in the render state. */
	@Inject(method = "extractRenderState(Lnet/minecraft/world/entity/LivingEntity;Lnet/minecraft/client/renderer/entity/state/LivingEntityRenderState;F)V",
		at = @At("TAIL"))
	private void overcraft$towTilt(LivingEntity entity, LivingEntityRenderState state, float partialTicks, CallbackInfo ci) {
		state.setData(dev.overcraft.client.effect.JetpackCatFx.TILT, dev.overcraft.client.effect.JetpackCatFx.tilt(entity, partialTicks));
	}

	/** Slept, knocked down or stunned (#203): the body is laid over (HeldLook.laid), and one that dies lying isn't tipped over again. */
	@Inject(method = "extractRenderState(Lnet/minecraft/world/entity/LivingEntity;Lnet/minecraft/client/renderer/entity/state/LivingEntityRenderState;F)V",
		at = @At("TAIL"))
	private void overcraft$laid(LivingEntity entity, LivingEntityRenderState state, float partialTicks, CallbackInfo ci) {
		float[] laid = dev.overcraft.client.HeldLook.laid(entity, partialTicks);
		state.setData(HeroModelRenderer.LAID, laid);
		if (laid != null && laid[3] + laid[4] != 0 && dev.overcraft.hero.Held.of(entity) != null) {
			state.deathTime = 0;
		}
		if (state.nameTagAttachment != null && dev.overcraft.hero.Held.of(entity) != null) {
			// its name comes down with it
			double top = dev.overcraft.hero.HeroBoxes.top(entity, entity.level().getGameTime() + partialTicks);
			state.nameTagAttachment = state.nameTagAttachment.add(0, top - entity.getBbHeight(), 0);
		}
	}

	@Inject(method = "setupRotations", at = @At("HEAD"))
	private void overcraft$laidApply(LivingEntityRenderState state, PoseStack poseStack, float bodyRot, float scale, CallbackInfo ci) {
		float[] laid = state.getData(HeroModelRenderer.LAID);
		if (laid != null) {
			float yaw = bodyRot * net.minecraft.util.Mth.DEG_TO_RAD;
			poseStack.mulPose(new org.joml.Matrix4f().rotateY(-yaw).translate(laid[0] / scale, laid[1] / scale, laid[2] / scale)
				.rotateX(laid[3]).rotateZ(laid[4]).rotateY(yaw));
		}
	}

	@Inject(method = "setupRotations", at = @At("HEAD"))
	private void overcraft$towTiltApply(LivingEntityRenderState state, PoseStack poseStack, float bodyRot, float scale, CallbackInfo ci) {
		float[] tilt = state.getData(dev.overcraft.client.effect.JetpackCatFx.TILT);
		if (tilt != null) {
			poseStack.translate(0, tilt[4], 0);
			poseStack.mulPose(new org.joml.Matrix4f().rotation(new org.joml.Quaternionf(tilt[0], tilt[1], tilt[2], tilt[3])));
			poseStack.translate(0, -tilt[4], 0);
		}
	}

	/** Draws the hero model instead of the Minecraft one when the render state carries one (players in hero mode). */
	@Inject(method = "submit(Lnet/minecraft/client/renderer/entity/state/LivingEntityRenderState;Lcom/mojang/blaze3d/vertex/PoseStack;Lnet/minecraft/client/renderer/SubmitNodeCollector;Lnet/minecraft/client/renderer/state/level/CameraRenderState;)V",
		at = @At("HEAD"), cancellable = true)
	private void overcraft$heroModel(LivingEntityRenderState state, PoseStack poseStack, SubmitNodeCollector collector,
									 CameraRenderState camera, CallbackInfo ci) {
		if (HeroModelRenderer.submit(state, poseStack, collector)) {
			ci.cancel();
		}
	}
}
