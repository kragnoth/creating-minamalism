package com.simibubi.create.foundation.recipe;

import java.util.ArrayList;
import java.util.List;

import com.simibubi.create.content.processing.recipe.ProcessingRecipe;

import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.ItemStackTemplate;
import net.minecraft.world.item.crafting.AbstractCookingRecipe;
import net.minecraft.world.item.crafting.SingleRecipeInput;
import net.minecraft.world.level.Level;

/**
 * Port of Create's RecipeApplier for processing recipes (the vanilla-recipe fallback is
 * not needed yet). Rolls the recipe once per item in the input stack and merges equal
 * results.
 */
public class RecipeApplier {

	public static void applyRecipeOn(ItemEntity entity, ProcessingRecipe<?, ?> recipe, boolean returnProcessingRemainder) {
		List<ItemStack> stacks = applyRecipeOn(entity.level(), entity.getItem(), recipe, returnProcessingRemainder);
		if (stacks.isEmpty()) {
			entity.discard();
			return;
		}
		entity.setItem(stacks.removeFirst());
		for (ItemStack additional : stacks) {
			ItemEntity entityIn = new ItemEntity(entity.level(), entity.getX(), entity.getY(), entity.getZ(), additional);
			entityIn.setDeltaMovement(entity.getDeltaMovement());
			entity.level()
				.addFreshEntity(entityIn);
		}
	}

	public static List<ItemStack> applyRecipeOn(Level level, ItemStack stackIn, ProcessingRecipe<?, ?> recipe,
		boolean returnProcessingRemainder) {
		List<ItemStack> stacks = new ArrayList<>();
		for (int i = 0; i < stackIn.getCount(); i++) {
			for (ItemStack stack : recipe.rollResults(recipe.getRollableResults(), level.getRandom()))
				addToList(stack, stacks);
			if (returnProcessingRemainder) {
				// 26.1.2: crafting remainders are ItemStackTemplates
				ItemStackTemplate remainder = stackIn.getCraftingRemainder();
				if (remainder != null)
					addToList(remainder.create(), stacks);
			}
		}
		return stacks;
	}

	/**
	 * Create's RecipeApplier for vanilla recipes (fan blasting / smoking): one assembled result per item in the
	 * stack, merged.
	 */
	public static List<ItemStack> applyRecipeOn(Level level, ItemStack stackIn, AbstractCookingRecipe recipe) {
		List<ItemStack> stacks = new ArrayList<>();
		SingleRecipeInput input = new SingleRecipeInput(stackIn.copyWithCount(1));
		for (int i = 0; i < stackIn.getCount(); i++)
			addToList(recipe.assemble(input), stacks);
		return stacks;
	}

	/** Create's ItemHelper.addToList: merge into existing stacks, then append the rest. */
	public static void addToList(ItemStack stack, List<ItemStack> stacks) {
		for (ItemStack previouslyRolled : stacks) {
			if (stack.isEmpty())
				return;
			if (!ItemStack.isSameItemSameComponents(stack, previouslyRolled))
				continue;
			int amount = Math.min(previouslyRolled.getMaxStackSize() - previouslyRolled.getCount(), stack.getCount());
			previouslyRolled.grow(amount);
			stack.shrink(amount);
		}
		if (!stack.isEmpty())
			stacks.add(stack);
	}

}
