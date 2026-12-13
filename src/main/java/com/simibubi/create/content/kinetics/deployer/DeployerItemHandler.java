package com.simibubi.create.content.kinetics.deployer;

import java.util.ArrayList;
import java.util.List;

import com.simibubi.create.foundation.blockEntity.behaviour.filtering.FilteringBehaviour;

import net.minecraft.world.InteractionHand;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.transfer.ResourceHandler;
import net.neoforged.neoforge.transfer.item.ItemResource;
import net.neoforged.neoforge.transfer.transaction.SnapshotJournal;
import net.neoforged.neoforge.transfer.transaction.TransactionContext;

/**
 * Port of Create's DeployerItemHandler on the 26.1.2 transfer API. Indices {@code 0 .. overflow-1} are the
 * deployer's overflow items (extract only), the last index is the item in the fake player's main hand
 * (insert / extract), as in Create's {@code IItemHandlerModifiable}.
 * <p>
 * Port changes: the held item and overflow list are journaled per transaction ({@link SnapshotJournal}); the block
 * entity is marked changed and synced when the outermost transaction commits (Create synced on every set). The
 * player is read from the block entity on each call instead of being cached at construction.
 */
public class DeployerItemHandler implements ResourceHandler<ItemResource> {

	private final DeployerBlockEntity be;
	private final Journal journal = new Journal();

	public DeployerItemHandler(DeployerBlockEntity be) {
		this.be = be;
	}

	private int heldIndex() {
		return be.overflowItems.size();
	}

	@Override
	public int size() {
		return 1 + be.overflowItems.size();
	}

	private ItemStack stackAt(int index) {
		if (index < 0 || index > heldIndex())
			return ItemStack.EMPTY;
		return index >= heldIndex() ? getHeld() : be.overflowItems.get(index);
	}

	@Override
	public ItemResource getResource(int index) {
		return ItemResource.of(stackAt(index));
	}

	@Override
	public long getAmountAsLong(int index) {
		return stackAt(index).getCount();
	}

	@Override
	public long getCapacityAsLong(int index, ItemResource resource) {
		return Item.ABSOLUTE_MAX_STACK_SIZE;
	}

	@Override
	public boolean isValid(int index, ItemResource resource) {
		FilteringBehaviour filteringBehaviour = be.getBehaviour(FilteringBehaviour.TYPE);
		return filteringBehaviour == null || filteringBehaviour.test(resource.toStack());
	}

	public ItemStack getHeld() {
		if (be.player == null)
			return ItemStack.EMPTY;
		return be.player.getMainHandItem();
	}

	private void set(ItemStack stack) {
		if (be.player == null)
			return;
		if (be.getLevel()
			.isClientSide())
			return;
		be.player.setItemInHand(InteractionHand.MAIN_HAND, stack);
	}

	@Override
	public int insert(int index, ItemResource resource, int amount, TransactionContext transaction) {
		if (index != heldIndex() || resource.isEmpty() || amount <= 0)
			return 0;
		if (!isValid(index, resource) || be.player == null)
			return 0;

		ItemStack held = getHeld();
		if (held.isEmpty()) {
			int inserted = Math.min(amount, resource.getMaxStackSize());
			journal.updateSnapshots(transaction);
			set(resource.toStack(inserted));
			return inserted;
		}

		if (!resource.matches(held))
			return 0;

		int space = held.getMaxStackSize() - held.getCount();
		int inserted = Math.min(space, amount);
		if (inserted <= 0)
			return 0;

		journal.updateSnapshots(transaction);
		set(held.copyWithCount(held.getCount() + inserted));
		return inserted;
	}

	@Override
	public int extract(int index, ItemResource resource, int amount, TransactionContext transaction) {
		if (amount <= 0 || resource.isEmpty())
			return 0;

		if (index < heldIndex()) {
			ItemStack itemStack = be.overflowItems.get(index);
			if (!resource.matches(itemStack))
				return 0;
			int extracted = Math.min(amount, itemStack.getCount());
			journal.updateSnapshots(transaction);
			ItemStack remaining = itemStack.copyWithCount(itemStack.getCount() - extracted);
			if (remaining.isEmpty())
				be.overflowItems.remove(index);
			else
				be.overflowItems.set(index, remaining);
			return extracted;
		}

		if (index != heldIndex())
			return 0;
		ItemStack held = getHeld();
		if (held.isEmpty() || !resource.matches(held))
			return 0;
		if (!be.filtering.getFilter()
			.isEmpty() && be.filtering.test(held))
			return 0;

		int extracted = Math.min(amount, held.getCount());
		journal.updateSnapshots(transaction);
		set(held.copyWithCount(held.getCount() - extracted));
		return extracted;
	}

	private record Snapshot(ItemStack held, List<ItemStack> overflow) {
	}

	private class Journal extends SnapshotJournal<Snapshot> {

		@Override
		protected Snapshot createSnapshot() {
			return new Snapshot(getHeld().copy(), be.overflowItems.stream()
				.map(ItemStack::copy)
				.toList());
		}

		@Override
		protected void revertToSnapshot(Snapshot snapshot) {
			set(snapshot.held()
				.copy());
			be.overflowItems = new ArrayList<>(snapshot.overflow());
		}

		@Override
		protected void onRootCommit(Snapshot originalState) {
			be.setChanged();
			be.sendData();
		}
	}

}
