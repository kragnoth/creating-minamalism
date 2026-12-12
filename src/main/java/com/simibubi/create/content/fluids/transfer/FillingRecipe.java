package com.simibubi.create.content.fluids.transfer;

import java.util.List;

import com.simibubi.create.AllRecipeTypes;
import com.simibubi.create.content.processing.recipe.ProcessingRecipeParams;
import com.simibubi.create.content.processing.recipe.StandardProcessingRecipe;
import com.simibubi.create.content.processing.sequenced.IAssemblyRecipe;

import net.minecraft.core.Holder;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.crafting.Ingredient;
import net.minecraft.world.item.crafting.SingleRecipeInput;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.material.Fluid;
import net.neoforged.neoforge.fluids.FluidStack;
import net.neoforged.neoforge.fluids.crafting.SizedFluidIngredient;

/**
 * Port of Create's FillingRecipe ({@code create:filling}): one item plus one fluid ingredient give one item. Used by
 * the spout ({@link com.simibubi.create.content.fluids.spout.FillingBySpout}) and as a sequenced assembly step.
 * JEI sub-category and required-machine hooks are not ported.
 */
public class FillingRecipe extends StandardProcessingRecipe<SingleRecipeInput> implements IAssemblyRecipe {

	public FillingRecipe(ProcessingRecipeParams params) {
		super(AllRecipeTypes.FILLING, params);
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
	protected int getMaxFluidInputCount() {
		return 1;
	}

	public SizedFluidIngredient getRequiredFluid() {
		if (fluidIngredients.isEmpty())
			throw new IllegalStateException("Filling Recipe has no fluid ingredient!");
		return fluidIngredients.get(0);
	}

	@Override
	public void addAssemblyIngredients(List<Ingredient> list) {}

	@Override
	public Component getDescriptionForAssembly() {
		List<Holder<Fluid>> fluids = fluidIngredients.get(0)
			.ingredient()
			.fluids();
		if (fluids.isEmpty())
			return Component.literal("Invalid");
		return Component.translatable("create.recipe.assembly.spout_filling_fluid",
			new FluidStack(fluids.getFirst(), 1).getHoverName()
				.getString());
	}

}
