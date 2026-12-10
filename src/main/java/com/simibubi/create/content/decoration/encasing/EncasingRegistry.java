package com.simibubi.create.content.decoration.encasing;

import java.util.HashMap;
import java.util.Map;
import java.util.function.Supplier;

import org.jspecify.annotations.Nullable;

import net.minecraft.world.level.block.Block;

/**
 * Port of Create's EncasingRegistry: which encased block a base block turns into. One entry per base block
 * (the casing is a property of the encased block, see {@link CasingType}). Filled lazily from suppliers so
 * it can be declared during registration.
 */
public class EncasingRegistry {

	private static final Map<Supplier<? extends Block>, Supplier<? extends Block>> PENDING = new HashMap<>();
	private static @Nullable Map<Block, Block> variants;

	public static void addVariant(Supplier<? extends Block> base, Supplier<? extends Block> encased) {
		PENDING.put(base, encased);
		variants = null;
	}

	public static @Nullable Block getEncased(Block base) {
		if (variants == null) {
			Map<Block, Block> built = new HashMap<>();
			PENDING.forEach((b, e) -> built.put(b.get(), e.get()));
			variants = built;
		}
		return variants.get(base);
	}

}
