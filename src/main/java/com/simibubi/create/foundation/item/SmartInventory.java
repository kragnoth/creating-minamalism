package com.simibubi.create.foundation.item;

import java.util.function.Consumer;

import org.jspecify.annotations.Nullable;

import com.simibubi.create.foundation.blockEntity.SmartBlockEntity;

import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.transfer.item.ItemResource;
import net.neoforged.neoforge.transfer.item.ItemStacksResourceHandler;
import net.neoforged.neoforge.transfer.transaction.Transaction;
import net.neoforged.neoforge.transfer.transaction.TransactionContext;

/**
 * Port of Create's SmartInventory on the 26.1.2 transfer API: a fixed-size item inventory with switchable insertion
 * and extraction, a custom stack size limit (optionally also for non-stackable items), and a change callback. Any
 * change syncs the owning block entity ({@code notifyUpdate}), as Create's SyncedStackHandler does.
 * <p>
 * Port changes: it is a {@link ItemStacksResourceHandler} instead of an {@code IItemHandlerModifiable}. The old
 * stack-style calls Create's code uses ({@link #insertItem}, {@link #extractItem}, {@link #getStackInSlot},
 * {@link #setStackInSlot}, {@link #getSlots}) are kept as small wrappers over transactions so ported code reads the
 * same. Saving uses {@code serialize} / {@code deserialize} (the handler's own ValueIO).
 */
public class SmartInventory extends ItemStacksResourceHandler {

	protected boolean extractionAllowed = true;
	protected boolean insertionAllowed = true;
	protected final boolean stackNonStackables;
	protected int stackSize;
	protected final SmartBlockEntity blockEntity;
	protected @Nullable Consumer<Integer> updateCallback;

	public SmartInventory(int slots, SmartBlockEntity be) {
		this(slots, be, Item.ABSOLUTE_MAX_STACK_SIZE, false);
	}

	public SmartInventory(int slots, SmartBlockEntity be, int stackSize, boolean stackNonStackables) {
		super(slots);
		this.blockEntity = be;
		this.stackSize = stackSize;
		this.stackNonStackables = stackNonStackables;
	}

	public SmartInventory withMaxStackSize(int maxStackSize) {
		stackSize = maxStackSize;
		return this;
	}

	public SmartInventory whenContentsChanged(Consumer<Integer> updateCallback) {
		this.updateCallback = updateCallback;
		return this;
	}

	public SmartInventory allowInsertion() {
		insertionAllowed = true;
		return this;
	}

	public SmartInventory allowExtraction() {
		extractionAllowed = true;
		return this;
	}

	public SmartInventory forbidInsertion() {
		insertionAllowed = false;
		return this;
	}

	public SmartInventory forbidExtraction() {
		extractionAllowed = false;
		return this;
	}

	@Override
	protected int getCapacity(int index, ItemResource resource) {
		if (resource.isEmpty())
			return stackSize;
		return stackNonStackables ? stackSize : Math.min(stackSize, resource.getMaxStackSize());
	}

	@Override
	public int insert(int index, ItemResource resource, int amount, TransactionContext transaction) {
		if (!insertionAllowed)
			return 0;
		return super.insert(index, resource, amount, transaction);
	}

	@Override
	public int extract(int index, ItemResource resource, int amount, TransactionContext transaction) {
		if (!extractionAllowed)
			return 0;
		return super.extract(index, resource, amount, transaction);
	}

	@Override
	protected void onContentsChanged(int index, ItemStack previousContents) {
		super.onContentsChanged(index, previousContents);
		if (updateCallback != null)
			updateCallback.accept(index);
		blockEntity.notifyUpdate();
	}

	// Create's IItemHandler-style helpers

	public int getSlots() {
		return size();
	}

	public ItemStack getStackInSlot(int slot) {
		return getResource(slot).toStack(getAmountAsInt(slot));
	}

	public void setStackInSlot(int slot, ItemStack stack) {
		set(slot, ItemResource.of(stack), stack.getCount());
	}

	/** Inserts into one slot; returns what did not fit. */
	public ItemStack insertItem(int slot, ItemStack stack, boolean simulate) {
		if (stack.isEmpty())
			return ItemStack.EMPTY;
		try (Transaction transaction = Transaction.openRoot()) {
			int inserted = insert(slot, ItemResource.of(stack), stack.getCount(), transaction);
			if (!simulate)
				transaction.commit();
			return inserted >= stack.getCount() ? ItemStack.EMPTY : stack.copyWithCount(stack.getCount() - inserted);
		}
	}

	/** Extracts up to {@code amount} from one slot. */
	public ItemStack extractItem(int slot, int amount, boolean simulate) {
		ItemResource resource = getResource(slot);
		int available = getAmountAsInt(slot);
		if (resource.isEmpty() || available <= 0 || amount <= 0)
			return ItemStack.EMPTY;
		try (Transaction transaction = Transaction.openRoot()) {
			int extracted = extract(slot, resource, Math.min(amount, available), transaction);
			if (!simulate)
				transaction.commit();
			return extracted <= 0 ? ItemStack.EMPTY : resource.toStack(extracted);
		}
	}

	public boolean isEmpty() {
		for (int i = 0; i < size(); i++)
			if (getAmountAsInt(i) > 0 && !getResource(i).isEmpty())
				return false;
		return true;
	}

	public void clearContent() {
		for (int i = 0; i < size(); i++)
			if (!getResource(i).isEmpty())
				setStackInSlot(i, ItemStack.EMPTY);
	}

}
