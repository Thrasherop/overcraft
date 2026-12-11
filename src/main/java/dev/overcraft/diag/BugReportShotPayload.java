package dev.overcraft.diag;

import dev.overcraft.Overcraft;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;

/**
 * Client to server: one piece of a screenshot the player picked for a bug report, a JPEG, its pieces in order from 0 and the
 * screenshots in order from 1 of {@code shots}. A screenshot that couldn't be read is one empty last piece.
 */
public record BugReportShotPayload(int id, int shot, int shots, int index, boolean last, byte[] data) implements CustomPacketPayload {
	public static final Type<BugReportShotPayload> TYPE = new Type<>(Overcraft.id("bugreport_shot"));
	public static final StreamCodec<FriendlyByteBuf, BugReportShotPayload> CODEC = CustomPacketPayload.codec((p, buf) -> {
		buf.writeVarInt(p.id);
		buf.writeVarInt(p.shot);
		buf.writeVarInt(p.shots);
		buf.writeVarInt(p.index);
		buf.writeBoolean(p.last);
		buf.writeByteArray(p.data);
	}, buf -> new BugReportShotPayload(buf.readVarInt(), buf.readVarInt(), buf.readVarInt(), buf.readVarInt(), buf.readBoolean(),
		buf.readByteArray(BugReportLogPayload.PIECE)));

	@Override
	public Type<? extends CustomPacketPayload> type() {
		return TYPE;
	}
}
