package com.simibubi.create.content.decoration.palettes;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.level.BlockAndLightGetter;
import net.minecraft.world.level.block.TransparentBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.material.FluidState;

/**
 * Port of Create's ConnectedGlassBlock (logic unchanged). Port changes: {@code TransparentBlock}'s constructor is
 * protected in 26.1.2 (fine for a subclass), {@code skipRendering} is protected, {@code shouldDisplayFluidOverlay}
 * takes a {@code BlockAndLightGetter}; no {@code @OnlyIn}.
 */
public class ConnectedGlassBlock extends TransparentBlock {

	public ConnectedGlassBlock(Properties properties) {
		super(properties);
	}

	@Override
	protected boolean skipRendering(BlockState state, BlockState adjacentBlockState, Direction side) {
		return adjacentBlockState.getBlock() instanceof ConnectedGlassBlock
			|| super.skipRendering(state, adjacentBlockState, side);
	}

	@Override
	public boolean shouldDisplayFluidOverlay(BlockState state, BlockAndLightGetter level, BlockPos pos,
		FluidState fluidState) {
		return true;
	}

}
