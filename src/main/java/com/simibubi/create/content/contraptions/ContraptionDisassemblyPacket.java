package com.simibubi.create.content.contraptions;

import com.simibubi.create.Create;

import io.netty.buffer.ByteBuf;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.neoforged.neoforge.network.handling.IPayloadContext;

public record ContraptionDisassemblyPacket(int entityId, StructureTransform transform) implements CustomPacketPayload {
	public static final StreamCodec<ByteBuf, ContraptionDisassemblyPacket> STREAM_CODEC = StreamCodec.composite(
			ByteBufCodecs.INT, ContraptionDisassemblyPacket::entityId,
			StructureTransform.STREAM_CODEC, ContraptionDisassemblyPacket::transform,
			ContraptionDisassemblyPacket::new
	);

	public void handle(LocalPlayer player) {
		AbstractContraptionEntity.handleDisassemblyPacket(this);
	}

	public static final Type<ContraptionDisassemblyPacket> TYPE = new Type<>(Create.asResource("contraption_disassemble"));

	@Override
	public Type<? extends CustomPacketPayload> type() {
		return TYPE;
	}

	/** NeoForge handler (registered in AllPackets): Create's handle(LocalPlayer). */
	public static void handle(ContraptionDisassemblyPacket packet, IPayloadContext context) {
		packet.handle((LocalPlayer) context.player());
	}
}
