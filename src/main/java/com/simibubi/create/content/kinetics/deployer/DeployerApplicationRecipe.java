package com.simibubi.create.content.kinetics.deployer;

import java.util.List;

import com.simibubi.create.AllRecipeTypes;
import com.simibubi.create.content.processing.sequenced.IAssemblyRecipe;

import net.minecraft.network.chat.Component;
import net.minecraft.world.item.crafting.Ingredient;

/**
 * Port of Create's DeployerApplicationRecipe ("create:deploying"). Until the deployer is
 * ported these are applied by hand on a depot (see DepotManualApplication).
 */
public class DeployerApplicationRecipe extends ItemApplicationRecipe implements IAssemblyRecipe {

	public DeployerApplicationRecipe(ItemApplicationRecipeParams params) {
		super(AllRecipeTypes.DEPLOYING, params);
	}

	@Override
	protected int getMaxOutputCount() {
		return 4;
	}

	@Override
	public void addAssemblyIngredients(List<Ingredient> list) {
		list.add(ingredients.get(1));
	}

	@Override
	public Component getDescriptionForAssembly() {
		return ingredients.get(1)
			.items()
			.findFirst()
			.map(item -> Component.translatable("create.recipe.assembly.deploying_item",
				Component.translatable(item.value()
					.getDescriptionId())))
			.orElse(Component.literal("Invalid"));
	}

}
