package com.simibubi.create.content.kinetics.hydrodam;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;

/**
 * Hydro dam item (NOT in Create): the cell the player aims at becomes the <b>front</b> of the dam, the
 * downstream bottom cell where the water leaves. The dam extends back towards the player, so its intake (top,
 * upstream) faces the player and its outlet (bottom, downstream) faces away.
 * <p>
 * The block itself is placed by its master (upstream bottom cell), so this item moves the placement one block
 * back, against the way the player looks, and lets the normal placement run from there.
 */
public class HydroDamBlockItem extends BlockItem {

	public HydroDamBlockItem(Block block, Properties properties) {
		super(block, properties);
	}

	@Override
	public InteractionResult place(BlockPlaceContext context) {
		Level level = context.getLevel();
		Direction facing = context.getHorizontalDirection();
		BlockPos master = HydroDamBlock.masterForFront(context.getClickedPos(), facing);
		if (level.isOutsideBuildHeight(master) || !level.getBlockState(master)
			.canBeReplaced())
			return InteractionResult.FAIL;
		return super.place(BlockPlaceContext.at(context, master, context.getClickedFace()));
	}

}
