package com.simibubi.create.content.fluids.pipes;

import net.minecraft.core.BlockPos;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.LayeredCauldronBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.material.Fluids;
import net.neoforged.neoforge.fluids.FluidStack;

/**
 * Port of Create's VanillaFluidTargets: blocks an open pipe end can drain without a fluid capability (full water and
 * lava cauldrons). Not ported: honey from beehives (needs Create's honey fluid).
 */
public class VanillaFluidTargets {

	public static boolean canProvideFluidWithoutCapability(BlockState state) {
		return state.is(Blocks.CAULDRON) || state.is(Blocks.LAVA_CAULDRON) || state.is(Blocks.WATER_CAULDRON);
	}

	public static FluidStack drainBlock(Level level, BlockPos pos, BlockState state, boolean simulate) {
		if (state.is(Blocks.LAVA_CAULDRON)) {
			if (!simulate)
				level.setBlock(pos, Blocks.CAULDRON.defaultBlockState(), Block.UPDATE_ALL);
			return new FluidStack(Fluids.LAVA, 1000);
		}

		if (state.is(Blocks.WATER_CAULDRON) && state.getBlock() instanceof LayeredCauldronBlock lcb) {
			if (!lcb.isFull(state))
				return FluidStack.EMPTY;
			if (!simulate)
				level.setBlock(pos, Blocks.CAULDRON.defaultBlockState(), Block.UPDATE_ALL);
			return new FluidStack(Fluids.WATER, 1000);
		}

		return FluidStack.EMPTY;
	}

}
