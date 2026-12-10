package com.simibubi.create.content.processing.recipe;

import com.simibubi.create.foundation.recipe.IRecipeTypeInfo;

import net.minecraft.world.item.crafting.RecipeInput;
import net.minecraft.world.item.crafting.RecipeSerializer;

/** Port of Create's StandardProcessingRecipe (recipes using the plain params). */
public abstract class StandardProcessingRecipe<T extends RecipeInput> extends ProcessingRecipe<T, ProcessingRecipeParams> {

	public StandardProcessingRecipe(IRecipeTypeInfo typeInfo, ProcessingRecipeParams params) {
		super(typeInfo, params);
	}

	@FunctionalInterface
	public interface Factory<R extends StandardProcessingRecipe<?>> extends ProcessingRecipe.Factory<ProcessingRecipeParams, R> {
		R create(ProcessingRecipeParams params);
	}

	public static <R extends StandardProcessingRecipe<?>> RecipeSerializer<R> serializer(Factory<R> factory) {
		return new RecipeSerializer<>(ProcessingRecipe.codec(factory, ProcessingRecipeParams.CODEC),
			ProcessingRecipe.streamCodec(factory, ProcessingRecipeParams.STREAM_CODEC));
	}

}
