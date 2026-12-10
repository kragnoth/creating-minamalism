package com.simibubi.create.content.kinetics.deployer;

import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.RecipeInput;

/**
 * Recipe input for item application / deploying: slot 0 is the item (or block as item)
 * being worked on, slot 1 the held item. Replaces Create's use of NeoForge's
 * RecipeWrapper around an IItemHandler (deprecated in 26.1.2).
 */
public record ItemApplicationInput(ItemStack target, ItemStack held) implements RecipeInput {

	@Override
	public ItemStack getItem(int index) {
		return switch (index) {
			case 0 -> target;
			case 1 -> held;
			default -> throw new IllegalArgumentException("No item for index " + index);
		};
	}

	@Override
	public int size() {
		return 2;
	}

}
