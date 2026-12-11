package com.simibubi.create.content.processing.basin;

import com.simibubi.create.foundation.item.SmartInventory;

import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.transfer.item.ItemResource;
import net.neoforged.neoforge.transfer.transaction.TransactionContext;

/**
 * Port of Create's BasinInventory: every item may only sit in one slot (so a recipe sees each ingredient once and
 * belts cannot overfill during the simulation pass), unless {@link #packagerMode} is on.
 * <p>
 * Port change: any content change (including extraction by hoppers and belts) tells the basin through
 * {@code onContentsChanged}, which covers Create's override of {@code extractItem}.
 */
public class BasinInventory extends SmartInventory {

	private final BasinBlockEntity basin;

	public boolean packagerMode;

	public BasinInventory(int slots, BasinBlockEntity be) {
		super(slots, be, Item.ABSOLUTE_MAX_STACK_SIZE, true);
		this.basin = be;
	}

	@Override
	public int insert(int index, ItemResource resource, int amount, TransactionContext transaction) {
		if (!packagerMode) { // Unique stack insertion only matters for belt setups
			int firstFreeSlot = -1;
			for (int i = 0; i < size(); i++) {
				ItemResource inSlot = getResource(i);
				// Only insert if no other slot already has a stack of this item
				if (i != index && !inSlot.isEmpty() && inSlot.equals(resource))
					return 0;
				if (inSlot.isEmpty() && firstFreeSlot == -1)
					firstFreeSlot = i;
			}
			// Only insert if this is the first empty slot, prevents overfilling in the simulation pass
			if (getResource(index).isEmpty() && firstFreeSlot != index)
				return 0;
		}
		return super.insert(index, resource, amount, transaction);
	}

	@Override
	protected void onContentsChanged(int index, ItemStack previousContents) {
		super.onContentsChanged(index, previousContents);
		basin.notifyChangeOfContents();
	}

}
