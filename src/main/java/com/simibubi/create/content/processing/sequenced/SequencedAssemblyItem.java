package com.simibubi.create.content.processing.sequenced;

import com.simibubi.create.AllDataComponents;

import net.minecraft.util.ARGB;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;

/** Port of Create's SequencedAssemblyItem: transitional item with a progress bar. */
public class SequencedAssemblyItem extends Item {

	public SequencedAssemblyItem(Properties properties) {
		super(properties.stacksTo(1));
	}

	public float getProgress(ItemStack stack) {
		SequencedAssemblyRecipe.SequencedAssembly assembly = stack.get(AllDataComponents.SEQUENCED_ASSEMBLY.get());
		return assembly == null ? 0 : assembly.progress();
	}

	@Override
	public boolean isBarVisible(ItemStack stack) {
		return true;
	}

	@Override
	public int getBarWidth(ItemStack stack) {
		return Math.round(getProgress(stack) * 13);
	}

	@Override
	public int getBarColor(ItemStack stack) {
		return ARGB.srgbLerp(getProgress(stack), 0xFF_FFC074, 0xFF_46FFE0);
	}
}
