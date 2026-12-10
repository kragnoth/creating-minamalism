package com.simibubi.create.foundation.recipe;

import net.minecraft.resources.Identifier;
import net.minecraft.world.item.crafting.RecipeSerializer;
import net.minecraft.world.item.crafting.RecipeType;

/** Port of Create's IRecipeTypeInfo. */
public interface IRecipeTypeInfo {

	Identifier getId();

	RecipeSerializer<?> getSerializer();

	RecipeType<?> getType();

}
