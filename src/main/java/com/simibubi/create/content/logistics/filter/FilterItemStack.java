package com.simibubi.create.content.logistics.filter;

import com.simibubi.create.content.fluids.transfer.GenericItemEmptying;
import com.simibubi.create.foundation.item.ItemHelper;

import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.neoforged.neoforge.fluids.FluidStack;

/**
 * Port of Create's FilterItemStack (same API for what is ported): a filter slot's stack, with the tests that decide
 * whether an item or a fluid passes it. An empty filter passes everything.
 * <p>
 * An item filter matches the same item (components ignored unless {@code matchNBT}); a fluid filter is the fluid the
 * filter item holds when emptied (a bucket of lava filters lava), resolved once and cached, through
 * {@link GenericItemEmptying}.
 * <p>
 * Port changes: Create's list / attribute filter items ({@code FilterItem}, {@code ListFilterItemStack},
 * {@code AttributeFilterItemStack}) and package filters are not ported yet (L2c-2), so every filter here is a plain
 * item and {@link #isFilterItem()} is always false. Create's {@code CompoundTag} (de)serialization is gone: the
 * stack is saved by the behaviour with {@code ItemStack.OPTIONAL_CODEC}.
 */
public class FilterItemStack {

	private final ItemStack filterItemStack;
	private boolean fluidExtracted;
	private FluidStack filterFluidStack;

	public static FilterItemStack of(ItemStack filter) {
		return new FilterItemStack(filter);
	}

	public static FilterItemStack empty() {
		return of(ItemStack.EMPTY);
	}

	public boolean isEmpty() {
		return filterItemStack.isEmpty();
	}

	public ItemStack item() {
		return filterItemStack;
	}

	public FluidStack fluid(Level level) {
		resolveFluid(level);
		return filterFluidStack;
	}

	/** Create: whether the filter is a list / attribute / package filter item. None are ported yet. */
	public boolean isFilterItem() {
		return false;
	}

	//

	public boolean test(Level world, ItemStack stack) {
		return test(world, stack, false);
	}

	public boolean test(Level world, FluidStack stack) {
		return test(world, stack, true);
	}

	public boolean test(Level world, ItemStack stack, boolean matchNBT) {
		if (isEmpty())
			return true;
		return testDirect(filterItemStack, stack, matchNBT);
	}

	public boolean test(Level world, FluidStack stack, boolean matchNBT) {
		if (isEmpty())
			return true;
		if (stack.isEmpty())
			return false;

		resolveFluid(world);

		if (filterFluidStack.isEmpty())
			return false;
		if (!matchNBT)
			return filterFluidStack.getFluid()
				.isSame(stack.getFluid());
		return FluidStack.isSameFluidSameComponents(filterFluidStack, stack);
	}

	/** Create: FilterItem.testDirect, for a plain item filter. */
	public static boolean testDirect(ItemStack filter, ItemStack stack, boolean matchNBT) {
		if (matchNBT)
			return ItemStack.isSameItemSameComponents(filter, stack);
		return ItemHelper.sameItem(filter, stack);
	}

	//

	private void resolveFluid(Level world) {
		if (!fluidExtracted) {
			fluidExtracted = true;
			if (GenericItemEmptying.canItemBeEmptied(world, filterItemStack))
				filterFluidStack = GenericItemEmptying.emptyItem(world, filterItemStack, true)
					.getFirst();
		}
	}

	protected FilterItemStack(ItemStack filter) {
		filterItemStack = filter;
		filterFluidStack = FluidStack.EMPTY;
		fluidExtracted = false;
	}

}
