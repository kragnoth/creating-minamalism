package com.simibubi.create.content.logistics.chute;

import com.simibubi.create.foundation.lib.data.Pair;

import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.transfer.ResourceHandler;
import net.neoforged.neoforge.transfer.item.ItemResource;
import net.neoforged.neoforge.transfer.transaction.SnapshotJournal;
import net.neoforged.neoforge.transfer.transaction.TransactionContext;

/**
 * Port of Create's ChuteItemHandler on the 26.1.2 transfer API: one slot, the chute's item. Inserts (up to a stack)
 * only into an empty chute; extracts from its item. The item and its position are journaled per transaction; the
 * chute is synced when the outermost transaction commits.
 */
public class ChuteItemHandler implements ResourceHandler<ItemResource> {

	private final ChuteBlockEntity blockEntity;
	private final ItemJournal journal = new ItemJournal();

	public ChuteItemHandler(ChuteBlockEntity be) {
		this.blockEntity = be;
	}

	@Override
	public int size() {
		return 1;
	}

	@Override
	public ItemResource getResource(int index) {
		return ItemResource.of(blockEntity.item);
	}

	@Override
	public long getAmountAsLong(int index) {
		return blockEntity.item.getCount();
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
		ItemStack stack = resource.toStack(amount);
		if (!blockEntity.canAcceptItem(stack))
			return 0;
		int inserted = Math.min(amount, stack.getMaxStackSize());
		journal.updateSnapshots(transaction);
		blockEntity.setItemSilently(resource.toStack(inserted));
		return inserted;
	}

	@Override
	public int extract(int index, ItemResource resource, int amount, TransactionContext transaction) {
		ItemStack item = blockEntity.item;
		if (index != 0 || item.isEmpty() || amount <= 0 || !resource.matches(item))
			return 0;
		int extracted = Math.min(amount, item.getCount());
		journal.updateSnapshots(transaction);
		blockEntity.item = item.copyWithCount(item.getCount() - extracted);
		return extracted;
	}

	private class ItemJournal extends SnapshotJournal<Pair<ItemStack, Float>> {

		@Override
		protected Pair<ItemStack, Float> createSnapshot() {
			return Pair.of(blockEntity.item.copy(), blockEntity.itemPosition.getValue());
		}

		@Override
		protected void revertToSnapshot(Pair<ItemStack, Float> snapshot) {
			blockEntity.item = snapshot.getFirst();
			blockEntity.itemPosition.startWithValue(snapshot.getSecond());
		}

		@Override
		protected void onRootCommit(Pair<ItemStack, Float> originalState) {
			blockEntity.notifyUpdate();
		}
	}

}
