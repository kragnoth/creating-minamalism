package com.simibubi.create.content.kinetics.hydrodam;

import org.jspecify.annotations.Nullable;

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
 * Housing item: clicking any cell of a hydro dam or housing places the new housing directly beside that
 * segment, lined up cell for cell and facing the same way. The side is the clicked end face; for a click on
 * the top, upstream or downstream face it is the half of the face that was clicked. Elsewhere it places
 * normally: the aimed cell becomes the front (downstream bottom cell) and the housing extends back towards
 * the player, like the dam ({@link HydroDamBlockItem}); facing is the way the player looks, or snapped to an
 * adjacent master.
 */
public class HydroDamHousingBlockItem extends BlockItem {

	public HydroDamHousingBlockItem(Block block, Properties properties) {
		super(block, properties);
	}

	@Override
	public InteractionResult place(BlockPlaceContext context) {
		Level level = context.getLevel();
		BlockPos clicked = context.getClickedPos()
			.relative(context.getClickedFace()
				.getOpposite());
		// When the clicked block itself is replaceable, getClickedPos() is that block.
		if (context.replacingClickedOnBlock())
			clicked = context.getClickedPos();

		BlockState clickedState = level.getBlockState(clicked);
		BlockPos master = masterOf(clicked, clickedState);
		if (master == null)
			return placeFrontAt(context);

		Direction facing = HydroDamHousingBlock.masterFacing(level.getBlockState(master));
		if (facing == null)
			return placeFrontAt(context);

		Direction across = facing.getClockWise();
		Direction side;
		Direction face = context.getClickedFace();
		if (face.getAxis() == across.getAxis()) {
			side = face;
		} else {
			// Which half of the clicked face along the width axis
			double hit = context.getClickLocation()
				.get(across.getAxis()) - clicked.get(across.getAxis()) - .5;
			side = hit * across.getAxisDirection()
				.getStep() >= 0 ? across : across.getOpposite();
		}

		BlockPos target = master.relative(side);
		if (!level.getBlockState(target)
			.canBeReplaced())
			return InteractionResult.FAIL;
		return super.place(BlockPlaceContext.at(context, target, side));
	}

	/** Normal placement with the aimed cell as the front: the master goes one block back, against the look direction. */
	private InteractionResult placeFrontAt(BlockPlaceContext context) {
		Level level = context.getLevel();
		BlockPos master = HydroDamHousingBlock.masterForFront(context.getClickedPos(), context.getHorizontalDirection());
		if (level.isOutsideBuildHeight(master) || !level.getBlockState(master)
			.canBeReplaced())
			return InteractionResult.FAIL;
		return super.place(BlockPlaceContext.at(context, master, context.getClickedFace()));
	}

	/** Master position of a dam / housing cell, or null if the state is neither. */
	private static @Nullable BlockPos masterOf(BlockPos pos, BlockState state) {
		if (state.is(AllBlocks.HYDRO_DAM.get()) || state.is(AllBlocks.HYDRO_DAM_HOUSING.get()))
			return pos;
		if (state.is(AllBlocks.HYDRO_DAM_STRUCTURE.get()))
			return HydroDamStructuralBlock.getMaster(pos, state);
		if (state.is(AllBlocks.HYDRO_DAM_HOUSING_STRUCTURE.get()))
			return HydroDamHousingStructuralBlock.getMaster(pos, state);
		return null;
	}

}
