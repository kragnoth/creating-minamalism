package com.simibubi.create.content.decoration.palettes;

import java.util.ArrayList;
import java.util.List;

import com.simibubi.create.foundation.block.CopperBlockSet;

import net.minecraft.world.item.BlockItem;
import net.neoforged.neoforge.registries.DeferredItem;

/**
 * Create's copper shingles and tiles ({@code AllBlocks.COPPER_SHINGLES} / {@code COPPER_TILES} in Create): block, slab
 * and stairs in every weather state, plain and waxed. Kept out of {@code AllBlocks} like the other palette holders
 * (D4, D5) so the stage only adds an {@link #init} call and a creative tab loop.
 * <p>
 * Ids, for grep and {@code modkit check}: copper_shingles, copper_shingle_slab, copper_shingle_stairs, copper_tiles,
 * copper_tile_slab, copper_tile_stairs, each also with the prefixes exposed_, weathered_, oxidized_ and waxed_ (+ state).
 */
public final class CopperPaletteBlocks {

	public static final CopperBlockSet COPPER_SHINGLES =
		new CopperBlockSet("copper_shingles", "copper_roof_top", CopperBlockSet.DEFAULT_VARIANTS);
	public static final CopperBlockSet COPPER_TILES =
		new CopperBlockSet("copper_tiles", "copper_roof_top", CopperBlockSet.DEFAULT_VARIANTS);

	/** Every copper shingle / tile block item, in Create's order (creative tab). */
	public static final List<DeferredItem<BlockItem>> ITEMS = new ArrayList<>();

	static {
		ITEMS.addAll(COPPER_SHINGLES.getItems());
		ITEMS.addAll(COPPER_TILES.getItems());
	}

	/** Forces this class (and so the registrations above) to load; call before the registry events. */
	public static void init() {}

	private CopperPaletteBlocks() {}
}
