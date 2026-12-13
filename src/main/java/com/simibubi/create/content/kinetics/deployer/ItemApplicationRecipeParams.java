package com.simibubi.create.content.kinetics.deployer;

import net.minecraft.world.item.crafting.Ingredient;
import java.util.function.Function;

import com.mojang.serialization.Codec;
import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import com.simibubi.create.content.processing.recipe.ProcessingRecipeParams;

import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;

public class ItemApplicationRecipeParams extends ProcessingRecipeParams {

	public static final MapCodec<ItemApplicationRecipeParams> CODEC = RecordCodecBuilder.mapCodec(instance -> instance.group(
		codec(ItemApplicationRecipeParams::new).forGetter(Function.identity()),
		Codec.BOOL.optionalFieldOf("keep_held_item", false).forGetter(ItemApplicationRecipeParams::keepHeldItem)
	).apply(instance, (params, keepHeldItem) -> {
		params.keepHeldItem = keepHeldItem;
		return params;
	}));

	public static final StreamCodec<RegistryFriendlyByteBuf, ItemApplicationRecipeParams> STREAM_CODEC =
		streamCodec(ItemApplicationRecipeParams::new);

	protected boolean keepHeldItem;

	protected final boolean keepHeldItem() {
		return keepHeldItem;
	}

	@Override
	protected void encode(RegistryFriendlyByteBuf buffer) {
		super.encode(buffer);
		ByteBufCodecs.BOOL.encode(buffer, keepHeldItem);
	}

	@Override
	protected void decode(RegistryFriendlyByteBuf buffer) {
		super.decode(buffer);
		keepHeldItem = ByteBufCodecs.BOOL.decode(buffer);
	}

	/** Built in code (Create: {@code ItemApplicationRecipe.Builder}), e.g. for sand paper shown as deploying. */
	public static ItemApplicationRecipeParams of(Ingredient processed, Ingredient held,
		java.util.List<com.simibubi.create.content.processing.recipe.ProcessingOutput> results) {
		ItemApplicationRecipeParams params = new ItemApplicationRecipeParams();
		params.ingredients.add(processed);
		params.ingredients.add(held);
		params.results.addAll(results);
		return params;
	}

}
