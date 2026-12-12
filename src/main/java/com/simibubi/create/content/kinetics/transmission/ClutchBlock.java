package com.simibubi.create.content.kinetics.transmission;

import org.jspecify.annotations.Nullable;

import com.mojang.serialization.MapCodec;
import com.simibubi.create.AllBlockEntityTypes;

import net.minecraft.core.BlockPos;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.redstone.Orientation;

/** Port of Create's ClutchBlock: a gearshift that cuts the half away from the source while powered. */
public class ClutchBlock extends GearshiftBlock {

	public static final MapCodec<ClutchBlock> CLUTCH_CODEC = simpleCodec(ClutchBlock::new);

	public ClutchBlock(Properties properties) {
		super(properties);
	}

	@Override
	protected MapCodec<? extends GearshiftBlock> codec() {
		return CLUTCH_CODEC;
	}

	/** Create: flip the state first (flags 2 | 16), then detach; re-attach next tick only when it was powered. */
	@Override
	protected void neighborChanged(BlockState state, Level level, BlockPos pos, Block block,
		@Nullable Orientation orientation, boolean isMoving) {
		if (level.isClientSide())
			return;
		boolean previouslyPowered = state.getValue(POWERED);
		if (previouslyPowered != level.hasNeighborSignal(pos)) {
			level.setBlock(pos, state.cycle(POWERED), Block.UPDATE_CLIENTS | Block.UPDATE_KNOWN_SHAPE);
			detachKinetics(level, pos, previouslyPowered);
		}
	}

	@Override
	public BlockEntityType<? extends SplitShaftBlockEntity> getBlockEntityType() {
		return AllBlockEntityTypes.CLUTCH.get();
	}

}
