package com.simibubi.create.content.equipment.sandPaper;

import java.util.Optional;

import com.simibubi.create.AllRecipeTypes;
import com.simibubi.create.content.processing.recipe.ProcessingRecipeParams;
import com.simibubi.create.content.processing.recipe.StandardProcessingRecipe;
import com.simibubi.create.foundation.recipe.CreateRecipeAccess;

import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.RecipeHolder;
import net.minecraft.world.item.crafting.SingleRecipeInput;
import net.minecraft.world.level.Level;

/**
 * Port of Create's SandPaperPolishingRecipe ("create:sandpaper_polishing"): one item in, one item out.
 * <p>
 * 26.1.2 / port changes: recipes are looked up through {@link CreateRecipeAccess} (server recipes, or the synced
 * client copy, see {@code Create#onDatapackSync}) instead of {@code Level#getRecipeManager}; {@code assemble}
 * takes no registry access. Create's unused {@code Vec3} / sandpaper parameters of {@code applyPolish} are dropped.
 */
public class SandPaperPolishingRecipe extends StandardProcessingRecipe<SingleRecipeInput> {

	public SandPaperPolishingRecipe(ProcessingRecipeParams params) {
		super(AllRecipeTypes.SANDPAPER_POLISHING, params);
	}

	@Override
	public boolean matches(SingleRecipeInput inv, Level worldIn) {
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

	public static boolean canPolish(Level level, ItemStack stack) {
		return findRecipe(level, stack).isPresent();
	}

	/** The polished result for one item of {@code stack}, or {@code stack} itself when no recipe matches. */
	public static ItemStack applyPolish(Level level, ItemStack stack) {
		Optional<SandPaperPolishingRecipe> recipe = findRecipe(level, stack);
		if (recipe.isPresent())
			return recipe.get()
				.assemble(new SingleRecipeInput(stack))
				.copy();
		return stack;
	}

	public static Optional<SandPaperPolishingRecipe> findRecipe(Level level, ItemStack stack) {
		if (stack.isEmpty())
			return Optional.empty();
		SingleRecipeInput input = new SingleRecipeInput(stack);
		return CreateRecipeAccess.byType(level, AllRecipeTypes.SANDPAPER_POLISHING.<SandPaperPolishingRecipe>type())
			.stream()
			.map(RecipeHolder::value)
			.filter(r -> r.matches(input, level))
			.findFirst();
	}

}
