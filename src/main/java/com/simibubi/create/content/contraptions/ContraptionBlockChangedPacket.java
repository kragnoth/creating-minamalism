package com.simibubi.create.content.contraptions;

import com.simibubi.create.Create;
import com.simibubi.create.foundation.lib.codecs.CatnipStreamCodecs;

import io.netty.buffer.ByteBuf;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.core.BlockPos;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.world.level.block.state.BlockState;
import net.neoforged.neoforge.network.handling.IPayloadContext;

public record ContraptionBlockChangedPacket(int entityId, BlockPos localPos, BlockState newState) implements CustomPacketPayload {
	public static final StreamCodec<ByteBuf, ContraptionBlockChangedPacket> STREAM_CODEC = StreamCodec.composite(
			ByteBufCodecs.INT, ContraptionBlockChangedPacket::entityId,
			BlockPos.STREAM_CODEC, ContraptionBlockChangedPacket::localPos,
			CatnipStreamCodecs.BLOCK_STATE, ContraptionBlockChangedPacket::newState,
			ContraptionBlockChangedPacket::new
	);

	public void handle(LocalPlayer player) {
		AbstractContraptionEntity.handleBlockChangedPacket(this);
	}

	public static final Type<ContraptionBlockChangedPacket> TYPE = new Type<>(Create.asResource("contraption_block_changed"));

	@Override
	public Type<? extends CustomPacketPayload> type() {
		return TYPE;
	}

	/** NeoForge handler (registered in AllPackets): Create's handle(LocalPlayer). */
	public static void handle(ContraptionBlockChangedPacket packet, IPayloadContext context) {
		packet.handle((LocalPlayer) context.player());
	}
}
