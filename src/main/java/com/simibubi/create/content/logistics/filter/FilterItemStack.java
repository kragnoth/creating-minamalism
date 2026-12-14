package com.simibubi.create.content.logistics.filter;

import java.util.ArrayList;
import java.util.List;

import com.mojang.datafixers.util.Pair;
import com.simibubi.create.AllDataComponents;
import com.simibubi.create.content.fluids.transfer.GenericItemEmptying;
import com.simibubi.create.content.logistics.item.filter.attribute.ItemAttribute;

import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.neoforged.neoforge.fluids.FluidStack;
import net.neoforged.neoforge.items.ItemStackHandler;

/**
 * Port of Create's FilterItemStack: a filter slot's stack, with the tests that decide whether an item or a fluid
 * passes it. An empty filter passes everything. List and attribute filter items wrap themselves
 * ({@link ListFilterItemStack}, {@link AttributeFilterItemStack}); anything else is a plain item / fluid filter.
 * <p>
 * Port changes: the package filter ({@code PackageFilterItemStack}) is left out (packages are not ported). Create's
 * {@code CompoundTag} (de)serialization is gone: the stack is saved by the behaviour with
 * {@code ItemStack.OPTIONAL_CODEC}.
 */
public class FilterItemStack {
	private final ItemStack filterItemStack;
	private boolean fluidExtracted;
	private FluidStack filterFluidStack;

	public static FilterItemStack of(ItemStack filter) {
		if (!filter.isComponentsPatchEmpty() && filter.getItem() instanceof FilterItem item) {
			return item.makeStackWrapper(filter);
		}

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

	public boolean isFilterItem() {
		return filterItemStack.getItem() instanceof FilterItem;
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
		return FilterItem.testDirect(filterItemStack, stack, matchNBT);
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

	/** Port: kept from the earlier stub for callers that test a plain item filter directly. */
	public static boolean testDirect(ItemStack filter, ItemStack stack, boolean matchNBT) {
		return FilterItem.testDirect(filter, stack, matchNBT);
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

	public static class ListFilterItemStack extends FilterItemStack {

		public List<FilterItemStack> containedItems;
		public boolean shouldRespectNBT;
		public boolean isBlacklist;

		public ListFilterItemStack(ItemStack filter) {
			super(filter);

			containedItems = new ArrayList<>();
			ItemStackHandler items = ((ListFilterItem) filter.getItem()).getFilterItemHandler(filter);
			for (int i = 0; i < items.getSlots(); i++) {
				ItemStack stackInSlot = items.getStackInSlot(i);
				if (!stackInSlot.isEmpty())
					containedItems.add(FilterItemStack.of(stackInSlot));
			}

			shouldRespectNBT = filter.getOrDefault(AllDataComponents.FILTER_ITEMS_RESPECT_NBT, false);
			isBlacklist = filter.getOrDefault(AllDataComponents.FILTER_ITEMS_BLACKLIST, false);
		}

		@Override
		public boolean test(Level world, ItemStack stack, boolean matchNBT) {
			for (FilterItemStack filterItemStack : containedItems)
				if (filterItemStack.test(world, stack, shouldRespectNBT))
					return !isBlacklist;
			return isBlacklist;
		}

		@Override
		public boolean test(Level world, FluidStack stack, boolean matchNBT) {
			for (FilterItemStack filterItemStack : containedItems)
				if (filterItemStack.test(world, stack, shouldRespectNBT))
					return !isBlacklist;
			return isBlacklist;
		}

	}

	public static class AttributeFilterItemStack extends FilterItemStack {
		public AttributeFilterWhitelistMode whitelistMode;
		public List<Pair<ItemAttribute, Boolean>> attributeTests;

		public AttributeFilterItemStack(ItemStack filter) {
			super(filter);
			boolean defaults = !filter.has(AllDataComponents.ATTRIBUTE_FILTER_MATCHED_ATTRIBUTES);

			attributeTests = new ArrayList<>();
			whitelistMode = filter.getOrDefault(AllDataComponents.ATTRIBUTE_FILTER_WHITELIST_MODE, AttributeFilterWhitelistMode.WHITELIST_DISJ);

			List<ItemAttribute.ItemAttributeEntry> attributes = defaults ? new ArrayList<>()
				: filter.get(AllDataComponents.ATTRIBUTE_FILTER_MATCHED_ATTRIBUTES);
			//noinspection DataFlowIssue
			for (ItemAttribute.ItemAttributeEntry attributeEntry : attributes) {
				ItemAttribute attribute = attributeEntry.attribute();
				if (attribute != null)
					attributeTests.add(Pair.of(attribute, attributeEntry.inverted()));
			}
		}

		@Override
		public boolean test(Level world, FluidStack stack, boolean matchNBT) {
			return false;
		}

		@Override
		public boolean test(Level world, ItemStack stack, boolean matchNBT) {
			for (Pair<ItemAttribute, Boolean> test : attributeTests) {
				ItemAttribute attribute = test.getFirst();
				boolean inverted = test.getSecond();
				boolean matches = attribute.appliesTo(stack, world) != inverted;

				if (matches) {
					switch (whitelistMode) {
						case BLACKLIST -> {
							return false;
						}
						case WHITELIST_CONJ -> {
							continue;
						}
						case WHITELIST_DISJ -> {
							return true;
						}
					}
				} else {
					switch (whitelistMode) {
						case BLACKLIST, WHITELIST_DISJ -> {
							continue;
						}
						case WHITELIST_CONJ -> {
							return false;
						}
					}
				}
			}

			return switch (whitelistMode) {
				case BLACKLIST, WHITELIST_CONJ -> true;
				case WHITELIST_DISJ -> false;
			};

		}

	}
}
