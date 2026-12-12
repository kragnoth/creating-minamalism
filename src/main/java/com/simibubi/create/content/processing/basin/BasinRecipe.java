package com.simibubi.create.content.processing.basin;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

import com.simibubi.create.AllRecipeTypes;
import com.simibubi.create.content.processing.recipe.ProcessingRecipeParams;
import com.simibubi.create.content.processing.recipe.StandardProcessingRecipe;
import com.simibubi.create.foundation.blockEntity.behaviour.filtering.FilteringBehaviour;
import com.simibubi.create.foundation.blockEntity.behaviour.fluid.SmartFluidTankBehaviour;
import com.simibubi.create.foundation.blockEntity.behaviour.fluid.SmartFluidTankBehaviour.TankSegment;
import com.simibubi.create.foundation.recipe.IRecipeTypeInfo;

import net.minecraft.core.NonNullList;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.CraftingInput;
import net.minecraft.world.item.crafting.CraftingRecipe;
import net.minecraft.world.item.crafting.Ingredient;
import net.minecraft.world.item.crafting.Recipe;
import net.minecraft.world.item.crafting.RecipeInput;
import net.minecraft.world.level.Level;
import net.neoforged.neoforge.capabilities.Capabilities;
import net.neoforged.neoforge.fluids.FluidStack;
import net.neoforged.neoforge.fluids.crafting.SizedFluidIngredient;
import net.neoforged.neoforge.transfer.ResourceHandler;
import net.neoforged.neoforge.transfer.fluid.FluidResource;
import net.neoforged.neoforge.transfer.item.ItemResource;
import net.neoforged.neoforge.transfer.transaction.Transaction;

/**
 * Port of Create's BasinRecipe: the shared matching and application of basin recipes (mixing, compacting, and
 * shapeless crafting recipes run in a basin). A recipe matches when every item ingredient can take one item from a
 * slot, every fluid ingredient can be drained from a tank, the heat is right and the basin can take the outputs.
 * <p>
 * 26.1.2 / port changes:
 * <ul>
 * <li>items and fluids through the transfer API: the simulation pass only counts what is there; the real pass
 * extracts in one transaction (Create shrank tank contents directly), then hands outputs to
 * {@link BasinBlockEntity#acceptOutputs};</li>
 * <li>crafting recipes have no {@code getIngredients} / {@code getResultItem} in 26.1.2: their ingredients come from
 * {@code placementInfo()} and the result from {@code assemble} on the consumed items;</li>
 * <li>container items left behind: the crafting recipe's own remainders, or vanilla's default ones for basin
 * recipes;</li>
 * <li>the basin's recipe filter is tested in the matching pass only, after the consumed items are known (a
 * crafting recipe's result comes from {@code assemble} on them): the first item result must pass it, or the
 * first fluid result for a recipe with no item results, as Create does; an empty filter passes everything;</li>
 * <li>heated and superheated recipes read {@link BasinBlockEntity#getHeatLevel} (the blaze burner below, L5).</li>
 * </ul>
 */
public class BasinRecipe extends StandardProcessingRecipe<RecipeInput> {

	public static boolean match(BasinBlockEntity basin, Recipe<?> recipe) {
		return apply(basin, recipe, true);
	}

	public static boolean apply(BasinBlockEntity basin, Recipe<?> recipe) {
		return apply(basin, recipe, false);
	}

	/** The item ingredients of a basin or crafting recipe (one item each). */
	public static List<Ingredient> ingredientsOf(Recipe<?> recipe) {
		if (recipe instanceof BasinRecipe basinRecipe)
			return basinRecipe.getIngredients();
		return recipe.placementInfo()
			.ingredients();
	}

	private static boolean apply(BasinBlockEntity basin, Recipe<?> recipe, boolean test) {
		Level level = basin.getLevel();
		if (level == null)
			return false;
		BasinRecipe basinRecipe = recipe instanceof BasinRecipe r ? r : null;
		ResourceHandler<ItemResource> availableItems =
			level.getCapability(Capabilities.Item.BLOCK, basin.getBlockPos(), null);
		ResourceHandler<FluidResource> availableFluids =
			level.getCapability(Capabilities.Fluid.BLOCK, basin.getBlockPos(), null);

		if (availableItems == null || availableFluids == null)
			return false;

		if (basinRecipe != null && !basinRecipe.getRequiredHeat()
			.testBlazeBurner(basin.getHeatLevel()))
			return false;

		List<Ingredient> ingredients = ingredientsOf(recipe);
		List<SizedFluidIngredient> fluidIngredients =
			basinRecipe != null ? basinRecipe.getFluidIngredients() : Collections.emptyList();

		// Simulation: pick a slot for each item ingredient and a tank for each fluid ingredient
		int[] itemsFromSlot = new int[availableItems.size()];
		int[] fluidsFromTank = new int[availableFluids.size()];

		Ingredients:
		for (Ingredient ingredient : ingredients) {
			for (int slot = 0; slot < availableItems.size(); slot++) {
				ItemResource resource = availableItems.getResource(slot);
				if (resource.isEmpty() || availableItems.getAmountAsInt(slot) <= itemsFromSlot[slot])
					continue;
				if (!ingredient.test(resource.toStack()))
					continue;
				itemsFromSlot[slot]++;
				continue Ingredients;
			}
			// something wasn't found
			return false;
		}

		FluidIngredients:
		for (SizedFluidIngredient fluidIngredient : fluidIngredients) {
			int amountRequired = fluidIngredient.amount();
			for (int tank = 0; tank < availableFluids.size(); tank++) {
				FluidResource resource = availableFluids.getResource(tank);
				int available = availableFluids.getAmountAsInt(tank) - fluidsFromTank[tank];
				if (resource.isEmpty() || available <= 0)
					continue;
				FluidStack fluidStack = resource.toStack(available);
				if (!fluidIngredient.test(fluidStack))
					continue;
				fluidsFromTank[tank] += amountRequired;
				continue FluidIngredients;
			}
			// something wasn't found
			return false;
		}

		// Outputs (Create rolls them once, in the simulation pass)
		List<ItemStack> recipeOutputItems = new ArrayList<>();
		List<FluidStack> recipeOutputFluids = new ArrayList<>();
		CraftingInput consumed = consumedInput(availableItems, itemsFromSlot);

		if (test && !passesFilter(basin, recipe, basinRecipe, consumed))
			return false;

		if (basinRecipe != null) {
			recipeOutputItems.addAll(basinRecipe.rollResults(level.getRandom()));
			for (FluidStack fluidStack : basinRecipe.getFluidResults())
				if (!fluidStack.isEmpty())
					recipeOutputFluids.add(fluidStack.copy());
		} else if (recipe instanceof CraftingRecipe craftingRecipe) {
			ItemStack result = craftingRecipe.assemble(consumed);
			if (!result.isEmpty())
				recipeOutputItems.add(result);
		}
		List<ItemStack> remainders = recipe instanceof CraftingRecipe craftingRecipe
			? craftingRecipe.getRemainingItems(consumed)
			: CraftingRecipe.defaultCraftingReminder(consumed);
		for (ItemStack stack : remainders)
			if (!stack.isEmpty())
				recipeOutputItems.add(stack);

		if (!basin.acceptOutputs(recipeOutputItems, recipeOutputFluids, true))
			return false;
		if (test)
			return true;

		// Real pass: take the ingredients, then hand over the outputs
		boolean fluidsAffected = false;
		try (Transaction transaction = Transaction.openRoot()) {
			for (int slot = 0; slot < itemsFromSlot.length; slot++) {
				if (itemsFromSlot[slot] == 0)
					continue;
				ItemResource resource = availableItems.getResource(slot);
				if (availableItems.extract(slot, resource, itemsFromSlot[slot], transaction) != itemsFromSlot[slot])
					return false;
			}
			for (int tank = 0; tank < fluidsFromTank.length; tank++) {
				if (fluidsFromTank[tank] == 0)
					continue;
				FluidResource resource = availableFluids.getResource(tank);
				if (availableFluids.extract(tank, resource, fluidsFromTank[tank], transaction) != fluidsFromTank[tank])
					return false;
				fluidsAffected = true;
			}
			transaction.commit();
		}

		if (fluidsAffected) {
			forEachTank(basin.getBehaviour(SmartFluidTankBehaviour.INPUT));
			forEachTank(basin.getBehaviour(SmartFluidTankBehaviour.OUTPUT));
		}

		return basin.acceptOutputs(recipeOutputItems, recipeOutputFluids, false);
	}

	/** Create's recipe filter test in {@code match}: the recipe's (first) result against the basin's filter. */
	private static boolean passesFilter(BasinBlockEntity basin, Recipe<?> recipe, BasinRecipe basinRecipe,
		CraftingInput consumed) {
		FilteringBehaviour filter = basin.getFilter();
		if (filter == null)
			return false;

		ItemStack result = ItemStack.EMPTY;
		if (basinRecipe != null)
			result = basinRecipe.getResultItem();
		else if (recipe instanceof CraftingRecipe craftingRecipe)
			result = craftingRecipe.assemble(consumed);

		boolean filterTest = filter.test(result);
		if (basinRecipe != null && basinRecipe.getRollableResults()
			.isEmpty()
			&& !basinRecipe.getFluidResults()
				.isEmpty())
			filterTest = filter.test(basinRecipe.getFluidResults()
				.getFirst());
		return filterTest;
	}

	private static void forEachTank(SmartFluidTankBehaviour behaviour) {
		if (behaviour != null)
			behaviour.forEach(TankSegment::onFluidStackChanged);
	}

	/** One item per consumed ingredient, for crafting results and remainders (Create's getCraftingInput). */
	private static CraftingInput consumedInput(ResourceHandler<ItemResource> items, int[] itemsFromSlot) {
		NonNullList<ItemStack> inv = NonNullList.create();
		for (int slot = 0; slot < items.size(); slot++) {
			ItemResource resource = items.getResource(slot);
			if (resource.isEmpty())
				continue;
			for (int i = 0; i < itemsFromSlot[slot]; i++)
				inv.add(resource.toStack());
		}
		return CraftingInput.of(inv.size(), 1, inv);
	}

	protected BasinRecipe(IRecipeTypeInfo type, ProcessingRecipeParams params) {
		super(type, params);
	}

	public BasinRecipe(ProcessingRecipeParams params) {
		this(AllRecipeTypes.BASIN, params);
	}

	@Override
	protected int getMaxInputCount() {
		return 64;
	}

	@Override
	protected int getMaxOutputCount() {
		return 4;
	}

	@Override
	protected int getMaxFluidInputCount() {
		return 2;
	}

	@Override
	protected int getMaxFluidOutputCount() {
		return 2;
	}

	@Override
	protected boolean canRequireHeat() {
		return true;
	}

	@Override
	protected boolean canSpecifyDuration() {
		return true;
	}

	@Override
	public boolean matches(RecipeInput input, Level worldIn) {
		return false;
	}

}
