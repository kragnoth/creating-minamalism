package com.simibubi.create.content.kinetics.deployer;

import net.minecraft.world.item.crafting.RecipeHolder;
import net.minecraft.world.item.crafting.Recipe;
import net.minecraft.world.item.Item;
import net.minecraft.tags.TagKey;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.Identifier;
import net.minecraft.core.registries.Registries;
import net.minecraft.core.registries.BuiltInRegistries;
import com.simibubi.create.content.equipment.sandPaper.SandPaperPolishingRecipe;
import com.simibubi.create.Create;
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

	/**
	 * Create's convert: a sand paper polishing recipe shown as deploying with any sand paper (JEI). 26.1.2: holder
	 * ids are {@code ResourceKey}s; the result is the polishing recipe's outputs.
	 */
	public static RecipeHolder<DeployerApplicationRecipe> convert(RecipeHolder<SandPaperPolishingRecipe> sandpaperRecipe) {
		Identifier old = sandpaperRecipe.id()
			.identifier();
		ResourceKey<Recipe<?>> id = ResourceKey.create(Registries.RECIPE,
			Identifier.fromNamespaceAndPath(old.getNamespace(), old.getPath() + "_using_deployer"));
		SandPaperPolishingRecipe polishing = sandpaperRecipe.value();
		Ingredient sandpaper = Ingredient.of(BuiltInRegistries.ITEM.getOrThrow(SANDPAPER));
		DeployerApplicationRecipe recipe = new DeployerApplicationRecipe(ItemApplicationRecipeParams.of(
			polishing.getIngredients()
				.get(0), sandpaper, polishing.getRollableResults()));
		return new RecipeHolder<>(id, recipe);
	}

	/** Create: AllItemTags.SANDPAPER. */
	public static final TagKey<Item> SANDPAPER = TagKey.create(Registries.ITEM, Create.asResource("sandpaper"));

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
