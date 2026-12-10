package com.simibubi.create.content.processing.recipe;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;

import net.minecraft.core.component.DataComponentPatch;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.util.ExtraCodecs;
import net.minecraft.util.RandomSource;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;

/**
 * Port of Create's ProcessingOutput: a result stack with a chance. JSON:
 * {@code {"id": "...", "count": 1, "components": {...}, "chance": 1.0}}.
 * The pre-6.0.3 "item" format and datagen-only outputs are dropped.
 */
public class ProcessingOutput {

	public static final ProcessingOutput EMPTY = new ProcessingOutput(Items.AIR, 1, DataComponentPatch.EMPTY, 1);

	public static final Codec<ProcessingOutput> CODEC = RecordCodecBuilder.create(i -> i.group(
		BuiltInRegistries.ITEM.byNameCodec().fieldOf("id").forGetter(s -> s.item),
		ExtraCodecs.intRange(1, 99).optionalFieldOf("count", 1).forGetter(s -> s.count),
		DataComponentPatch.CODEC.optionalFieldOf("components", DataComponentPatch.EMPTY).forGetter(s -> s.patch),
		ExtraCodecs.POSITIVE_FLOAT.optionalFieldOf("chance", 1F).forGetter(s -> s.chance)
	).apply(i, ProcessingOutput::new));

	public static final StreamCodec<RegistryFriendlyByteBuf, ProcessingOutput> STREAM_CODEC = StreamCodec.composite(
		ByteBufCodecs.registry(Registries.ITEM), i -> i.item,
		ByteBufCodecs.VAR_INT, i -> i.count,
		DataComponentPatch.STREAM_CODEC, i -> i.patch,
		ByteBufCodecs.FLOAT, i -> i.chance,
		ProcessingOutput::new
	);

	private final Item item;
	private final int count;
	private final DataComponentPatch patch;
	private final float chance;

	public ProcessingOutput(ItemStack stack, float chance) {
		this(stack.getItem(), stack.getCount(), stack.getComponentsPatch(), chance);
	}

	public ProcessingOutput(Item item, int count, DataComponentPatch patch, float chance) {
		this.item = item;
		this.count = count;
		this.patch = patch;
		this.chance = chance;
	}

	private ItemStack getStack(int count) {
		ItemStack stack = new ItemStack(item, count);
		if (!patch.isEmpty())
			stack.applyComponents(patch);
		return stack;
	}

	public ItemStack getStack() {
		return getStack(count);
	}

	/** The output item, without building an ItemStack (safe during datapack loading). */
	public Item getItem() {
		return item;
	}

	public float getChance() {
		return chance;
	}

	public ItemStack rollOutput(RandomSource randomSource) {
		if (chance < 1F) {
			int count = this.count;
			for (int roll = 0; roll < this.count; roll++)
				if (randomSource.nextFloat() > chance)
					count--;
			if (count == 0)
				return ItemStack.EMPTY;
			return getStack(count);
		}
		return getStack();
	}

}
