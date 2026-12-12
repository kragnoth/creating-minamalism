package com.simibubi.create.content.logistics.chute;

import com.simibubi.create.foundation.block.ProperWaterloggedBlock;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;

/**
 * Port of Create's ChuteItem: clicking the side of a chute places a diagonal chute one block up (or turns the
 * vertical chute already there diagonal). Sneak to place normally.
 */
public class ChuteItem extends BlockItem {

	public ChuteItem(Block block, Properties properties) {
		super(block, properties);
	}

	@Override
	public InteractionResult place(BlockPlaceContext context) {
		Direction face = context.getClickedFace();
		BlockPos placedOnPos = context.getClickedPos()
			.relative(face.getOpposite());
		Level world = context.getLevel();
		BlockState placedOnState = world.getBlockState(placedOnPos);

		if (!AbstractChuteBlock.isChute(placedOnState) || context.isSecondaryUseActive())
			return super.place(context);
		if (face.getAxis()
			.isVertical())
			return super.place(context);

		BlockPos correctPos = context.getClickedPos()
			.above();

		BlockState blockState = world.getBlockState(correctPos);
		if (blockState.canBeReplaced())
			context = BlockPlaceContext.at(context, correctPos, face);
		else {
			if (!(blockState.getBlock() instanceof ChuteBlock block) || world.isClientSide())
				return InteractionResult.FAIL;
			if (block.getFacing(blockState) == Direction.DOWN) {
				world.setBlockAndUpdate(correctPos,
					ProperWaterloggedBlock.withWater(world,
						block.updateChuteState(blockState.setValue(ChuteBlock.FACING, face),
							world.getBlockState(correctPos.above()), world, correctPos),
						correctPos));
				return InteractionResult.SUCCESS;
			}
			return InteractionResult.FAIL;
		}

		return super.place(context);
	}

}
