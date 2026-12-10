package com.simibubi.create.content.processing.recipe;

import java.util.function.Supplier;

import com.mojang.serialization.Codec;
import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;

import net.minecraft.core.NonNullList;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.world.item.crafting.Ingredient;

/**
 * Port of Create's ProcessingRecipeParams.
 * <p>
 * Not ported yet: fluid ingredients and fluid results (Create allows
 * {@code Either<SizedFluidIngredient, Ingredient>} entries). They come with the basin.
 * 26.1.2 ingredient JSON is {@code "minecraft:stone"} / {@code "#c:stones"}, not
 * {@code {"item": ...}}.
 */
public class ProcessingRecipeParams {

	public static final MapCodec<ProcessingRecipeParams> CODEC = codec(ProcessingRecipeParams::new);
	public static final StreamCodec<RegistryFriendlyByteBuf, ProcessingRecipeParams> STREAM_CODEC = streamCodec(ProcessingRecipeParams::new);

	protected NonNullList<Ingredient> ingredients;
	protected NonNullList<ProcessingOutput> results;
	protected int processingDuration;
	protected HeatCondition requiredHeat;

	protected ProcessingRecipeParams() {
		ingredients = NonNullList.create();
		results = NonNullList.create();
		processingDuration = 0;
		requiredHeat = HeatCondition.NONE;
	}

	protected static <P extends ProcessingRecipeParams> MapCodec<P> codec(Supplier<P> factory) {
		return RecordCodecBuilder.mapCodec(instance -> instance.group(
			Ingredient.CODEC.listOf().fieldOf("ingredients").forGetter(p -> p.ingredients),
			ProcessingOutput.CODEC.listOf().fieldOf("results").forGetter(p -> p.results),
			Codec.INT.optionalFieldOf("processing_time", 0).forGetter(p -> p.processingDuration),
			HeatCondition.CODEC.optionalFieldOf("heat_requirement", HeatCondition.NONE).forGetter(p -> p.requiredHeat)
		).apply(instance, (ingredients, results, processingDuration, requiredHeat) -> {
			P params = factory.get();
			params.ingredients.addAll(ingredients);
			params.results.addAll(results);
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

	protected void encode(RegistryFriendlyByteBuf buffer) {
		Ingredient.CONTENTS_STREAM_CODEC.apply(ByteBufCodecs.list())
			.encode(buffer, ingredients);
		ProcessingOutput.STREAM_CODEC.apply(ByteBufCodecs.list())
			.encode(buffer, results);
		ByteBufCodecs.VAR_INT.encode(buffer, processingDuration);
		ByteBufCodecs.VAR_INT.encode(buffer, requiredHeat.ordinal());
	}

	protected void decode(RegistryFriendlyByteBuf buffer) {
		ingredients.addAll(Ingredient.CONTENTS_STREAM_CODEC.apply(ByteBufCodecs.list())
			.decode(buffer));
		results.addAll(ProcessingOutput.STREAM_CODEC.apply(ByteBufCodecs.list())
			.decode(buffer));
		processingDuration = ByteBufCodecs.VAR_INT.decode(buffer);
		requiredHeat = HeatCondition.values()[ByteBufCodecs.VAR_INT.decode(buffer)];
	}

}
