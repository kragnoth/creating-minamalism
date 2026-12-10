package com.simibubi.create.content.logistics.depot;

import org.jspecify.annotations.Nullable;

import com.simibubi.create.content.kinetics.belt.behaviour.DirectBeltInputBehaviour;
import com.simibubi.create.content.kinetics.belt.transport.TransportedItemStack;
import com.simibubi.create.foundation.blockEntity.behaviour.BlockEntityBehaviour;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;

/**
 * Port of Create's SharedDepotBlockMethods (depot and, later, ejector): right-click take / put down, items landing on
 * top, comparator output.
 * <p>
 * Port addition (phase C, kept): a held item that a deployer could apply to the depot's item is applied by hand
 * ({@link DepotManualApplication}) instead of swapping the items. Not ported: package entities, the mechanical arm
 * exception.
 */
public class SharedDepotBlockMethods {

	protected static @Nullable DepotBehaviour get(BlockGetter worldIn, BlockPos pos) {
		return BlockEntityBehaviour.get(worldIn, pos, DepotBehaviour.TYPE);
	}

	public static InteractionResult onUse(ItemStack stack, BlockState state, Level level, BlockPos pos, Player player,
		InteractionHand hand, BlockHitResult ray) {
		if (ray.getDirection() != Direction.UP)
			return InteractionResult.TRY_WITH_EMPTY_HAND;
		if (level.isClientSide())
			return InteractionResult.SUCCESS;

		DepotBehaviour behaviour = get(level, pos);
		if (behaviour == null)
			return InteractionResult.TRY_WITH_EMPTY_HAND;
		if (!behaviour.canAcceptItems.get())
			return InteractionResult.SUCCESS;

		// Port addition: work the item on the depot by hand
		if (!stack.isEmpty() && DepotManualApplication.tryApply(level, pos, behaviour, player, hand, stack)) {
			behaviour.blockEntity.notifyUpdate();
			return InteractionResult.SUCCESS;
		}

		boolean wasEmptyHanded = stack.isEmpty();

		ItemStack mainItemStack = behaviour.getHeldItemStack();
		if (!mainItemStack.isEmpty()) {
			player.getInventory()
				.placeItemBackInInventory(mainItemStack);
			behaviour.removeHeldItem();
			level.playSound(null, pos, SoundEvents.ITEM_PICKUP, SoundSource.PLAYERS, .2f,
				1f + level.getRandom()
					.nextFloat());
		}
		DepotBehaviour.OutputBuffer outputs = behaviour.processingOutputBuffer;
		for (int i = 0; i < outputs.getSlots(); i++)
			player.getInventory()
				.placeItemBackInInventory(outputs.extractItem(i, Item.ABSOLUTE_MAX_STACK_SIZE));

		if (!wasEmptyHanded) {
			TransportedItemStack transported = new TransportedItemStack(stack);
			transported.insertedFrom = player.getDirection();
			transported.prevBeltPosition = .25f;
			transported.beltPosition = .25f;
			behaviour.setHeldItem(transported);
			player.setItemInHand(hand, ItemStack.EMPTY);
			// Create: AllSoundEvents.DEPOT_SLIDE
			level.playSound(null, pos, SoundEvents.SAND_BREAK, SoundSource.BLOCKS, .125f, 1.5f);
		}

		behaviour.blockEntity.notifyUpdate();
		return InteractionResult.SUCCESS;
	}

	public static void onLanded(BlockGetter worldIn, Entity entityIn) {
		if (!(entityIn instanceof ItemEntity itemEntity))
			return;
		ItemStack asItem = itemEntity.getItem();
		if (asItem.isEmpty())
			return;
		if (entityIn.level()
			.isClientSide())
			return;

		BlockPos pos = entityIn.blockPosition();
		DirectBeltInputBehaviour inputBehaviour =
			BlockEntityBehaviour.get(worldIn, pos, DirectBeltInputBehaviour.TYPE);
		if (inputBehaviour == null)
			return;

		ItemStack remainder = inputBehaviour.handleInsertion(asItem, Direction.DOWN, false);
		itemEntity.setItem(remainder);
		if (remainder.isEmpty())
			entityIn.discard();
	}

	public static int getComparatorInputOverride(BlockState blockState, Level worldIn, BlockPos pos) {
		DepotBehaviour depotBehaviour = get(worldIn, pos);
		if (depotBehaviour == null)
			return 0;
		float f = depotBehaviour.getPresentStackSize();
		int max = depotBehaviour.maxStackSize.get();
		int limit = max == 0 ? Item.ABSOLUTE_MAX_STACK_SIZE : max;
		ItemStack held = depotBehaviour.getHeldItemStack();
		if (!held.isEmpty())
			limit = Math.min(limit, held.getMaxStackSize());
		f = f / limit;
		return Mth.clamp(Mth.floor(f * 14.0F) + (f > 0 ? 1 : 0), 0, 15);
	}

}
