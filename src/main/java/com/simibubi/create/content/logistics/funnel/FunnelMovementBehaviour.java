package com.simibubi.create.content.logistics.funnel;

import java.util.List;
import java.util.function.Predicate;

import com.simibubi.create.api.behaviour.movement.MovementBehaviour;
import com.simibubi.create.content.contraptions.behaviour.MovementContext;
import com.simibubi.create.content.logistics.filter.FilterItemStack;
import com.simibubi.create.foundation.item.ItemHelper;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

import net.neoforged.neoforge.items.IItemHandler;
import net.neoforged.neoforge.items.ItemHandlerHelper;

public class FunnelMovementBehaviour implements MovementBehaviour {

	private final boolean hasFilter;

	public static FunnelMovementBehaviour andesite() {
		return new FunnelMovementBehaviour(false);
	}

	public static FunnelMovementBehaviour brass() {
		return new FunnelMovementBehaviour(true);
	}

	private FunnelMovementBehaviour(boolean hasFilter) {
		this.hasFilter = hasFilter;
	}

	@Override
	public Vec3 getActiveAreaOffset(MovementContext context) {
		Direction facing = FunnelBlock.getFunnelFacing(context.state);
		Vec3 vec = Vec3.atLowerCornerOf(facing.getUnitVec3i());
		if (facing != Direction.UP)
			return vec.scale(context.state.getValue(FunnelBlock.EXTRACTING) ? .15 : .65);

		return vec.scale(.65);
	}

	@Override
	public void visitNewPosition(MovementContext context, BlockPos pos) {
		MovementBehaviour.super.visitNewPosition(context, pos);

		if (context.state.getValue(FunnelBlock.EXTRACTING))
			extract(context, pos);
		else
			succ(context, pos);

	}

	private void extract(MovementContext context, BlockPos pos) {
		Level world = context.world;

		Vec3 entityPos = context.position;
		if (context.state.getValue(FunnelBlock.FACING) != Direction.DOWN)
			entityPos = entityPos.add(0, -.5f, 0);

		if (!world.getBlockState(pos)
			.getCollisionShape(world, pos)
			.isEmpty())
			return;

		if (!world.getEntitiesOfClass(ItemEntity.class, new AABB(BlockPos.containing(entityPos)))
			.isEmpty())
			return;

		FilterItemStack filter = context.getFilterFromBE();
		int filterAmount = context.blockEntityData.getIntOr("FilterAmount", 0);
		boolean upTo = context.blockEntityData.getBooleanOr("UpTo", false);
		filterAmount = hasFilter ? filterAmount : 1;

		ItemStack extract = extract(context.contraption.getStorage().getAllItems(), s -> filter.test(world, s), upTo,
			filterAmount);

		if (extract.isEmpty())
			return;

		if (world.isClientSide())
			return;

		ItemEntity entity = new ItemEntity(world, entityPos.x, entityPos.y, entityPos.z, extract);
		entity.setDeltaMovement(Vec3.ZERO);
		entity.setPickUpDelay(5);
		world.playSound(null, pos, SoundEvents.ITEM_PICKUP, SoundSource.BLOCKS, 1 / 16f, .1f);
		world.addFreshEntity(entity);
	}

	/**
	 * Create's {@code ItemHelper.extract(inv, test, mode, amount, false)} on the contraption's legacy
	 * {@link IItemHandler} ({@code ItemHelper.extract} takes the transfer API here): one kind of item (the first the
	 * test accepts), gathered from every slot, at most {@code amount} and at most one stack. {@code upTo} false =
	 * Create's EXACTLY: nothing is taken unless the full amount is there; the next kind is tried then.
	 */
	private static ItemStack extract(IItemHandler inv, Predicate<ItemStack> test, boolean upTo, int amount) {
		if (amount <= 0)
			return ItemStack.EMPTY;
		Predicate<ItemStack> currentTest = test;

		while (true) {
			ItemStack kind = ItemStack.EMPTY;
			for (int slot = 0; slot < inv.getSlots(); slot++) {
				ItemStack inSlot = inv.getStackInSlot(slot);
				if (!inSlot.isEmpty() && currentTest.test(inSlot)) {
					kind = inSlot.copyWithCount(1);
					break;
				}
			}
			if (kind.isEmpty())
				return ItemStack.EMPTY;

			int limit = Math.min(amount, kind.getMaxStackSize());
			int available = 0;
			for (int slot = 0; slot < inv.getSlots() && available < limit; slot++) {
				ItemStack inSlot = inv.getStackInSlot(slot);
				if (ItemStack.isSameItemSameComponents(inSlot, kind))
					available += inSlot.getCount();
			}

			if (available >= limit || (upTo && available > 0)) {
				int toTake = Math.min(available, limit);
				ItemStack taken = ItemStack.EMPTY;
				for (int slot = 0; slot < inv.getSlots() && toTake > 0; slot++) {
					if (!ItemStack.isSameItemSameComponents(inv.getStackInSlot(slot), kind))
						continue;
					ItemStack part = inv.extractItem(slot, toTake, false);
					if (part.isEmpty())
						continue;
					taken = taken.isEmpty() ? part : taken.copyWithCount(taken.getCount() + part.getCount());
					toTake -= part.getCount();
				}
				if (!taken.isEmpty())
					return taken;
			}

			final ItemStack tried = kind;
			Predicate<ItemStack> previous = currentTest;
			currentTest = s -> !ItemStack.isSameItemSameComponents(s, tried) && previous.test(s);
		}
	}

	private void succ(MovementContext context, BlockPos pos) {
		Level world = context.world;
		List<Entity> items = world.getEntities((Entity) null, new AABB(pos),
			e -> e instanceof ItemEntity); // P1: add `|| e instanceof PackageEntity` when packages are ported
		FilterItemStack filter = context.getFilterFromBE();

		for (Entity entity : items) {
			if (!entity.isAlive())
				continue;
			ItemStack toInsert = ItemHelper.fromItemEntity(entity);
			if (!filter.test(context.world, toInsert))
				continue;
			ItemStack remainder =
				ItemHandlerHelper.insertItemStacked(context.contraption.getStorage().getAllItems(), toInsert, false);
			if (remainder.getCount() == toInsert.getCount())
				continue;
			if (remainder.isEmpty()) {
				entity.discard();
				continue;
			}

			if (entity instanceof ItemEntity item)
				item.setItem(remainder);
		}
	}

}
