package com.simibubi.create.content.fluids.spout;

import java.util.List;
import java.util.Optional;

import com.simibubi.create.AllRecipeTypes;
import com.simibubi.create.content.fluids.transfer.FillingRecipe;
import com.simibubi.create.content.fluids.transfer.GenericItemFilling;
import com.simibubi.create.content.processing.sequenced.SequencedAssemblyRecipe;
import com.simibubi.create.foundation.recipe.CreateRecipeAccess;

import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.RecipeHolder;
import net.minecraft.world.item.crafting.SingleRecipeInput;
import net.minecraft.world.level.Level;
import net.neoforged.neoforge.fluids.FluidStack;
import net.neoforged.neoforge.fluids.crafting.SizedFluidIngredient;

/**
 * Port of Create's FillingBySpout: sequenced assembly filling steps first, then {@code create:filling} recipes, then
 * {@link GenericItemFilling} (buckets, bottles, any fluid container item).
 * <p>
 * Port change: the port's {@code SequencedAssemblyRecipe.getRecipe} has no recipe filter, so an assembly step whose
 * fluid does not match what the spout holds is skipped here instead of inside the lookup (same result).
 */
public class FillingBySpout {

	public static boolean canItemBeFilled(Level world, ItemStack stack) {
		if (SequencedAssemblyRecipe.getRecipe(world, stack, AllRecipeTypes.FILLING.getType(), FillingRecipe.class)
			.isPresent())
			return true;
		if (!recipes(world, stack).isEmpty())
			return true;
		return GenericItemFilling.canItemBeFilled(world, stack);
	}

	public static int getRequiredAmountForItem(Level world, ItemStack stack, FluidStack availableFluid) {
		Optional<FillingRecipe> assemblyRecipe =
			SequencedAssemblyRecipe.getRecipe(world, stack, AllRecipeTypes.FILLING.getType(), FillingRecipe.class);
		if (assemblyRecipe.isPresent()) {
			SizedFluidIngredient requiredFluid = assemblyRecipe.get()
				.getRequiredFluid();
			if (requiredFluid.ingredient()
				.test(availableFluid))
				return requiredFluid.amount();
		}

		for (FillingRecipe recipe : recipes(world, stack)) {
			SizedFluidIngredient requiredFluid = recipe.getRequiredFluid();
			if (requiredFluid.ingredient()
				.test(availableFluid))
				return requiredFluid.amount();
		}
		return GenericItemFilling.getRequiredAmountForItem(world, stack, availableFluid);
	}

	/**
	 * Fills one item of {@code stack} (shrunk by one) with {@code requiredAmount} of {@code availableFluid} (shrunk
	 * by that much) and returns the result.
	 */
	public static ItemStack fillItem(Level level, int requiredAmount, ItemStack stack, FluidStack availableFluid) {
		FluidStack toFill = availableFluid.copyWithAmount(requiredAmount);

		FillingRecipe fillingRecipe =
			SequencedAssemblyRecipe.getRecipe(level, stack, AllRecipeTypes.FILLING.getType(), FillingRecipe.class)
				.filter(fr -> fr.getRequiredFluid()
					.test(toFill))
				.orElse(null);
		if (fillingRecipe == null)
			for (FillingRecipe fr : recipes(level, stack))
				if (fr.getRequiredFluid()
					.test(toFill)) {
					fillingRecipe = fr;
					break;
				}

		if (fillingRecipe != null) {
			List<ItemStack> results = fillingRecipe.rollResults(level.getRandom());
			availableFluid.shrink(requiredAmount);
			stack.shrink(1);
			return results.isEmpty() ? ItemStack.EMPTY : results.getFirst();
		}

		return GenericItemFilling.fillItem(level, requiredAmount, stack, availableFluid);
	}

	private static List<FillingRecipe> recipes(Level level, ItemStack stack) {
		SingleRecipeInput input = new SingleRecipeInput(stack);
		return CreateRecipeAccess.byType(level, AllRecipeTypes.FILLING.<FillingRecipe>type())
			.stream()
			.map(RecipeHolder::value)
			.filter(r -> r.matches(input, level))
			.toList();
	}

}
