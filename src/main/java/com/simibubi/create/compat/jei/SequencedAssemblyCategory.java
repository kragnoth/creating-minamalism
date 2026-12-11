package com.simibubi.create.compat.jei;

import java.util.List;

import com.simibubi.create.AllItems;
import com.simibubi.create.content.kinetics.deployer.DeployerApplicationRecipe;
import com.simibubi.create.content.kinetics.press.PressingRecipe;
import com.simibubi.create.content.processing.recipe.ProcessingOutput;
import com.simibubi.create.content.processing.recipe.ProcessingRecipe;
import com.simibubi.create.content.processing.sequenced.SequencedAssemblyRecipe;
import com.simibubi.create.content.processing.sequenced.SequencedRecipe;

import mezz.jei.api.gui.builder.IRecipeLayoutBuilder;
import mezz.jei.api.gui.builder.IRecipeSlotBuilder;
import mezz.jei.api.gui.drawable.IDrawable;
import mezz.jei.api.gui.widgets.IRecipeExtrasBuilder;
import mezz.jei.api.recipe.IFocusGroup;
import mezz.jei.api.recipe.RecipeIngredientRole;
import mezz.jei.api.recipe.category.AbstractRecipeCategory;
import mezz.jei.api.recipe.types.IRecipeHolderType;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.crafting.RecipeHolder;

/**
 * Simplified version of Create's SequencedAssemblyCategory: the base item and the
 * transitional item on the left, one slot per step (the deployed item, or the press for a
 * pressing step; hover for the step), the weighted result pool on the right. Create's
 * per-step animated machine drawings are left out.
 */
public class SequencedAssemblyCategory extends AbstractRecipeCategory<RecipeHolder<SequencedAssemblyRecipe>> {

	public static final int WIDTH = 176;
	public static final int HEIGHT = 64;
	private static final int STEPS_X = 26;
	private static final int OUTPUTS_X = 118;

	public SequencedAssemblyCategory(IRecipeHolderType<SequencedAssemblyRecipe> type, IDrawable icon) {
		super(type, Component.translatable("create.recipe.sequenced_assembly"), icon, WIDTH, HEIGHT);
	}

	@Override
	public void setRecipe(IRecipeLayoutBuilder builder, RecipeHolder<SequencedAssemblyRecipe> holder,
		IFocusGroup focuses) {
		SequencedAssemblyRecipe recipe = holder.value();

		builder.addInputSlot(2, 4)
			.setStandardSlotBackground()
			.add(recipe.getIngredient());
		builder.addOutputSlot(2, 26)
			.setStandardSlotBackground()
			.add(recipe.getTransitionalItemType());

		List<SequencedRecipe<?>> sequence = recipe.getSequence();
		for (int i = 0; i < sequence.size(); i++) {
			ProcessingRecipe<?, ?> step = sequence.get(i)
				.getRecipe();
			Component description = sequence.get(i)
				.getAsAssemblyRecipe()
				.getDescriptionForAssembly();
			Component stepLine = Component.translatable("create.recipe.assembly.step", i + 1, description)
				.withStyle(ChatFormatting.GOLD);
			int x = STEPS_X + i * 19;

			IRecipeSlotBuilder slot;
			if (step instanceof DeployerApplicationRecipe deploying) {
				slot = builder.addInputSlot(x, 4)
					.add(deploying.getRequiredHeldItem());
				if (deploying.shouldKeepHeldItem())
					slot.addRichTooltipCallback((view, tooltip) -> tooltip.add(
						Component.translatable("create.recipe.deploying.not_consumed")
							.withStyle(ChatFormatting.GOLD)));
			} else if (step instanceof PressingRecipe) {
				slot = builder.addSlot(RecipeIngredientRole.CRAFTING_STATION, x, 4)
					.add(AllItems.MECHANICAL_PRESS.get());
			} else {
				continue;
			}
			slot.setStandardSlotBackground()
				.addRichTooltipCallback((view, tooltip) -> tooltip.add(stepLine));
		}

		List<ProcessingOutput> pool = recipe.resultPool;
		float totalWeight = 0;
		for (ProcessingOutput output : pool)
			totalWeight += output.getChance();
		for (int i = 0; i < pool.size(); i++) {
			ProcessingOutput output = pool.get(i);
			float chance = totalWeight == 0 ? 1 : output.getChance() / totalWeight;
			boolean junk = i > 0;
			builder.addOutputSlot(OUTPUTS_X + (i % 3) * 19, 4 + (i / 3) * 19)
				.setStandardSlotBackground()
				.add(output.getStack())
				.addRichTooltipCallback((view, tooltip) -> {
					if (junk)
						tooltip.add(Component.translatable("create.recipe.assembly.junk")
							.withStyle(ChatFormatting.GRAY));
					ProcessingCategory.addChance(tooltip, chance);
				});
		}
	}

	@Override
	public void createRecipeExtras(IRecipeExtrasBuilder builder, RecipeHolder<SequencedAssemblyRecipe> holder,
		IFocusGroup focuses) {
		SequencedAssemblyRecipe recipe = holder.value();
		builder.addRecipeArrowWidget()
			.setPosition(OUTPUTS_X - 26, 26);
		if (recipe.getLoops() > 1)
			builder.addText(Component.translatable("create.recipe.assembly.repeat", recipe.getLoops()), WIDTH - 4, 10)
				.setPosition(2, HEIGHT - 10)
				.setColor(0xFF808080);
	}

}
