package dev.overcraft.client.mixin;

import dev.overcraft.client.ClientHero;
import dev.overcraft.client.controls.HeroControls;
import dev.overcraft.client.controls.HeroControls.Action;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.multiplayer.ClientPacketListener;
import net.minecraft.network.chat.Component;
import net.minecraft.network.protocol.game.ClientboundSoundPacket;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.Redirect;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * "Press Left Shift to dismount" names Minecraft's sneak key; in hero mode the hero's crouch key gets you out (Left
 * Shift there is Swift Step), so the hint names that instead.
 */
@Mixin(ClientPacketListener.class)
public abstract class ClientPacketListenerMixin {
	/** A sound of the player's own shot they've already heard as they clicked (ClientShots). */
	@Inject(method = "handleSoundEvent", at = @At(value = "INVOKE",
		target = "Lnet/minecraft/network/protocol/PacketUtils;ensureRunningOnSameThread(Lnet/minecraft/network/protocol/Packet;Lnet/minecraft/network/PacketListener;Lnet/minecraft/network/PacketProcessor;)V",
		shift = At.Shift.AFTER), cancellable = true)
	private void overcraft$ownShot(ClientboundSoundPacket packet, CallbackInfo ci) {
		if (dev.overcraft.client.ClientShots.echoSound(packet.getSound().value().location(), packet.getX(), packet.getY(), packet.getZ())) {
			ci.cancel();
		}
	}

	@Redirect(method = "handleSetEntityPassengersPacket",
		at = @At(value = "INVOKE", target = "Lnet/minecraft/client/KeyMapping;getTranslatedKeyMessage()Lnet/minecraft/network/chat/Component;"))
	private Component overcraft$dismountKey(KeyMapping key) {
		return ClientHero.controls() ? HeroControls.get(Action.CROUCH).getTranslatedKeyMessage() : key.getTranslatedKeyMessage();
	}
}
