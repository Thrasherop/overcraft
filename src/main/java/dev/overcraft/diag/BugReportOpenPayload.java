package dev.overcraft.diag;

import dev.overcraft.Overcraft;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;

/**
 * Server to client: the player ran /bugreport. Their game opens the book ({@code book}; not when the explanation was typed with
 * the command) and sends its own log ({@code sendLog}; not when it reopens a report whose log it already sent).
 */
public record BugReportOpenPayload(int id, boolean book, boolean sendLog) implements CustomPacketPayload {
	public static final Type<BugReportOpenPayload> TYPE = new Type<>(Overcraft.id("bugreport_open"));
	public static final StreamCodec<FriendlyByteBuf, BugReportOpenPayload> CODEC = CustomPacketPayload.codec((p, buf) -> {
		buf.writeVarInt(p.id);
		buf.writeBoolean(p.book);
		buf.writeBoolean(p.sendLog);
	}, buf -> new BugReportOpenPayload(buf.readVarInt(), buf.readBoolean(), buf.readBoolean()));

	@Override
	public Type<? extends CustomPacketPayload> type() {
		return TYPE;
	}
}
