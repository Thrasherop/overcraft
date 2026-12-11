package dev.overcraft.net;

import dev.overcraft.Overcraft;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.world.phys.Vec3;

/**
 * Client to server, just before a press or while a button is held (#194): what this player's screen was showing. Their aim, and the
 * creatures near it, each where it was drawn, from the drawn eye ({@code rel}: x, y, z a creature, its feet, metres), and where that
 * {@code eye} was in the world (for what's already flying: Shown.flying). The server tests their shots against these (dev.overcraft.hero.Shown), not against where it has everyone by the time the press arrives.
 * {@code click}: the moment a key went down, so the shot it starts is aimed by this one, whatever comes after it.
 */
public record HeroViewPayload(boolean click, float yaw, float pitch, Vec3 eye, int[] ids, float[] rel) implements CustomPacketPayload {
	/** Ours: the creatures nearest the aim, at most. */
	public static final int MOST = 12;

	public static final Type<HeroViewPayload> TYPE = new Type<>(Overcraft.id("hero_view"));
	public static final StreamCodec<FriendlyByteBuf, HeroViewPayload> CODEC = CustomPacketPayload.codec(
		(p, buf) -> {
			buf.writeBoolean(p.click);
			buf.writeFloat(p.yaw);
			buf.writeFloat(p.pitch);
			buf.writeDouble(p.eye.x);
			buf.writeDouble(p.eye.y);
			buf.writeDouble(p.eye.z);
			buf.writeByte(p.ids.length);
			for (int i = 0; i < p.ids.length; i++) {
				buf.writeVarInt(p.ids[i]);
				for (int k = 0; k < 3; k++) {
					buf.writeFloat(p.rel[i * 3 + k]);
				}
			}
		}, buf -> {
			boolean click = buf.readBoolean();
			float yaw = buf.readFloat(), pitch = buf.readFloat();
			Vec3 eye = new Vec3(buf.readDouble(), buf.readDouble(), buf.readDouble());
			int n = Math.clamp(buf.readByte(), 0, MOST);
			int[] ids = new int[n];
			float[] rel = new float[n * 3];
			for (int i = 0; i < n; i++) {
				ids[i] = buf.readVarInt();
				for (int k = 0; k < 3; k++) {
					rel[i * 3 + k] = buf.readFloat();
				}
			}
			return new HeroViewPayload(click, yaw, pitch, eye, ids, rel);
		});

	@Override
	public Type<HeroViewPayload> type() {
		return TYPE;
	}
}
