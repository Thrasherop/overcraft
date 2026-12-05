package dev.overcraft.mixin.diag;

import dev.overcraft.diag.ServerDiag;
import io.netty.channel.ChannelFutureListener;
import net.minecraft.network.protocol.Packet;
import net.minecraft.server.network.ServerCommonPacketListenerImpl;
import org.jspecify.annotations.Nullable;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Every packet the server sends a player, counted by type for the diagnostics (ServerDiag.sent). */
@Mixin(ServerCommonPacketListenerImpl.class)
public abstract class PacketSendDiagMixin {
	@Inject(method = "send(Lnet/minecraft/network/protocol/Packet;Lio/netty/channel/ChannelFutureListener;)V", at = @At("HEAD"))
	private void overcraft$sent(Packet<?> packet, @Nullable ChannelFutureListener listener, CallbackInfo ci) {
		ServerDiag.sent(packet);
	}
}
