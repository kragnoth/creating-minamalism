package com.simibubi.create.content.contraptions.glue;

import java.util.Set;

import com.simibubi.create.Create;

import io.netty.buffer.ByteBuf;
import net.minecraft.core.BlockPos;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.phys.AABB;
import net.neoforged.neoforge.network.handling.IPayloadContext;

public record SuperGlueSelectionPacket(BlockPos from, BlockPos to) implements CustomPacketPayload {
	public static final StreamCodec<ByteBuf, SuperGlueSelectionPacket> STREAM_CODEC = StreamCodec.composite(
			BlockPos.STREAM_CODEC, SuperGlueSelectionPacket::from,
			BlockPos.STREAM_CODEC, SuperGlueSelectionPacket::to,
			SuperGlueSelectionPacket::new
	);

	public void handle(ServerPlayer player) {
		if (!player.isWithinBlockInteractionRange(to, 2))
			return;
		if (!to.closerThan(from, 25))
			return;

		Set<BlockPos> group = SuperGlueSelectionHelper.searchGlueGroup(player.level(), from, to, false);
		if (group == null)
			return;
		if (!group.contains(to))
			return;
		if (!SuperGlueSelectionHelper.collectGlueFromInventory(player, 1, true))
			return;

		AABB bb = SuperGlueEntity.span(from, to);
		SuperGlueSelectionHelper.collectGlueFromInventory(player, 1, false);
		SuperGlueEntity entity = new SuperGlueEntity(player.level(), bb);
		player.level().addFreshEntity(entity);
		entity.spawnParticles();

		// Create: awards its SUPER_GLUE advancement (advancements are not ported)
	}

	public static final Type<SuperGlueSelectionPacket> TYPE = new Type<>(Create.asResource("glue_in_area"));

	@Override
	public Type<? extends CustomPacketPayload> type() {
		return TYPE;
	}

	/** NeoForge handler (registered in AllPackets): Create's handle(ServerPlayer). */
	public static void handle(SuperGlueSelectionPacket packet, IPayloadContext context) {
		packet.handle((ServerPlayer) context.player());
	}
}
