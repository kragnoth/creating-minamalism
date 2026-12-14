package com.simibubi.create.content.contraptions.glue;

import com.simibubi.create.Create;

import io.netty.buffer.ByteBuf;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.neoforged.neoforge.network.handling.IPayloadContext;

public record GlueEffectPacket(BlockPos pos, Direction direction, boolean fullBlock) implements CustomPacketPayload {
	public static final StreamCodec<ByteBuf, GlueEffectPacket> STREAM_CODEC = StreamCodec.composite(
			BlockPos.STREAM_CODEC, GlueEffectPacket::pos,
			Direction.STREAM_CODEC, GlueEffectPacket::direction,
			ByteBufCodecs.BOOL, GlueEffectPacket::fullBlock,
			GlueEffectPacket::new
	);

	public void handle(LocalPlayer player) {
		if (!player.blockPosition().closerThan(pos, 100))
			return;
		SuperGlueItem.spawnParticles(player.level(), pos, direction, fullBlock);
	}

	public static final Type<GlueEffectPacket> TYPE = new Type<>(Create.asResource("glue_effect"));

	@Override
	public Type<? extends CustomPacketPayload> type() {
		return TYPE;
	}

	/** NeoForge handler (registered in AllPackets): Create's handle(LocalPlayer). */
	public static void handle(GlueEffectPacket packet, IPayloadContext context) {
		packet.handle((LocalPlayer) context.player());
	}
}
