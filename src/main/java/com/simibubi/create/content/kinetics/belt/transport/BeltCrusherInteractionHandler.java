package com.simibubi.create.content.kinetics.belt.transport;

import com.simibubi.create.content.kinetics.belt.BeltHelper;
import com.simibubi.create.content.kinetics.crusher.CrushingWheelControllerBlock;
import com.simibubi.create.content.kinetics.crusher.CrushingWheelControllerBlockEntity;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.util.Mth;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.neoforged.neoforge.transfer.item.ItemUtil;

/**
 * Port of Create's BeltCrusherInteractionHandler: horizontal crushing wheels (a controller directly above the belt
 * that faces the belt's direction of travel) take the item in as it crosses the middle of that segment. The item
 * waits there until the controller has room.
 * <p>
 * 26.1.2 / port changes: insertion goes through the transfer API ({@code ItemUtil.insertItemReturnRemaining} into
 * the controller's {@code ProcessingInventory}); the client only holds the item at the entry point and leaves the
 * insertion to the server (the result is synced).
 */
public class BeltCrusherInteractionHandler {

	public static boolean checkForCrushers(BeltInventory beltInventory, TransportedItemStack currentItem,
		float nextOffset) {
		boolean beltMovementPositive = beltInventory.beltMovementPositive;
		int firstUpcomingSegment = (int) Math.floor(currentItem.beltPosition);
		int step = beltMovementPositive ? 1 : -1;
		firstUpcomingSegment = Mth.clamp(firstUpcomingSegment, 0, beltInventory.belt.beltLength - 1);

		for (int segment = firstUpcomingSegment; beltMovementPositive ? segment <= nextOffset
			: segment + 1 >= nextOffset; segment += step) {
			BlockPos crusherPos = BeltHelper.getPositionForOffset(beltInventory.belt, segment)
				.above();
			Level world = beltInventory.belt.getLevel();
			BlockState crusherState = world.getBlockState(crusherPos);
			if (!(crusherState.getBlock() instanceof CrushingWheelControllerBlock))
				continue;
			Direction crusherFacing = crusherState.getValue(CrushingWheelControllerBlock.FACING);
			Direction movementFacing = beltInventory.belt.getMovementFacing();
			if (crusherFacing != movementFacing)
				continue;

			float crusherEntry = segment + .5f;
			crusherEntry += .399f * (beltMovementPositive ? -1 : 1);
			float postCrusherEntry = crusherEntry + .799f * (!beltMovementPositive ? -1 : 1);

			boolean hasCrossed = nextOffset > crusherEntry && nextOffset < postCrusherEntry && beltMovementPositive
				|| nextOffset < crusherEntry && nextOffset > postCrusherEntry && !beltMovementPositive;
			if (!hasCrossed)
				return false;
			currentItem.beltPosition = crusherEntry;

			if (world.isClientSide())
				return true;

			BlockEntity be = world.getBlockEntity(crusherPos);
			if (!(be instanceof CrushingWheelControllerBlockEntity crusherBE))
				return true;

			ItemStack toInsert = currentItem.stack.copy();
			ItemStack remainder = ItemUtil.insertItemReturnRemaining(crusherBE.inventory, toInsert, false, null);
			if (ItemStack.matches(toInsert, remainder))
				return true;

			currentItem.stack = remainder;
			beltInventory.belt.notifyUpdate();
			return true;
		}

		return false;
	}

}
