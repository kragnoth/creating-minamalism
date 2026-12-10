package com.simibubi.create.content.kinetics.press;

import com.simibubi.create.AllBlocks;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;

/**
 * Port of Create's AssemblyOperatorBlockItem (content.processing in Create): clicking the
 * top of a depot places the press two blocks up, leaving the gap it works in. Belts,
 * basins and ejectors are not ported yet.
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
		if (operatesOn(placedOnState) && context.getClickedFace() == Direction.UP) {
			if (level.getBlockState(placedOnPos.above(2))
				.canBeReplaced())
				context = BlockPlaceContext.at(context, placedOnPos.above(2), Direction.UP);
			else
				return InteractionResult.FAIL;
		}

		return super.place(context);
	}

	protected boolean operatesOn(BlockState placedOnState) {
		return placedOnState.is(AllBlocks.DEPOT.get());
	}

}
