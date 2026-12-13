package com.simibubi.create.content.equipment.sandPaper;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;

import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.world.item.ItemStack;

/**
 * Port of Create's SandPaperItemComponent (component id {@code create:sand_paper_polishing}): the one item a
 * sandpaper is currently polishing.
 * <p>
 * 26.1.2 / port changes: equality compares the held stack with {@link ItemStack#matches}; Create's version
 * compared the record to an {@code ItemStack}, which is never equal, so two sandpapers polishing the same item did
 * not stack-compare equal.
 */
public record SandPaperItemComponent(ItemStack item) {

	public static final Codec<SandPaperItemComponent> CODEC = RecordCodecBuilder.create(instance -> instance
		.group(ItemStack.OPTIONAL_CODEC.fieldOf("item")
			.forGetter(i -> i.item))
		.apply(instance, SandPaperItemComponent::new));

	public static final StreamCodec<RegistryFriendlyByteBuf, SandPaperItemComponent> STREAM_CODEC =
		StreamCodec.composite(ItemStack.OPTIONAL_STREAM_CODEC, i -> i.item, SandPaperItemComponent::new);

	@Override
	public boolean equals(Object other) {
		return other instanceof SandPaperItemComponent o && ItemStack.matches(item, o.item);
	}

	@Override
	public int hashCode() {
		return ItemStack.hashItemAndComponents(item);
	}

}
