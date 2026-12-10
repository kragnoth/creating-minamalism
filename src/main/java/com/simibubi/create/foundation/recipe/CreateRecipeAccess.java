package com.simibubi.create.foundation.recipe;

import java.util.Collection;
import java.util.List;

import org.jspecify.annotations.Nullable;

import net.minecraft.core.registries.Registries;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.item.crafting.Recipe;
import net.minecraft.world.item.crafting.RecipeHolder;
import net.minecraft.world.item.crafting.RecipeInput;
import net.minecraft.world.item.crafting.RecipeMap;
import net.minecraft.world.item.crafting.RecipeType;
import net.minecraft.world.level.Level;

/**
 * 26.1.2: recipes live only on the server (Level#getRecipeManager is gone from the
 * client). Create's in-world interactions (manual item application, depot application)
 * need to know on the client too whether a recipe will fire, so their recipe types are
 * synced via NeoForge's OnDatapackSyncEvent#sendRecipes and kept here.
 */
public class CreateRecipeAccess {

	private static RecipeMap clientRecipes = RecipeMap.EMPTY;

	public static void setClientRecipes(RecipeMap recipes) {
		clientRecipes = recipes;
	}

	@SuppressWarnings("unchecked")
	public static <I extends RecipeInput, T extends Recipe<I>> Collection<RecipeHolder<T>> byType(Level level,
		RecipeType<T> type) {
		if (level instanceof ServerLevel serverLevel)
			return serverLevel.recipeAccess()
				.getRecipes()
				.stream()
				.filter(h -> h.value()
					.getType() == type)
				.map(h -> (RecipeHolder<T>) h)
				.toList();
		if (level.isClientSide())
			return clientRecipes.byType(type);
		return List.of();
	}

	/** All synced recipes of a type on the client (JEI). */
	public static <I extends RecipeInput, T extends Recipe<I>> Collection<RecipeHolder<T>> clientByType(RecipeType<T> type) {
		return clientRecipes.byType(type);
	}

	/** Client-side lookup of a synced recipe by id. */
	public static @Nullable RecipeHolder<?> clientByKey(Identifier id) {
		return clientRecipes.byKey(ResourceKey.create(Registries.RECIPE, id));
	}

}
