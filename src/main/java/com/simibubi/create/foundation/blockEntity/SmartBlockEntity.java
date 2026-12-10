package com.simibubi.create.foundation.blockEntity;

import org.jspecify.annotations.Nullable;

import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.game.ClientGamePacketListener;
import net.minecraft.network.protocol.game.ClientboundBlockEntityDataPacket;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;

/**
 * Minimal port of Create's SmartBlockEntity. No behaviours yet - only the parts the
 * kinetic core needs: one-time initialisation, server ticking (plus Create's lazy tick),
 * the read/write split
 * and client syncing via {@link #sendData()}.
 * <p>
 * 26.1.2 changes from 1.21.1: NBT CompoundTag read/write became {@link ValueInput} /
 * {@link ValueOutput}. Sync packets are built from {@link #getUpdateTag}, which runs
 * {@link #write} with clientPacket = true; disk saves use false.
 */
public abstract class SmartBlockEntity extends BlockEntity {

	private boolean initialized = false;
	/** True while building the client sync tag, so {@link #write} sees clientPacket = true as in Create. */
	private boolean writingClientPacket = false;
	private int lazyTickRate;
	private int lazyTickCounter;

	public SmartBlockEntity(BlockEntityType<?> type, BlockPos pos, BlockState state) {
		super(type, pos, state);
		setLazyTickRate(10);
	}

	public void setLazyTickRate(int slowTickRate) {
		this.lazyTickRate = slowTickRate;
		this.lazyTickCounter = slowTickRate;
	}

	/** Called every {@code lazyTickRate} server ticks. */
	public void lazyTick() {}

	/** Called once on the first server tick after the block entity is in the level. */
	public void initialize() {}

	/** Server-side tick, driven by {@link com.simibubi.create.foundation.block.IBE#getTicker}. */
	public void tick() {
		if (!initialized && hasLevel()) {
			initialize();
			initialized = true;
		}

		if (lazyTickCounter-- <= 0) {
			lazyTickCounter = lazyTickRate;
			lazyTick();
		}
	}

	protected void write(ValueOutput output, boolean clientPacket) {}

	protected void read(ValueInput input, boolean clientPacket) {}

	@Override
	protected final void saveAdditional(ValueOutput output) {
		super.saveAdditional(output);
		write(output, writingClientPacket);
	}

	@Override
	protected final void loadAdditional(ValueInput input) {
		super.loadAdditional(input);
		read(input, level != null && level.isClientSide());
	}

	@Override
	public @Nullable Packet<ClientGamePacketListener> getUpdatePacket() {
		return ClientboundBlockEntityDataPacket.create(this);
	}

	@Override
	public CompoundTag getUpdateTag(HolderLookup.Provider registries) {
		writingClientPacket = true;
		try {
			return saveWithoutMetadata(registries);
		} finally {
			writingClientPacket = false;
		}
	}

	public void sendData() {
		if (level == null || level.isClientSide())
			return;
		setChanged();
		BlockState state = getBlockState();
		level.sendBlockUpdated(getBlockPos(), state, state, Block.UPDATE_CLIENTS);
	}

}
