package com.simibubi.create.content.kinetics.deployer;

import com.simibubi.create.content.processing.recipe.ProcessingRecipe;
import com.simibubi.create.foundation.recipe.IRecipeTypeInfo;

import net.minecraft.world.item.crafting.Ingredient;
import net.minecraft.world.item.crafting.RecipeSerializer;
import net.minecraft.world.level.Level;

/**
 * Port of Create's ItemApplicationRecipe: ingredient 0 is the processed item, ingredient
 * 1 the held/applied item.
 */
public class ItemApplicationRecipe extends ProcessingRecipe<ItemApplicationInput, ItemApplicationRecipeParams> {

	private final boolean keepHeldItem;

	public ItemApplicationRecipe(IRecipeTypeInfo type, ItemApplicationRecipeParams params) {
		super(type, params);
		keepHeldItem = params.keepHeldItem;
	}

	@Override
	public boolean matches(ItemApplicationInput inv, Level level) {
		return getProcessedItem().test(inv.getItem(0)) && getRequiredHeldItem().test(inv.getItem(1));
	}

	@Override
	protected int getMaxInputCount() {
		return 2;
	}

	@Override
	protected int getMaxOutputCount() {
		return 4;
	}

	public boolean shouldKeepHeldItem() {
		return keepHeldItem;
	}

	public Ingredient getRequiredHeldItem() {
		if (ingredients.size() < 2)
			throw new IllegalStateException("Item Application Recipe has no tool!");
		return ingredients.get(1);
	}

	public Ingredient getProcessedItem() {
		if (ingredients.isEmpty())
			throw new IllegalStateException("Item Application Recipe has no ingredient!");
		return ingredients.get(0);
	}

	public static <R extends ItemApplicationRecipe> RecipeSerializer<R> serializer(
		ProcessingRecipe.Factory<ItemApplicationRecipeParams, R> factory) {
		return new RecipeSerializer<>(ProcessingRecipe.codec(factory, ItemApplicationRecipeParams.CODEC),
			ProcessingRecipe.streamCodec(factory, ItemApplicationRecipeParams.STREAM_CODEC));
	}

}
