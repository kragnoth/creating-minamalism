package com.simibubi.create.foundation.recipe;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.function.Predicate;

import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.item.crafting.Recipe;
import net.minecraft.world.item.crafting.RecipeHolder;
import net.minecraft.world.level.Level;

/**
 * Port of Create's RecipeFinder: the server's recipes that pass a static filter, cached per caller key (one key per
 * machine kind) so a machine does not scan every recipe on each update. Cleared on datapack (re)load and sync.
 * <p>
 * 26.1.2: recipes exist only on the server, so this returns nothing on the client.
 */
public class RecipeFinder {

	private static final Map<Object, List<RecipeHolder<? extends Recipe<?>>>> CACHED_SEARCHES = new HashMap<>();

	public static synchronized List<RecipeHolder<? extends Recipe<?>>> get(Object cacheKey, Level level,
		Predicate<RecipeHolder<? extends Recipe<?>>> conditions) {
		if (!(level instanceof ServerLevel serverLevel))
			return List.of();
		List<RecipeHolder<? extends Recipe<?>>> cached = CACHED_SEARCHES.get(cacheKey);
		if (cached != null)
			return cached;
		List<RecipeHolder<? extends Recipe<?>>> found = serverLevel.recipeAccess()
			.getRecipes()
			.stream()
			.<RecipeHolder<? extends Recipe<?>>>map(holder -> holder)
			.filter(conditions)
			.toList();
		CACHED_SEARCHES.put(cacheKey, found);
		return found;
	}

	public static synchronized void invalidate() {
		CACHED_SEARCHES.clear();
	}

}
