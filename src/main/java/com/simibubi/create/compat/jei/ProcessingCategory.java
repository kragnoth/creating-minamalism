package com.simibubi.create.compat.jei;

import java.util.List;

import com.simibubi.create.content.processing.recipe.ProcessingOutput;
import com.simibubi.create.content.processing.recipe.ProcessingRecipe;

import mezz.jei.api.gui.builder.IRecipeLayoutBuilder;
import mezz.jei.api.gui.builder.IRecipeSlotBuilder;
import mezz.jei.api.gui.builder.ITooltipBuilder;
import mezz.jei.api.gui.drawable.IDrawable;
import mezz.jei.api.gui.widgets.IRecipeExtrasBuilder;
import mezz.jei.api.recipe.IFocusGroup;
import mezz.jei.api.recipe.category.AbstractRecipeCategory;
import mezz.jei.api.recipe.types.IRecipeHolderType;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.crafting.Ingredient;
import net.minecraft.world.item.crafting.RecipeHolder;

/**
 * Simple JEI layout for Create processing recipes: inputs, arrow, up to four outputs
 * (chance shown in the tooltip). Create draws an animated machine in each category; that
 * relies on its own GUI rendering and is left out here.
 */
public class ProcessingCategory<R extends ProcessingRecipe<?, ?>> extends AbstractRecipeCategory<RecipeHolder<R>> {

	public static final int WIDTH = 120;
	public static final int HEIGHT = 40;

	private final int maxInputs;

	public ProcessingCategory(IRecipeHolderType<R> type, Component title, IDrawable icon, int maxInputs) {
		super(type, title, icon, WIDTH, HEIGHT);
		this.maxInputs = maxInputs;
	}

	private int arrowX() {
		return maxInputs * 19 + 6;
	}

	@Override
	public void setRecipe(IRecipeLayoutBuilder builder, RecipeHolder<R> holder, IFocusGroup focuses) {
		R recipe = holder.value();
		List<Ingredient> ingredients = recipe.getIngredients();
		for (int i = 0; i < ingredients.size(); i++) {
			IRecipeSlotBuilder slot = builder.addInputSlot(1 + i * 19, 12)
				.setStandardSlotBackground()
				.add(ingredients.get(i));
			decorateInput(i, slot, recipe);
		}

		List<ProcessingOutput> results = recipe.getRollableResults();
		int outputX = arrowX() + 32;
		boolean twoRows = results.size() > 2;
		for (int i = 0; i < results.size(); i++) {
			ProcessingOutput output = results.get(i);
			int x = outputX + (i % 2) * 19;
			int y = twoRows ? 2 + (i / 2) * 19 : 12;
			builder.addOutputSlot(x, y)
				.setStandardSlotBackground()
				.add(output.getStack())
				.addRichTooltipCallback((view, tooltip) -> addChance(tooltip, output.getChance()));
		}
	}

	/** Hook for extra info on an input slot (e.g. "Not Consumed"). */
	protected void decorateInput(int index, IRecipeSlotBuilder slot, R recipe) {}

	@Override
	public void createRecipeExtras(IRecipeExtrasBuilder builder, RecipeHolder<R> holder, IFocusGroup focuses) {
		builder.addRecipeArrowWidget()
			.setPosition(arrowX(), 12);
	}

	static void addChance(ITooltipBuilder tooltip, float chance) {
		if (chance >= 1)
			return;
		String percent = chance < 0.01f ? "<1" : String.valueOf(Math.round(chance * 100));
		tooltip.add(Component.translatable("create.recipe.processing.chance", percent)
			.withStyle(ChatFormatting.GOLD));
	}

}
