package com.simibubi.create.foundation.item;

import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.items.IItemHandlerModifiable;
import net.neoforged.neoforge.transfer.IndexModifier;
import net.neoforged.neoforge.transfer.ResourceHandler;
import net.neoforged.neoforge.transfer.item.ItemResource;
import net.neoforged.neoforge.transfer.item.ItemUtil;
import net.neoforged.neoforge.transfer.transaction.Transaction;

/**
 * Port helper: a live {@link IItemHandlerModifiable} (Create's handler shape) over a 26.1
 * {@code ResourceHandler<ItemResource>}. Blocks in the port expose the transfer API
 * ({@code Capabilities.Item.BLOCK}); Create's mounted storage API (and the addons built on it) is written against
 * {@code IItemHandlerModifiable}, so the mounted storage code goes through this adapter. NeoForge's own
 * {@code IItemHandler.of} is read-only and deprecated for removal, which is why this class exists.
 * <p>
 * {@link #setStackInSlot} uses {@link IndexModifier} when the handler has it and otherwise empties the slot and
 * inserts the new stack, in one transaction.
 */
public class LegacyItemHandlerAdapter implements IItemHandlerModifiable {
	private final ResourceHandler<ItemResource> handler;

	private LegacyItemHandlerAdapter(ResourceHandler<ItemResource> handler) {
		this.handler = handler;
	}

	public static LegacyItemHandlerAdapter of(ResourceHandler<ItemResource> handler) {
		return new LegacyItemHandlerAdapter(handler);
	}

	/** The transfer-API handler this adapter reads and writes. */
	public ResourceHandler<ItemResource> getWrapped() {
		return handler;
	}

	@Override
	public int getSlots() {
		return handler.size();
	}

	@Override
	public ItemStack getStackInSlot(int slot) {
		return ItemUtil.getStack(handler, slot);
	}

	@Override
	@SuppressWarnings("unchecked")
	public void setStackInSlot(int slot, ItemStack stack) {
		ItemResource resource = stack.isEmpty() ? ItemResource.EMPTY : ItemResource.of(stack);
		int amount = stack.isEmpty() ? 0 : stack.getCount();
		if (handler instanceof IndexModifier<?> modifier) {
			((IndexModifier<ItemResource>) modifier).set(slot, resource, amount);
			return;
		}
		try (Transaction tx = Transaction.openRoot()) {
			ItemResource present = handler.getResource(slot);
			if (!present.isEmpty())
				handler.extract(slot, present, handler.getAmountAsInt(slot), tx);
			if (amount > 0)
				handler.insert(slot, resource, amount, tx);
			tx.commit();
		}
	}

	@Override
	public ItemStack insertItem(int slot, ItemStack stack, boolean simulate) {
		return ItemUtil.insertItemReturnRemaining(handler, slot, stack, simulate, null);
	}

	@Override
	public ItemStack extractItem(int slot, int amount, boolean simulate) {
		if (amount <= 0)
			return ItemStack.EMPTY;
		ItemResource resource = handler.getResource(slot);
		if (resource.isEmpty())
			return ItemStack.EMPTY;
		// contract of extractItem: never more than one stack
		amount = Math.min(amount, resource.getMaxStackSize());
		try (Transaction tx = Transaction.openRoot()) {
			int extracted = handler.extract(slot, resource, amount, tx);
			if (!simulate)
				tx.commit();
			return resource.toStack(extracted);
		}
	}

	@Override
	public int getSlotLimit(int slot) {
		return handler.getCapacityAsInt(slot, ItemResource.EMPTY);
	}

	@Override
	public boolean isItemValid(int slot, ItemStack stack) {
		return handler.isValid(slot, ItemResource.of(stack));
	}
}
