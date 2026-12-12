package com.simibubi.create.foundation.blockEntity.behaviour.inventory;

import java.util.function.Predicate;

import org.jspecify.annotations.Nullable;

import com.google.common.base.Predicates;
import com.simibubi.create.foundation.blockEntity.SmartBlockEntity;
import com.simibubi.create.foundation.blockEntity.behaviour.BlockEntityBehaviour;
import com.simibubi.create.foundation.blockEntity.behaviour.filtering.FilteringBehaviour;
import com.simibubi.create.foundation.item.ItemHelper.ExtractionCountMode;
import com.simibubi.create.foundation.lib.math.BlockFace;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.neoforged.neoforge.capabilities.BlockCapability;
import net.neoforged.neoforge.capabilities.BlockCapabilityCache;

/**
 * Port of Create's CapManipulationBehaviourBase (API unchanged): a block entity's handle on the capability of the
 * block one of its faces points at ({@link #getTarget()} is that face, its opposite is the capability's block and
 * side).
 * <p>
 * Port change for 26.1.2: on the server the capability comes from a {@link BlockCapabilityCache}, which NeoForge
 * keeps up to date when the target block or its block entity changes, so nothing depends on neighbour updates
 * (26.1.2's {@code neighborChanged} no longer says which neighbour changed). The cache is remade when the target face
 * changes (a funnel turned by a wrench). {@link #onNeighborChanged} and {@link #findNewCapability} still drop it.
 */
public abstract class CapManipulationBehaviourBase<T, S extends CapManipulationBehaviourBase<?, ?>>
	extends BlockEntityBehaviour {

	protected InterfaceProvider target;
	protected Predicate<BlockEntity> filter;
	protected boolean simulateNext;
	protected boolean bypassSided;

	private @Nullable BlockCapabilityCache<T, @Nullable Direction> cache;
	private @Nullable BlockFace cachedFace;

	public CapManipulationBehaviourBase(SmartBlockEntity be, InterfaceProvider target) {
		super(be);
		this.target = target;
		simulateNext = false;
		bypassSided = false;
		filter = Predicates.alwaysTrue();
	}

	protected abstract BlockCapability<T, @Nullable Direction> capability();

	@Override
	public void onNeighborChanged(BlockPos neighborPos) {
		if (getTarget().getConnectedPos()
			.equals(neighborPos))
			findNewCapability();
	}

	@SuppressWarnings("unchecked")
	public S bypassSidedness() {
		bypassSided = true;
		findNewCapability();
		return (S) this;
	}

	/**
	 * Only simulate the upcoming operation
	 */
	@SuppressWarnings("unchecked")
	public S simulate() {
		simulateNext = true;
		return (S) this;
	}

	@SuppressWarnings("unchecked")
	public S withFilter(Predicate<BlockEntity> filter) {
		this.filter = filter;
		return (S) this;
	}

	public boolean hasInventory() {
		return getInventory() != null;
	}

	/** The target's capability right now (null when there is none, or the filter rejects its block entity). */
	public @Nullable T getInventory() {
		Level world = getWorld();
		if (world == null)
			return null;
		BlockFace targetBlockFace = getTarget().getOpposite();
		BlockPos pos = targetBlockFace.getPos();
		if (!world.isLoaded(pos))
			return null;
		if (!filter.test(world.getBlockEntity(pos)))
			return null;
		Direction side = bypassSided ? null : targetBlockFace.getFace();

		if (!(world instanceof ServerLevel serverLevel))
			return world.getCapability(capability(), pos, side);
		if (cache == null || cachedFace == null || !cachedFace.equals(targetBlockFace)) {
			cache = BlockCapabilityCache.create(capability(), serverLevel, pos, side);
			cachedFace = targetBlockFace;
		}
		return cache.getCapability();
	}

	/**
	 * Get the target of this is behavior, which is the face of the owner BlockEntity that acts as the interface.
	 * To get the BlockFace to use for capability lookup, call getOpposite on the result.
	 */
	public BlockFace getTarget() {
		return this.target.getTarget(this.getWorld(), this.blockEntity.getBlockPos(), this.blockEntity.getBlockState());
	}

	public int getAmountFromFilter() {
		int amount = -1;
		FilteringBehaviour filter = blockEntity.getBehaviour(FilteringBehaviour.TYPE);
		if (filter != null && !filter.anyAmount())
			amount = filter.getAmount();
		return amount;
	}

	public ExtractionCountMode getModeFromFilter() {
		ExtractionCountMode mode = ExtractionCountMode.UPTO;
		FilteringBehaviour filter = blockEntity.getBehaviour(FilteringBehaviour.TYPE);
		if (filter != null && !filter.upTo)
			mode = ExtractionCountMode.EXACTLY;
		return mode;
	}

	/** Drops the cached lookup; the next {@link #getInventory()} looks again. */
	public void findNewCapability() {
		cache = null;
		cachedFace = null;
	}

	@Override
	public void unload() {
		findNewCapability();
		super.unload();
	}

	@FunctionalInterface
	public interface InterfaceProvider {

		public static InterfaceProvider towardBlockFacing() {
			return (w, p, s) -> new BlockFace(p,
				s.hasProperty(BlockStateProperties.FACING) ? s.getValue(BlockStateProperties.FACING)
					: s.getValue(BlockStateProperties.HORIZONTAL_FACING));
		}

		public static InterfaceProvider oppositeOfBlockFacing() {
			return (w, p, s) -> new BlockFace(p,
				(s.hasProperty(BlockStateProperties.FACING) ? s.getValue(BlockStateProperties.FACING)
					: s.getValue(BlockStateProperties.HORIZONTAL_FACING)).getOpposite());
		}

		public BlockFace getTarget(Level world, BlockPos pos, BlockState blockState);
	}

}
