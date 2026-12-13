package com.simibubi.create.foundation.networking;

import com.simibubi.create.foundation.blockEntity.SmartBlockEntity;

import net.minecraft.core.BlockPos;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.neoforged.neoforge.network.handling.IPayloadContext;

/**
 * Port of Create's BlockEntityConfigurationPacket: base for client to server packets that change a block entity's
 * settings; checks the player may edit, the block is loaded and in range, then {@link #applySettings} and (unless
 * {@link #causeUpdate()} is false) syncs the block entity.
 * <p>
 * 26.1.2 / port changes: Catnip's {@code ServerboundPacketPayload} is not available, so this is a plain NeoForge
 * {@link CustomPacketPayload}; subclasses supply {@code type()}, a {@code TYPE} and a {@code STREAM_CODEC}, and are
 * registered in {@link AllPackets} with the generic handler:
 * {@code registrar.playToServer(Foo.TYPE, Foo.STREAM_CODEC, BlockEntityConfigurationPacket::handle)}.
 * The port has no SyncedBlockEntity (SmartBlockEntity extends BlockEntity directly), so {@code BE} is bounded by
 * {@link SmartBlockEntity}. Range check: Create's {@code canInteractWithBlock} is
 * {@code isWithinBlockInteractionRange} on 26.1.2; {@code AdventureUtil.isAdventure} is inlined as
 * {@code !mayBuild()}.
 */
public abstract class BlockEntityConfigurationPacket<BE extends SmartBlockEntity> implements CustomPacketPayload {
	protected final BlockPos pos;

	public BlockEntityConfigurationPacket(BlockPos pos) {
		this.pos = pos;
	}

	/** NeoForge payload handler (main thread); use as {@code BlockEntityConfigurationPacket::handle}. */
	public static void handle(BlockEntityConfigurationPacket<?> packet, IPayloadContext context) {
		if (context.player() instanceof ServerPlayer player)
			packet.handle(player);
	}

	@SuppressWarnings("unchecked")
	public void handle(ServerPlayer player) {
		if (player == null || player.isSpectator() || !player.mayBuild())
			return;
		Level world = player.level();
		if (!world.isLoaded(this.pos))
			return;
		if (!player.isWithinBlockInteractionRange(this.pos, maxRange()))
			return;
		BlockEntity blockEntity = world.getBlockEntity(this.pos);
		if (blockEntity instanceof SmartBlockEntity) {
			applySettings(player, (BE) blockEntity);
			if (!causeUpdate())
				return;
			((SmartBlockEntity) blockEntity).sendData();
			blockEntity.setChanged();
		}
	}

	protected int maxRange() {
		return 20;
	}

	protected boolean causeUpdate() {
		return true;
	}

	protected abstract void applySettings(ServerPlayer player, BE be);
}
