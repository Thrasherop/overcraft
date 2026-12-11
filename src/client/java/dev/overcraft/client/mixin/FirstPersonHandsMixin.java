package dev.overcraft.client.mixin;

import com.mojang.blaze3d.vertex.PoseStack;
import dev.overcraft.client.model.HeroModelRenderer;
import net.minecraft.client.renderer.FirstPersonHandsAndItemsRenderer;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.state.level.FirstPersonHandsAndItemsRenderState;
import net.minecraft.client.renderer.state.level.PlayerRenderState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * In hero mode, the first-person view shows the hero's own view model (Overwatch's arms) instead of Steve's hand; in
 * Minecraft mode with a hero picked, her arms holding Minecraft's items (HeroModelRenderer.submitMinecraftArms).
 */
@Mixin(FirstPersonHandsAndItemsRenderer.class)
public abstract class FirstPersonHandsMixin {
	@Inject(method = "submitHandsWithItems", at = @At("HEAD"), cancellable = true)
	private void overcraft$heroArms(float partialTicks, PoseStack poseStack, SubmitNodeCollector collector,
									PlayerRenderState playerState, FirstPersonHandsAndItemsRenderState state, CallbackInfo ci) {
		if (net.minecraft.client.Minecraft.getInstance().getCameraEntity() instanceof net.minecraft.client.player.AbstractClientPlayer viewed) {
			float down = dev.overcraft.client.HeldLook.handsDown(viewed, partialTicks);
			if (down > 0) {
				poseStack.translate(0, -down, 0);
			}
		}
		int light = playerState.avatarRenderState != null ? playerState.avatarRenderState.lightCoords : 0xF000F0;
		if (HeroModelRenderer.submitFirstPerson(partialTicks, poseStack, collector, light,
			state.viewXRot - state.xBob, state.viewYRot - state.yBob)) {
			ci.cancel();
		} else if (playerState.avatarRenderState != null && state.handRenderSelection != null
			&& HeroModelRenderer.submitMinecraftArms(partialTicks, poseStack, collector, light, state.viewXRot - state.xBob,
			state.viewYRot - state.yBob, state, playerState.avatarRenderState)) {
			var draws = HeroModelRenderer.minecraftDraws;
			boolean offOnly = draws == FirstPersonHandsAndItemsRenderState.HandRenderSelection.RENDER_OFF_HAND_ONLY;
			boolean mainOnly = draws == FirstPersonHandsAndItemsRenderState.HandRenderSelection.RENDER_MAIN_HAND_ONLY;
			if (offOnly && state.handRenderSelection.renderOffHand || mainOnly && state.handRenderSelection.renderMainHand) {
				// her view model has no hand in view on that item's side: Minecraft draws it, alone (#78)
				state.handRenderSelection = draws;
			} else if (draws != FirstPersonHandsAndItemsRenderState.HandRenderSelection.RENDER_BOTH_HANDS) {
				ci.cancel();
			}
		}
	}
}
