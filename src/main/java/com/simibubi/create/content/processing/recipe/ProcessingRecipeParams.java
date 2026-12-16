package com.simibubi.create.content.processing.recipe;

import java.util.ArrayList;
import java.util.List;
import java.util.function.Supplier;

import com.mojang.datafixers.util.Either;
import com.mojang.serialization.Codec;
import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;

import net.minecraft.core.NonNullList;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.world.item.crafting.Ingredient;
import net.neoforged.neoforge.fluids.FluidStackTemplate;
import net.neoforged.neoforge.fluids.crafting.SizedFluidIngredient;

/**
 * Port of Create's ProcessingRecipeParams.
 * <p>
 * Ingredients and results are Create's {@code Either} lists: an entry is a fluid ({@link SizedFluidIngredient} /
 * {@link FluidStack}) or an item. 26.1.2 / port JSON: a fluid ingredient is NeoForge's sized form,
 * {@code {"ingredient": "minecraft:water", "amount": 250}} (or {@code "#c:milk"}), instead of Create's flat
 * {@code {"type": "neoforge:single", "fluid": ..., "amount": ...}}; fluid results are unchanged
 * ({@code {"id": "minecraft:lava", "amount": 50}}).
 * 26.1.2 ingredient JSON is {@code "minecraft:stone"} / {@code "#c:stones"}, not
 * {@code {"item": ...}}.
 */
public class ProcessingRecipeParams {

	public static final MapCodec<ProcessingRecipeParams> CODEC = codec(ProcessingRecipeParams::new);
	public static final StreamCodec<RegistryFriendlyByteBuf, ProcessingRecipeParams> STREAM_CODEC = streamCodec(ProcessingRecipeParams::new);

	protected NonNullList<Ingredient> ingredients;
	protected NonNullList<ProcessingOutput> results;
	protected NonNullList<SizedFluidIngredient> fluidIngredients;
	/**
	 * Fluid results as templates: 26.1.2 binds fluid components after recipes are parsed on the first data load of a
	 * session, so decoding a {@code FluidStack} here failed on a cold start ("Fluid ... does not have components yet").
	 * {@link ProcessingRecipe#getFluidResults()} makes the stacks when first asked.
	 */
	protected NonNullList<FluidStackTemplate> fluidResults;
	protected int processingDuration;
	protected HeatCondition requiredHeat;

	protected ProcessingRecipeParams() {
		ingredients = NonNullList.create();
		results = NonNullList.create();
		fluidIngredients = NonNullList.create();
		fluidResults = NonNullList.create();
		processingDuration = 0;
		requiredHeat = HeatCondition.NONE;
	}

	protected static <P extends ProcessingRecipeParams> MapCodec<P> codec(Supplier<P> factory) {
		return RecordCodecBuilder.mapCodec(instance -> instance.group(
			Codec.either(SizedFluidIngredient.CODEC, Ingredient.CODEC).listOf().fieldOf("ingredients")
				.forGetter(ProcessingRecipeParams::ingredients),
			Codec.either(FluidStackTemplate.CODEC, ProcessingOutput.CODEC).listOf().fieldOf("results")
				.forGetter(ProcessingRecipeParams::results),
			Codec.INT.optionalFieldOf("processing_time", 0).forGetter(p -> p.processingDuration),
			HeatCondition.CODEC.optionalFieldOf("heat_requirement", HeatCondition.NONE).forGetter(p -> p.requiredHeat)
		).apply(instance, (ingredients, results, processingDuration, requiredHeat) -> {
			P params = factory.get();
			ingredients.forEach(either -> either.ifRight(params.ingredients::add)
				.ifLeft(params.fluidIngredients::add));
			results.forEach(either -> either.ifRight(params.results::add)
				.ifLeft(params.fluidResults::add));
			params.processingDuration = processingDuration;
			params.requiredHeat = requiredHeat;
			return params;
		}));
	}

	protected static <P extends ProcessingRecipeParams> StreamCodec<RegistryFriendlyByteBuf, P> streamCodec(Supplier<P> factory) {
		return StreamCodec.of(
			(buffer, params) -> params.encode(buffer),
			buffer -> {
				P params = factory.get();
				params.decode(buffer);
				return params;
			});
	}

	protected final List<Either<SizedFluidIngredient, Ingredient>> ingredients() {
		List<Either<SizedFluidIngredient, Ingredient>> list = new ArrayList<>(ingredients.size() + fluidIngredients.size());
		ingredients.forEach(ingredient -> list.add(Either.right(ingredient)));
		fluidIngredients.forEach(ingredient -> list.add(Either.left(ingredient)));
		return list;
	}

	protected final List<Either<FluidStackTemplate, ProcessingOutput>> results() {
		List<Either<FluidStackTemplate, ProcessingOutput>> list = new ArrayList<>(results.size() + fluidResults.size());
		results.forEach(result -> list.add(Either.right(result)));
		fluidResults.forEach(result -> list.add(Either.left(result)));
		return list;
	}

	protected void encode(RegistryFriendlyByteBuf buffer) {
		Ingredient.CONTENTS_STREAM_CODEC.apply(ByteBufCodecs.list())
			.encode(buffer, ingredients);
		SizedFluidIngredient.STREAM_CODEC.apply(ByteBufCodecs.list())
			.encode(buffer, fluidIngredients);
		ProcessingOutput.STREAM_CODEC.apply(ByteBufCodecs.list())
			.encode(buffer, results);
		FluidStackTemplate.STREAM_CODEC.apply(ByteBufCodecs.list())
			.encode(buffer, fluidResults);
		ByteBufCodecs.VAR_INT.encode(buffer, processingDuration);
		ByteBufCodecs.VAR_INT.encode(buffer, requiredHeat.ordinal());
	}

	protected void decode(RegistryFriendlyByteBuf buffer) {
		ingredients.addAll(Ingredient.CONTENTS_STREAM_CODEC.apply(ByteBufCodecs.list())
			.decode(buffer));
		fluidIngredients.addAll(SizedFluidIngredient.STREAM_CODEC.apply(ByteBufCodecs.list())
			.decode(buffer));
		results.addAll(ProcessingOutput.STREAM_CODEC.apply(ByteBufCodecs.list())
			.decode(buffer));
		fluidResults.addAll(FluidStackTemplate.STREAM_CODEC.apply(ByteBufCodecs.list())
			.decode(buffer));
		processingDuration = ByteBufCodecs.VAR_INT.decode(buffer);
		requiredHeat = HeatCondition.values()[ByteBufCodecs.VAR_INT.decode(buffer)];
	}

}
