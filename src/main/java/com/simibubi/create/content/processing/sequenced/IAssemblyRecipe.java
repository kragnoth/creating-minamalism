package com.simibubi.create.content.processing.sequenced;

import java.util.List;

import net.minecraft.network.chat.Component;
import net.minecraft.world.item.crafting.Ingredient;

/**
 * Port of Create's IAssemblyRecipe (JEI sub-categories and required-machine lists are
 * not ported).
 */
public interface IAssemblyRecipe {

	default boolean supportsAssembly() {
		return true;
	}

	Component getDescriptionForAssembly();

	void addAssemblyIngredients(List<Ingredient> list);

}
