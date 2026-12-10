package com.simibubi.create.content.decoration.encasing;

import java.util.function.Supplier;

import org.jspecify.annotations.Nullable;

import com.simibubi.create.AllBlocks;

import net.minecraft.util.StringRepresentable;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.properties.EnumProperty;

/**
 * NOT in Create (Create registers one block per casing). The casings a block can wear, stored as the
 * {@link #PROPERTY casing} block state property so every casing variant stays the same block (and the same
 * block entity, item, recipes, catalysts and JEI entries) as the base machine. Add brass here once brass and
 * its casing are ported; models are chosen per value in the blockstates.
 */
public enum CasingType implements StringRepresentable {

	ANDESITE("andesite", AllBlocks.ANDESITE_CASING),
	COPPER("copper", AllBlocks.COPPER_CASING);

	public static final EnumProperty<CasingType> PROPERTY = EnumProperty.create("casing", CasingType.class);

	private final String name;
	private final Supplier<? extends Block> block;

	CasingType(String name, Supplier<? extends Block> block) {
		this.name = name;
		this.block = block;
	}

	public Block getBlock() {
		return block.get();
	}

	/** The casing this item places, or null if it is not a casing. */
	public static @Nullable CasingType fromItem(ItemStack stack) {
		if (stack.isEmpty())
			return null;
		for (CasingType type : values())
			if (stack.is(type.getBlock()
				.asItem()))
				return type;
		return null;
	}

	@Override
	public String getSerializedName() {
		return name;
	}

}
