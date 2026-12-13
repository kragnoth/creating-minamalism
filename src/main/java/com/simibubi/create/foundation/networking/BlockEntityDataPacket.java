package com.simibubi.create.foundation.networking;

import com.simibubi.create.foundation.blockEntity.SmartBlockEntity;

import net.minecraft.core.BlockPos;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.neoforged.neoforge.network.handling.IPayloadContext;

/**
 * Port of Create's BlockEntityDataPacket: a server to client version of {@link BlockEntityConfigurationPacket};
 * hands the client's block entity at {@link #pos} to {@link #handlePacket}.
 * <p>
 * 26.1.2 / port changes: Catnip's {@code ClientboundPacketPayload} is not available, so this is a plain NeoForge
 * {@link CustomPacketPayload}; subclasses supply {@code type()}, a {@code TYPE} and a {@code STREAM_CODEC}, and are
 * registered in {@link AllPackets} with the generic handler:
 * {@code registrar.playToClient(Foo.TYPE, Foo.STREAM_CODEC, BlockEntityDataPacket::handle)}.
 * Create's {@code handle(LocalPlayer)} takes {@code player.clientLevel}; the port takes the context player's level
 * (the client level on the receiving side) so no client-only class is referenced from common code. {@code BE} is
 * bounded by {@link SmartBlockEntity} (no SyncedBlockEntity in the port).
 */
public abstract class BlockEntityDataPacket<BE extends SmartBlockEntity> implements CustomPacketPayload {
	protected final BlockPos pos;

	public BlockEntityDataPacket(BlockPos pos) {
		this.pos = pos;
	}

	/** NeoForge payload handler (client main thread); use as {@code BlockEntityDataPacket::handle}. */
	public static void handle(BlockEntityDataPacket<?> packet, IPayloadContext context) {
		packet.handle(context.player());
	}

	@SuppressWarnings("unchecked")
	public void handle(Player player) {
		if (player == null)
			return;
		BlockEntity blockEntity = player.level()
			.getBlockEntity(pos);

		if (blockEntity instanceof SmartBlockEntity) {
			handlePacket((BE) blockEntity);
		}
	}

	protected abstract void handlePacket(BE blockEntity);
}
