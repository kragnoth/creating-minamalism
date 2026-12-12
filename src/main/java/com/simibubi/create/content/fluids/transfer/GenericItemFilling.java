package com.simibubi.create.content.fluids.transfer;

import org.jspecify.annotations.Nullable;

import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.alchemy.PotionContents;
import net.minecraft.world.item.alchemy.Potions;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.material.Fluid;
import net.minecraft.world.level.material.Fluids;
import net.neoforged.neoforge.capabilities.Capabilities;
import net.neoforged.neoforge.fluids.FluidStack;
import net.neoforged.neoforge.transfer.ResourceHandler;
import net.neoforged.neoforge.transfer.access.ItemAccess;
import net.neoforged.neoforge.transfer.fluid.FluidResource;
import net.neoforged.neoforge.transfer.item.ItemResource;
import net.neoforged.neoforge.transfer.item.ItemStacksResourceHandler;
import net.neoforged.neoforge.transfer.transaction.Transaction;

/**
 * Port of Create's GenericItemFilling (same API): filling a single item with fluid when no filling recipe applies.
 * <p>
 * 26.1.2 / port changes: everything goes through the item's {@code Capabilities.Fluid.ITEM} handler, run on a
 * one-item scratch inventory inside a transaction (as {@link GenericItemEmptying}), so containers that swap item
 * (buckets) work and a simulation changes nothing. Create's {@code isFluidHandlerValid} check is not needed:
 * NeoForge only attaches its bucket handler to plain {@code BucketItem}s. A glass bottle and water give a water
 * bottle (250 mB) as in Create; potion and tea bottles wait for Create's potion and tea fluids.
 */
public class GenericItemFilling {

	/** Create's water bottle amount (PotionFluidHandler.getRequiredAmountForFilledBottle). */
	public static final int BOTTLE_AMOUNT = 250;

	public static boolean canItemBeFilled(Level world, ItemStack stack) {
		if (stack.getItem() == Items.GLASS_BOTTLE)
			return true;
		if (stack.getItem() == Items.MILK_BUCKET)
			return false;

		Scratch scratch = Scratch.of(stack);
		if (scratch == null)
			return false;
		ResourceHandler<FluidResource> fluids = scratch.fluids;
		for (int i = 0; i < fluids.size(); i++) {
			FluidResource resource = fluids.getResource(i);
			if (resource.isEmpty() || fluids.getAmountAsLong(i) < fluids.getCapacityAsLong(i, resource))
				return true;
		}
		return false;
	}

	/**
	 * How much of {@code availableFluid} one item takes, or -1 if it takes none. Containers that only take a full
	 * amount (buckets) report that amount even when less is available, so the spout waits for it, as Create does.
	 */
	public static int getRequiredAmountForItem(Level world, ItemStack stack, FluidStack availableFluid) {
		if (availableFluid.isEmpty())
			return -1;
		if (stack.getItem() == Items.GLASS_BOTTLE)
			return canFillGlassBottleInternally(availableFluid) ? BOTTLE_AMOUNT : -1;

		Scratch scratch = Scratch.of(stack);
		if (scratch == null)
			return -1;
		FluidResource resource = FluidResource.of(availableFluid);
		int filled = scratch.simulateInsert(resource, availableFluid.getAmount());
		if (filled > 0)
			return filled;
		// Nothing fits with what is there: a container that needs more (a bucket needs 1000)
		filled = scratch.simulateInsert(resource, Integer.MAX_VALUE);
		return filled > 0 ? filled : -1;
	}

	private static boolean canFillGlassBottleInternally(FluidStack availableFluid) {
		Fluid fluid = availableFluid.getFluid();
		return fluid.isSame(Fluids.WATER);
	}

	/**
	 * Fills one item of {@code stack} (shrunk by one) with {@code requiredAmount} of {@code availableFluid} (shrunk by
	 * that much) and returns the filled item.
	 */
	public static ItemStack fillItem(Level world, int requiredAmount, ItemStack stack, FluidStack availableFluid) {
		FluidStack toFill = availableFluid.copyWithAmount(requiredAmount);
		availableFluid.shrink(requiredAmount);

		if (stack.getItem() == Items.GLASS_BOTTLE && canFillGlassBottleInternally(toFill)) {
			stack.shrink(1);
			return PotionContents.createItemStack(Items.POTION, Potions.WATER);
		}

		Scratch scratch = Scratch.of(stack);
		if (scratch == null)
			return ItemStack.EMPTY;
		try (Transaction transaction = Transaction.openRoot()) {
			scratch.fluids.insert(FluidResource.of(toFill), toFill.getAmount(), transaction);
			transaction.commit();
		}
		stack.shrink(1);
		return scratch.container();
	}

	/** One item in a one-slot inventory, with its fluid handler. */
	private record Scratch(ItemStacksResourceHandler inventory, ResourceHandler<FluidResource> fluids) {

		static @Nullable Scratch of(ItemStack stack) {
			if (stack.isEmpty())
				return null;
			ItemStack single = stack.copyWithCount(1);
			ItemStacksResourceHandler inventory = new ItemStacksResourceHandler(1);
			inventory.set(0, ItemResource.of(single), 1);
			ResourceHandler<FluidResource> fluids =
				single.getCapability(Capabilities.Fluid.ITEM, ItemAccess.forHandlerIndex(inventory, 0));
			return fluids == null ? null : new Scratch(inventory, fluids);
		}

		int simulateInsert(FluidResource resource, int amount) {
			try (Transaction transaction = Transaction.openRoot()) {
				return fluids.insert(resource, amount, transaction);
			}
		}

		ItemStack container() {
			return inventory.getResource(0)
				.toStack(inventory.getAmountAsInt(0));
		}
	}

}
