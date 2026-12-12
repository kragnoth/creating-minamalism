package com.simibubi.create.content.fluids.drain;

import org.jspecify.annotations.Nullable;

import com.simibubi.create.content.fluids.transfer.GenericItemEmptying;
import com.simibubi.create.content.kinetics.belt.transport.TransportedItemStack;

import net.minecraft.core.Direction;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.transfer.ResourceHandler;
import net.neoforged.neoforge.transfer.item.ItemResource;
import net.neoforged.neoforge.transfer.transaction.SnapshotJournal;
import net.neoforged.neoforge.transfer.transaction.TransactionContext;

/**
 * Port of Create's ItemDrainItemHandler on the 26.1.2 transfer API: one slot, the drain's held item, one per
 * horizontal side (the side decides which way the item travels). Inserts only into an empty drain: one item if it
 * can be emptied, else up to a stack; extracts from the held item.
 * <p>
 * The held item is journaled per transaction ({@link SnapshotJournal}); the drain is synced when the outermost
 * transaction commits.
 */
public class ItemDrainItemHandler implements ResourceHandler<ItemResource> {

	private final ItemDrainBlockEntity blockEntity;
	private final Direction side;
	private final HeldJournal journal = new HeldJournal();

	public ItemDrainItemHandler(ItemDrainBlockEntity be, Direction side) {
		this.blockEntity = be;
		this.side = side;
	}

	@Override
	public int size() {
		return 1;
	}

	@Override
	public ItemResource getResource(int index) {
		return ItemResource.of(blockEntity.getHeldItemStack());
	}

	@Override
	public long getAmountAsLong(int index) {
		return blockEntity.getHeldItemStack()
			.getCount();
	}

	@Override
	public long getCapacityAsLong(int index, ItemResource resource) {
		return Item.ABSOLUTE_MAX_STACK_SIZE;
	}

	@Override
	public boolean isValid(int index, ItemResource resource) {
		return true;
	}

	@Override
	public int insert(int index, ItemResource resource, int amount, TransactionContext transaction) {
		if (index != 0 || resource.isEmpty() || amount <= 0)
			return 0;
		if (!blockEntity.getHeldItemStack()
			.isEmpty())
			return 0;

		ItemStack stack = resource.toStack(amount);
		int inserted;
		if (amount > 1 && GenericItemEmptying.canItemBeEmptied(blockEntity.getLevel(), stack))
			inserted = 1;
		else
			inserted = Math.min(amount, stack.getMaxStackSize());

		journal.updateSnapshots(transaction);
		TransportedItemStack heldItem = new TransportedItemStack(resource.toStack(inserted));
		heldItem.prevBeltPosition = 0;
		blockEntity.setHeldItem(heldItem, side.getOpposite());
		return inserted;
	}

	@Override
	public int extract(int index, ItemResource resource, int amount, TransactionContext transaction) {
		TransportedItemStack held = blockEntity.heldItem;
		if (index != 0 || held == null || amount <= 0 || !resource.matches(held.stack))
			return 0;

		journal.updateSnapshots(transaction);
		int extracted = Math.min(amount, held.stack.getCount());
		ItemStack stack = held.stack.copy();
		stack.shrink(extracted);
		if (stack.isEmpty())
			blockEntity.heldItem = null;
		else {
			TransportedItemStack updated = held.copy();
			updated.stack = stack;
			blockEntity.heldItem = updated;
		}
		return extracted;
	}

	private class HeldJournal extends SnapshotJournal<@Nullable TransportedItemStack> {

		@Override
		protected @Nullable TransportedItemStack createSnapshot() {
			TransportedItemStack held = blockEntity.heldItem;
			return held == null ? null : held.copy();
		}

		@Override
		protected void revertToSnapshot(@Nullable TransportedItemStack snapshot) {
			blockEntity.heldItem = snapshot == null ? null : snapshot.copy();
		}

		@Override
		protected void onRootCommit(@Nullable TransportedItemStack originalState) {
			blockEntity.notifyUpdate();
		}
	}

}
