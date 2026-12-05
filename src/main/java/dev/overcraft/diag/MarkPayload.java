package dev.overcraft.diag;

import dev.overcraft.Overcraft;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;

/** Server to client: the player ran /lagmark, so their own game writes its side of the moment too (ClientDiag). */
public record MarkPayload(String note) implements CustomPacketPayload {
	public static final Type<MarkPayload> TYPE = new Type<>(Overcraft.id("diag_mark"));
	public static final StreamCodec<FriendlyByteBuf, MarkPayload> CODEC = CustomPacketPayload.codec(
		(p, buf) -> buf.writeUtf(p.note, 256), buf -> new MarkPayload(buf.readUtf(256)));

	@Override
	public Type<? extends CustomPacketPayload> type() {
		return TYPE;
	}
}
