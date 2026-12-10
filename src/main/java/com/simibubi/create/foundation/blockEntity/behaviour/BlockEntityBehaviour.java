package com.simibubi.create.foundation.blockEntity.behaviour;

import java.util.ConcurrentModificationException;

import org.jspecify.annotations.Nullable;

import com.simibubi.create.foundation.blockEntity.SmartBlockEntity;

import net.minecraft.core.BlockPos;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;

/**
 * Port of Create's BlockEntityBehaviour: a reusable piece of block entity logic attached to a
 * {@link SmartBlockEntity} (ticked, saved and synced with it, looked up by {@link BehaviourType}).
 * <p>
 * 26.1.2 changes: {@code read} / {@code write} take {@link ValueInput} / {@link ValueOutput} instead of a CompoundTag
 * and registry provider. Not ported: schematic item requirements ({@code getRequiredItems}) and the schematic-safe
 * NBT split ({@code writeSafe} / {@code isSafeNBT}).
 */
public abstract class BlockEntityBehaviour {

	public SmartBlockEntity blockEntity;
	private int lazyTickRate;
	private int lazyTickCounter;

	public BlockEntityBehaviour(SmartBlockEntity be) {
		blockEntity = be;
		setLazyTickRate(10);
	}

	public abstract BehaviourType<?> getType();

	public void initialize() {

	}

	public void tick() {
		if (lazyTickCounter-- <= 0) {
			lazyTickCounter = lazyTickRate;
			lazyTick();
		}

	}

	public void read(ValueInput input, boolean clientPacket) {

	}

	public void write(ValueOutput output, boolean clientPacket) {

	}

	public void onBlockChanged(BlockState oldState) {

	}

	public void onNeighborChanged(BlockPos neighborPos) {

	}

	/**
	 * Block destroyed or Chunk unloaded. Usually invalidates capabilities
	 */
	public void unload() {
	}

	/**
	 * Block destroyed or removed (from {@code BlockEntity.preRemoveSideEffects} in 26.1.2).
	 */
	public void destroy() {
	}

	public void setLazyTickRate(int slowTickRate) {
		this.lazyTickRate = slowTickRate;
		this.lazyTickCounter = slowTickRate;
	}

	public void lazyTick() {

	}

	public BlockPos getPos() {
		return blockEntity.getBlockPos();
	}

	public Level getWorld() {
		return blockEntity.getLevel();
	}

	public static <T extends BlockEntityBehaviour> @Nullable T get(BlockGetter reader, BlockPos pos,
		BehaviourType<T> type) {
		BlockEntity be;
		try {
			be = reader.getBlockEntity(pos);
		} catch (ConcurrentModificationException e) {
			be = null;
		}
		return get(be, type);
	}

	public static <T extends BlockEntityBehaviour> @Nullable T get(@Nullable BlockEntity be, BehaviourType<T> type) {
		if (be == null)
			return null;
		if (!(be instanceof SmartBlockEntity ste))
			return null;
		return ste.getBehaviour(type);
	}
}
