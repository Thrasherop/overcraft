package dev.overcraft.diag;

import dev.overcraft.Overcraft;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;

/** Client to server: what the player wrote in the bug report's book, or that they cancelled it. */
public record BugReportTextPayload(int id, boolean cancelled, String text) implements CustomPacketPayload {
	public static final Type<BugReportTextPayload> TYPE = new Type<>(Overcraft.id("bugreport_text"));
	public static final StreamCodec<FriendlyByteBuf, BugReportTextPayload> CODEC = CustomPacketPayload.codec((p, buf) -> {
		buf.writeVarInt(p.id);
		buf.writeBoolean(p.cancelled);
		buf.writeUtf(p.text, BugReports.MAX_TEXT);
	}, buf -> new BugReportTextPayload(buf.readVarInt(), buf.readBoolean(), buf.readUtf(BugReports.MAX_TEXT)));

	@Override
	public Type<? extends CustomPacketPayload> type() {
		return TYPE;
	}
}
