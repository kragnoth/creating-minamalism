package com.simibubi.create.content.fluids.transfer;

import com.mojang.datafixers.util.Pair;

import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.neoforged.neoforge.capabilities.Capabilities;
import net.neoforged.neoforge.fluids.FluidStack;
import net.neoforged.neoforge.transfer.ResourceHandler;
import net.neoforged.neoforge.transfer.access.ItemAccess;
import net.neoforged.neoforge.transfer.fluid.FluidResource;
import net.neoforged.neoforge.transfer.item.ItemResource;
import net.neoforged.neoforge.transfer.item.ItemStacksResourceHandler;
import net.neoforged.neoforge.transfer.transaction.Transaction;

/**
 * Port of Create's GenericItemEmptying (same API): what fluid a single item gives when emptied, and what is left
 * of it (bucket -> empty bucket).
 * <p>
 * 26.1.2 / port changes: everything goes through the item's {@code Capabilities.Fluid.ITEM} handler, run on a
 * one-item scratch inventory inside a transaction, so containers that swap item (buckets) work and a simulation
 * changes nothing. Create's special cases (potions, its own fluid items) are covered only as far as their items
 * expose that capability.
 */
public class GenericItemEmptying {

	public static boolean canItemBeEmptied(Level world, ItemStack stack) {
		return !emptyItem(world, stack, true).getFirst()
			.isEmpty();
	}

	/**
	 * Empties one item of {@code stack} (shrunk by one unless simulating).
	 *
	 * @return the fluid drained and the item left behind; {@link FluidStack#EMPTY} / {@link ItemStack#EMPTY} if the
	 *         item holds no fluid
	 */
	public static Pair<FluidStack, ItemStack> emptyItem(Level world, ItemStack stack, boolean simulate) {
		Pair<FluidStack, ItemStack> none = Pair.of(FluidStack.EMPTY, ItemStack.EMPTY);
		if (stack.isEmpty())
			return none;

		ItemStack single = stack.copyWithCount(1);
		ItemStacksResourceHandler scratch = new ItemStacksResourceHandler(1);
		scratch.set(0, ItemResource.of(single), 1);
		ResourceHandler<FluidResource> fluids =
			single.getCapability(Capabilities.Fluid.ITEM, ItemAccess.forHandlerIndex(scratch, 0));
		if (fluids == null)
			return none;

		try (Transaction transaction = Transaction.openRoot()) {
			for (int i = 0; i < fluids.size(); i++) {
				FluidResource resource = fluids.getResource(i);
				if (resource.isEmpty())
					continue;
				int drained = fluids.extract(i, resource, Integer.MAX_VALUE, transaction);
				if (drained <= 0)
					continue;
				FluidStack fluid = resource.toStack(drained);
				ItemStack container = scratch.getResource(0)
					.toStack(scratch.getAmountAsInt(0));
				if (!simulate) {
					transaction.commit();
					stack.shrink(1);
				}
				return Pair.of(fluid, container);
			}
		}
		return none;
	}

}
