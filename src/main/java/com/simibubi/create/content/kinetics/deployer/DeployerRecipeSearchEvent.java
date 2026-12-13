package com.simibubi.create.content.kinetics.deployer;

import java.util.Optional;
import java.util.function.Supplier;

import org.jspecify.annotations.Nullable;

import net.minecraft.world.item.crafting.Recipe;
import net.minecraft.world.item.crafting.RecipeHolder;
import net.minecraft.world.item.crafting.RecipeInput;
import net.neoforged.bus.api.Event;
import net.neoforged.bus.api.ICancellableEvent;

/**
 * Port of Create's DeployerRecipeSearchEvent: posted on the game bus when a deployer looks for a recipe for the
 * item below it; addons add recipes with a priority.
 * <p>
 * 26.1.2 / port change: the inventory is an {@link ItemApplicationInput} (slot 0 the item, slot 1 the held item)
 * instead of NeoForge's deprecated {@code RecipeWrapper}.
 */
public class DeployerRecipeSearchEvent extends Event implements ICancellableEvent {
	private final DeployerBlockEntity blockEntity;
	private final ItemApplicationInput inventory;
	@Nullable
	RecipeHolder<? extends Recipe<? extends RecipeInput>> recipe = null;
	private int maxPriority = 0;

	public DeployerRecipeSearchEvent(DeployerBlockEntity blockEntity, ItemApplicationInput inventory) {
		this.blockEntity = blockEntity;
		this.inventory = inventory;
	}

	public DeployerBlockEntity getBlockEntity() {
		return blockEntity;
	}

	public ItemApplicationInput getInventory() {
		return inventory;
	}

	// lazyness to not scan for recipes that aren't selected
	public boolean shouldAddRecipeWithPriority(int priority) {
		return !isCanceled() && priority > maxPriority;
	}

	@Nullable
	public RecipeHolder<? extends Recipe<? extends RecipeInput>> getRecipe() {
		if (isCanceled())
			return null;
		return recipe;
	}

	public void addRecipe(
		Supplier<Optional<? extends RecipeHolder<? extends Recipe<? extends RecipeInput>>>> recipeSupplier,
		int priority) {
		if (!shouldAddRecipeWithPriority(priority))
			return;
		recipeSupplier.get()
			.ifPresent(newRecipe -> {
				this.recipe = newRecipe;
				maxPriority = priority;
			});
	}
}
