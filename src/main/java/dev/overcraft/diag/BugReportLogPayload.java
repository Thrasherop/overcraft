package dev.overcraft.diag;

import dev.overcraft.Overcraft;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;

/** Client to server: one piece of the player's own log for a bug report, gzipped ({@link BugLog}), in order from 0. */
public record BugReportLogPayload(int id, int index, boolean last, byte[] data) implements CustomPacketPayload {
	/** Under Minecraft's 32767-byte limit for what a client may send in one packet. */
	public static final int PIECE = 16 * 1024;
	public static final Type<BugReportLogPayload> TYPE = new Type<>(Overcraft.id("bugreport_log"));
	public static final StreamCodec<FriendlyByteBuf, BugReportLogPayload> CODEC = CustomPacketPayload.codec((p, buf) -> {
		buf.writeVarInt(p.id);
		buf.writeVarInt(p.index);
		buf.writeBoolean(p.last);
		buf.writeByteArray(p.data);
	}, buf -> new BugReportLogPayload(buf.readVarInt(), buf.readVarInt(), buf.readBoolean(), buf.readByteArray(PIECE)));

	@Override
	public Type<? extends CustomPacketPayload> type() {
		return TYPE;
	}
}
