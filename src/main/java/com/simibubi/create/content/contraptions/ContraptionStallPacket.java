package com.simibubi.create.content.contraptions;

import com.simibubi.create.Create;

import io.netty.buffer.ByteBuf;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.neoforged.neoforge.network.handling.IPayloadContext;

public record ContraptionStallPacket(int entityId, double x, double y, double z, float angle) implements CustomPacketPayload {
	public static final StreamCodec<ByteBuf, ContraptionStallPacket> STREAM_CODEC = StreamCodec.composite(
			ByteBufCodecs.INT, ContraptionStallPacket::entityId,
			ByteBufCodecs.DOUBLE, ContraptionStallPacket::x,
			ByteBufCodecs.DOUBLE, ContraptionStallPacket::y,
			ByteBufCodecs.DOUBLE, ContraptionStallPacket::z,
			ByteBufCodecs.FLOAT, ContraptionStallPacket::angle,
			ContraptionStallPacket::new
	);

	public void handle(LocalPlayer player) {
		AbstractContraptionEntity.handleStallPacket(this);
	}

	public static final Type<ContraptionStallPacket> TYPE = new Type<>(Create.asResource("contraption_stall"));

	@Override
	public Type<? extends CustomPacketPayload> type() {
		return TYPE;
	}

	/** NeoForge handler (registered in AllPackets): Create's handle(LocalPlayer). */
	public static void handle(ContraptionStallPacket packet, IPayloadContext context) {
		packet.handle((LocalPlayer) context.player());
	}
}
