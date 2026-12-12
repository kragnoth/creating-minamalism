package com.simibubi.create.foundation.item;

import java.util.List;

import net.minecraft.core.BlockPos;
import net.minecraft.util.Mth;
import net.minecraft.world.Containers;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.neoforged.neoforge.transfer.ResourceHandler;
import net.neoforged.neoforge.transfer.item.ItemResource;

/**
 * The parts of Create's ItemHelper (and Catnip's item helpers) the port uses, on 26.1.2 item stacks and NeoForge's
 * transfer API. Same method names as Create so ported code reads the same.
 */
public class ItemHelper {

	/** Same item and components, and both counts fit in one stack. */
	public static boolean canItemStackAmountsStack(ItemStack a, ItemStack b) {
		return ItemStack.isSameItemSameComponents(a, b) && a.getCount() + b.getCount() <= a.getMaxStackSize();
	}

	/** Create's ItemHelper.sameItem: the same (non-empty) item, components ignored. */
	public static boolean sameItem(ItemStack a, ItemStack b) {
		return !a.isEmpty() && a.is(b.getItem());
	}

	/** Create's ItemHelper.addToList: merge into existing stacks, then append the rest. */
	public static void addToList(ItemStack stack, List<ItemStack> stacks) {
		for (ItemStack s : stacks) {
			if (!ItemStack.isSameItemSameComponents(stack, s))
				continue;
			int transferred = Math.min(s.getMaxStackSize() - s.getCount(), stack.getCount());
			s.grow(transferred);
			stack.shrink(transferred);
		}
		if (stack.getCount() > 0)
			stacks.add(stack);
	}

	/** Create's ItemHelper.dropContents, for a transfer API handler (contents are not removed from it). */
	public static void dropContents(Level level, BlockPos pos, ResourceHandler<ItemResource> handler) {
		for (int i = 0; i < handler.size(); i++) {
			ItemResource resource = handler.getResource(i);
			int amount = handler.getAmountAsInt(i);
			if (resource.isEmpty() || amount <= 0)
				continue;
			Containers.dropItemStack(level, pos.getX(), pos.getY(), pos.getZ(), resource.toStack(amount));
		}
	}

	/** Create's ItemHelper.calcRedstoneFromInventory: 0-15 from how full the slots are (empty = 0). */
	public static int calcRedstoneFromInventory(ResourceHandler<ItemResource> inv) {
		if (inv == null)
			return 0;
		int slots = inv.size();
		if (slots == 0)
			return 0;
		float fullness = 0;
		int used = 0;
		for (int slot = 0; slot < slots; slot++) {
			ItemResource resource = inv.getResource(slot);
			int amount = inv.getAmountAsInt(slot);
			if (resource.isEmpty() || amount <= 0)
				continue;
			long limit = inv.getCapacityAsLong(slot, resource);
			if (limit <= 0)
				continue;
			fullness += (float) amount / Math.min(resource.getMaxStackSize(), limit);
			used++;
		}
		if (used == 0)
			return 0;
		fullness /= slots;
		return Mth.floor(fullness * 14) + 1;
	}

}
