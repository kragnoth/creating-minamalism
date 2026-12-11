package com.simibubi.create.content.kinetics.press;

import com.simibubi.create.AllBlocks;
import com.simibubi.create.content.kinetics.belt.BeltBlock;
import com.simibubi.create.content.kinetics.belt.BeltSlope;
import com.simibubi.create.content.processing.basin.BasinBlock;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;

/**
 * Port of Create's AssemblyOperatorBlockItem (content.processing in Create): clicking the
 * top of a depot, basin or flat belt places the press / mixer two blocks up, leaving the gap it
 * works in. The weighted ejector is not ported yet.
 */
public class AssemblyOperatorBlockItem extends BlockItem {

	public AssemblyOperatorBlockItem(Block block, Properties builder) {
		super(block, builder);
	}

	@Override
	public InteractionResult place(BlockPlaceContext context) {
		BlockPos placedOnPos = context.getClickedPos()
			.relative(context.getClickedFace()
				.getOpposite());
		Level level = context.getLevel();
		BlockState placedOnState = level.getBlockState(placedOnPos);
		if (operatesOn(level, placedOnPos, placedOnState) && context.getClickedFace() == Direction.UP) {
			if (level.getBlockState(placedOnPos.above(2))
				.canBeReplaced())
				context = BlockPlaceContext.at(context, placedOnPos.above(2), Direction.UP);
			else
				return InteractionResult.FAIL;
		}

		return super.place(context);
	}

	/** Create's rule: flat belts, basins and depots (weighted ejector not ported). */
	protected boolean operatesOn(LevelReader world, BlockPos pos, BlockState placedOnState) {
		if (placedOnState.is(AllBlocks.BELT.get()))
			return placedOnState.getValue(BeltBlock.SLOPE) == BeltSlope.HORIZONTAL;
		return BasinBlock.isBasin(world, pos) || placedOnState.is(AllBlocks.DEPOT.get());
	}

}
