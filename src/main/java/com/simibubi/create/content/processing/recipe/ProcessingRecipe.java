package com.simibubi.create.content.processing.recipe;

import java.util.ArrayList;
import java.util.List;
import java.util.function.Supplier;
import java.util.stream.Collectors;

import org.jspecify.annotations.Nullable;

import com.google.common.base.Joiner;
import com.mojang.serialization.DataResult;
import com.mojang.serialization.MapCodec;
import com.simibubi.create.foundation.recipe.IRecipeTypeInfo;

import net.minecraft.core.NonNullList;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.util.RandomSource;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.Ingredient;
import net.minecraft.world.item.crafting.PlacementInfo;
import net.minecraft.world.item.crafting.Recipe;
import net.minecraft.world.item.crafting.RecipeBookCategories;
import net.minecraft.world.item.crafting.RecipeBookCategory;
import net.minecraft.world.item.crafting.RecipeInput;
import net.minecraft.world.item.crafting.RecipeSerializer;
import net.minecraft.world.item.crafting.RecipeType;
import net.neoforged.neoforge.fluids.FluidStack;
import net.neoforged.neoforge.fluids.FluidStackTemplate;
import net.neoforged.neoforge.fluids.crafting.SizedFluidIngredient;

/**
 * Port of Create's ProcessingRecipe onto the 26.1.2 Recipe interface.
 * <p>
 * 26.1.2 changes: {@code assemble(input)} takes no registries, {@code getResultItem} and
 * {@code getIngredients} are gone from Recipe (kept here as Create-side accessors),
 * {@code placementInfo}/{@code recipeBookCategory} are required (processing recipes are
 * never placeable or shown in the recipe book), and RecipeSerializer is a record.
 * Fluid inputs / outputs are NeoForge {@link SizedFluidIngredient} / {@link FluidStack}, as in Create.
 */
public abstract class ProcessingRecipe<I extends RecipeInput, P extends ProcessingRecipeParams> implements Recipe<I> {

	protected P params;
	protected NonNullList<Ingredient> ingredients;
	protected NonNullList<ProcessingOutput> results;
	protected NonNullList<SizedFluidIngredient> fluidIngredients;
	protected NonNullList<FluidStackTemplate> fluidResultTemplates;
	private @Nullable NonNullList<FluidStack> fluidResults;
	protected int processingDuration;
	protected HeatCondition requiredHeat;

	private final IRecipeTypeInfo typeInfo;
	private @Nullable Supplier<ItemStack> forcedResult;

	public ProcessingRecipe(IRecipeTypeInfo typeInfo, P params) {
		this.params = params;
		this.ingredients = params.ingredients;
		this.results = params.results;
		this.fluidIngredients = params.fluidIngredients;
		this.fluidResultTemplates = params.fluidResults;
		this.processingDuration = params.processingDuration;
		this.requiredHeat = params.requiredHeat;
		this.typeInfo = typeInfo;
		this.forcedResult = null;
	}

	// Recipe type options:

	protected abstract int getMaxInputCount();

	protected abstract int getMaxOutputCount();

	protected int getMaxFluidInputCount() {
		return 0;
	}

	protected int getMaxFluidOutputCount() {
		return 0;
	}

	protected boolean canRequireHeat() {
		return false;
	}

	protected boolean canSpecifyDuration() {
		return false;
	}

	public List<String> validate() {
		List<String> errors = new ArrayList<>();
		int ingredientCount = ingredients.size();
		int outputCount = results.size();

		if (ingredientCount > getMaxInputCount())
			errors.add("Recipe has more item inputs (" + ingredientCount + ") than supported ("
				+ getMaxInputCount() + ").");

		if (outputCount > getMaxOutputCount())
			errors.add("Recipe has more item outputs (" + outputCount + ") than supported ("
				+ getMaxOutputCount() + ").");

		if (fluidIngredients.size() > getMaxFluidInputCount())
			errors.add("Recipe has more fluid inputs (" + fluidIngredients.size() + ") than supported ("
				+ getMaxFluidInputCount() + ").");

		if (fluidResultTemplates.size() > getMaxFluidOutputCount())
			errors.add("Recipe has more fluid outputs (" + fluidResultTemplates.size() + ") than supported ("
				+ getMaxFluidOutputCount() + ").");

		if (processingDuration > 0 && !canSpecifyDuration())
			errors.add("Recipe specified a duration. Durations have no impact on this type of recipe.");

		if (requiredHeat != HeatCondition.NONE && !canRequireHeat())
			errors.add("Recipe specified a heat condition. Heat conditions have no impact on this type of recipe.");

		return errors;
	}

	public P getParams() {
		return params;
	}

	public NonNullList<SizedFluidIngredient> getFluidIngredients() {
		return fluidIngredients;
	}

	/** Built from the templates on first use (never while recipes are parsed: fluid components aren't bound yet). */
	public NonNullList<FluidStack> getFluidResults() {
		if (fluidResults == null) {
			NonNullList<FluidStack> stacks = NonNullList.create();
			for (FluidStackTemplate template : fluidResultTemplates)
				stacks.add(template.create());
			fluidResults = stacks;
		}
		return fluidResults;
	}

	public NonNullList<Ingredient> getIngredients() {
		return ingredients;
	}

	public List<ProcessingOutput> getRollableResults() {
		return results;
	}

	public List<ItemStack> getRollableResultsAsItemStacks() {
		return getRollableResults().stream()
			.map(ProcessingOutput::getStack)
			.collect(Collectors.toList());
	}

	public void enforceNextResult(Supplier<ItemStack> stack) {
		forcedResult = stack;
	}

	public List<ItemStack> rollResults(RandomSource randomSource) {
		return rollResults(this.getRollableResults(), randomSource);
	}

	public List<ItemStack> rollResults(List<ProcessingOutput> rollableResults, RandomSource randomSource) {
		List<ItemStack> results = new ArrayList<>();
		for (int i = 0; i < rollableResults.size(); i++) {
			ProcessingOutput output = rollableResults.get(i);
			ItemStack stack = i == 0 && forcedResult != null ? forcedResult.get() : output.rollOutput(randomSource);
			if (!stack.isEmpty())
				results.add(stack);
		}
		return results;
	}

	public int getProcessingDuration() {
		return processingDuration;
	}

	public HeatCondition getRequiredHeat() {
		return requiredHeat;
	}

	public ItemStack getResultItem() {
		return getRollableResults().isEmpty() ? ItemStack.EMPTY
			: getRollableResults().getFirst()
				.getStack();
	}

	// Recipe<> paperwork

	@Override
	public ItemStack assemble(I input) {
		return getResultItem();
	}

	@Override
	public boolean isSpecial() {
		return true;
	}

	@Override
	public boolean showNotification() {
		return false;
	}

	// Processing recipes do not show up in the recipe book
	@Override
	public String group() {
		return "processing";
	}

	@Override
	public PlacementInfo placementInfo() {
		return PlacementInfo.NOT_PLACEABLE;
	}

	@Override
	public RecipeBookCategory recipeBookCategory() {
		return RecipeBookCategories.CRAFTING_MISC;
	}

	@SuppressWarnings("unchecked")
	@Override
	public RecipeSerializer<? extends Recipe<I>> getSerializer() {
		return (RecipeSerializer<? extends Recipe<I>>) typeInfo.getSerializer();
	}

	@SuppressWarnings("unchecked")
	@Override
	public RecipeType<? extends Recipe<I>> getType() {
		return (RecipeType<? extends Recipe<I>>) typeInfo.getType();
	}

	public IRecipeTypeInfo getTypeInfo() {
		return typeInfo;
	}

	public static <P extends ProcessingRecipeParams, R extends ProcessingRecipe<?, P>> MapCodec<R> codec(
		Factory<P, R> factory, MapCodec<P> paramsCodec) {
		return paramsCodec.xmap(factory::create, recipe -> recipe.getParams())
			.validate(recipe -> {
				var errors = recipe.validate();
				if (errors.isEmpty())
					return DataResult.success(recipe);
				errors.add(recipe.getClass()
					.getSimpleName() + " failed validation:");
				return DataResult.error(() -> Joiner.on('\n')
					.join(errors), recipe);
			});
	}

	public static <P extends ProcessingRecipeParams, R extends ProcessingRecipe<?, P>> StreamCodec<RegistryFriendlyByteBuf, R> streamCodec(
		Factory<P, R> factory, StreamCodec<RegistryFriendlyByteBuf, P> streamCodec) {
		return streamCodec.map(factory::create, ProcessingRecipe::getParams);
	}

	@FunctionalInterface
	public interface Factory<P extends ProcessingRecipeParams, R extends ProcessingRecipe<?, P>> {
		R create(P params);
	}
}
