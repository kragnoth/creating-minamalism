package com.simibubi.create.content.fluids.pipes;

import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import com.simibubi.create.AllFluids;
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
 * lava cauldrons). Honey from full beehives / bee nests (250 mB), as Create.
 */
public class VanillaFluidTargets {

	public static boolean canProvideFluidWithoutCapability(BlockState state) {
		return state.hasProperty(BlockStateProperties.LEVEL_HONEY) || state.is(Blocks.CAULDRON)
			|| state.is(Blocks.LAVA_CAULDRON) || state.is(Blocks.WATER_CAULDRON);
	}

	public static FluidStack drainBlock(Level level, BlockPos pos, BlockState state, boolean simulate) {
		// Create: a full beehive / bee nest gives 250 mB of honey and is emptied
		if (state.hasProperty(BlockStateProperties.LEVEL_HONEY)
			&& state.getValue(BlockStateProperties.LEVEL_HONEY) >= 5) {
			if (!simulate)
				level.setBlock(pos, state.setValue(BlockStateProperties.LEVEL_HONEY, 0), Block.UPDATE_ALL);
			return new FluidStack(AllFluids.HONEY.source.get(), 250);
		}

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
