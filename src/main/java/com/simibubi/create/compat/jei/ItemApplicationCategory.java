package com.simibubi.create.compat.jei;

import com.simibubi.create.content.kinetics.deployer.ItemApplicationRecipe;

import mezz.jei.api.gui.builder.IRecipeSlotBuilder;
import mezz.jei.api.gui.drawable.IDrawable;
import mezz.jei.api.recipe.types.IRecipeHolderType;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;

/** Item application / deploying: target item, applied item ("Not Consumed" if kept), results. */
public class ItemApplicationCategory<R extends ItemApplicationRecipe> extends ProcessingCategory<R> {

	public ItemApplicationCategory(IRecipeHolderType<R> type, Component title, IDrawable icon) {
		super(type, title, icon, 2);
	}

	@Override
	protected void decorateInput(int index, IRecipeSlotBuilder slot, R recipe) {
		if (index == 1 && recipe.shouldKeepHeldItem())
			slot.addRichTooltipCallback((view, tooltip) -> tooltip.add(Component.translatable("create.recipe.deploying.not_consumed")
				.withStyle(ChatFormatting.GOLD)));
	}

}
