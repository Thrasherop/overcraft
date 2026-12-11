package dev.overcraft.client.mixin;

import dev.overcraft.client.ClientHero;
import net.minecraft.client.Minecraft;
import net.minecraft.client.MouseHandler;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.Redirect;
import dev.overcraft.client.comms.CommsWheel;
import dev.overcraft.client.comms.EmoteCamera;
import net.minecraft.client.player.LocalPlayer;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * The scroll wheel doesn't change hotbar slots in hero mode: there's no hotbar there (Overwatch's wheel does nothing
 * for most heroes). Screens still scroll.
 */
@Mixin(MouseHandler.class)
public abstract class MouseHandlerMixin {
	/**
	 * While the communication wheel is open, the mouse moves its pointer, not the view (CommsWheel); while the hero
	 * emotes, it turns the camera round her (EmoteCamera).
	 */
	@Redirect(method = "turnPlayer", at = @At(value = "INVOKE", target = "Lnet/minecraft/client/player/LocalPlayer;turn(DD)V"))
	private void overcraft$wheelPointer(LocalPlayer player, double dx, double dy) {
		if (CommsWheel.open()) {
			CommsWheel.move(dx, dy);
		} else if (dev.overcraft.client.comms.SprayWheel.open()) {
			// the spray wheel's pointer (#41)
			dev.overcraft.client.comms.SprayWheel.move(dx, dy);
		} else if (EmoteCamera.active()) {
			EmoteCamera.turn(dx, dy);
		} else if (dev.overcraft.client.HeldLook.aimHeld(player)) {
			// slept, stunned, knocked down: no aiming either (#203)
			return;
		} else {
			// fully scoped: Ana and Widowmaker 30%, Ashe 60% (ClientAna); Silver Bullet 60% (ClientCassidy)
			double k = dev.overcraft.client.ClientAna.sensitivity() * dev.overcraft.client.ClientCassidy.sensitivity();
			player.turn(dx * k, dy * k);
		}
	}

	/** Which buttons are down, for HeroControls: where MouseHandler noted them itself until 26.4. */
	@Inject(method = "onButton", at = @At(value = "INVOKE", target = "Lnet/minecraft/client/KeyMapping;set(Lcom/mojang/blaze3d/platform/InputConstants$Key;Z)V"))
	private void overcraft$buttons(long handle, net.minecraft.client.input.MouseButtonInfo button, int action, CallbackInfo ci) {
		if (button.isLeftMouse()) {
			dev.overcraft.client.controls.HeroControls.leftPressed = action == 1;
		} else if (button.isRightMouse()) {
			dev.overcraft.client.controls.HeroControls.rightPressed = action == 1;
		}
	}

	@Inject(method = "onScroll", at = @At("HEAD"), cancellable = true)
	private void overcraft$noSlotScroll(long handle, double xoffset, double yoffset, CallbackInfo ci) {
		if (ClientHero.controls() && Minecraft.getInstance().gui.screen() == null) {
			// Mercy's weapon swap is on the wheel (Overwatch's)
			dev.overcraft.client.ClientMercy.scroll(yoffset);
			dev.overcraft.client.ClientMercy.scrollLifeweaver(yoffset);
			ci.cancel();
		}
	}
}
