package com.simibubi.create.content.fluids.transfer;

import com.simibubi.create.AllRecipeTypes;
import com.simibubi.create.content.processing.recipe.ProcessingRecipeParams;
import com.simibubi.create.content.processing.recipe.StandardProcessingRecipe;

import net.minecraft.world.item.crafting.SingleRecipeInput;
import net.minecraft.world.level.Level;
import net.neoforged.neoforge.fluids.FluidStack;

/**
 * Port of Create's EmptyingRecipe ({@code create:emptying}): one item gives an item and a fluid. Looked up first by
 * {@link GenericItemEmptying} (item drain, basin, hand emptying), before the item's own fluid capability.
 */
public class EmptyingRecipe extends StandardProcessingRecipe<SingleRecipeInput> {

	public EmptyingRecipe(ProcessingRecipeParams params) {
		super(AllRecipeTypes.EMPTYING, params);
	}

	@Override
	public boolean matches(SingleRecipeInput inv, Level level) {
		if (inv.isEmpty())
			return false;
		return ingredients.get(0)
			.test(inv.getItem(0));
	}

	@Override
	protected int getMaxInputCount() {
		return 1;
	}

	@Override
	protected int getMaxOutputCount() {
		return 1;
	}

	@Override
	protected int getMaxFluidOutputCount() {
		return 1;
	}

	public FluidStack getResultingFluid() {
		if (getFluidResults().isEmpty())
			throw new IllegalStateException("Emptying Recipe has no fluid output!");
		return getFluidResults().get(0);
	}

}
