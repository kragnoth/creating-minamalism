package com.simibubi.create.content.decoration.palettes;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.function.Supplier;

import com.simibubi.create.AllBlocks;
import com.simibubi.create.AllItems;

import net.minecraft.world.item.BlockItem;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.RotatedPillarBlock;
import net.minecraft.world.level.block.SlabBlock;
import net.minecraft.world.level.block.StairBlock;
import net.minecraft.world.level.block.WallBlock;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.neoforged.neoforge.registries.DeferredBlock;
import net.neoforged.neoforge.registries.DeferredItem;

/**
 * Port of Create's palette patterns for vanilla stones ({@code AllPaletteStoneTypes} GRANITE, DIORITE, ANDESITE,
 * CALCITE, DRIPSTONE, DEEPSLATE, TUFF with {@code PaletteBlockPattern.VANILLA_RANGE}): cut, polished cut, cut bricks and
 * small bricks (each with stairs, slab and wall), layered and pillar. There is no base block: the vanilla block is the
 * base, so only the patterns are registered. Same ids and registration shape as {@link AllPaletteBlocks}.
 * <p>
 * The items are kept in their own {@link #ITEMS} list because Create's creative tab lists the vanilla stones before
 * asurine; {@code AllCreativeModeTabs} adds this list ahead of {@code AllPaletteBlocks.ITEMS}. Connected textures for
 * the layered and pillar blocks are added in {@code AllCTBehaviours} through {@link #get}.
 */
public final class VanillaPaletteBlocks {

	/** Every vanilla-stone palette block item, in registration order (creative tab). */
	public static final List<DeferredItem<BlockItem>> ITEMS = new ArrayList<>();
	private static final Map<String, DeferredBlock<? extends Block>> BY_ID = new LinkedHashMap<>();

	/** The vanilla stones, in Create's order; {@code id} is the name used in the palette block ids and textures. */
	public enum Stone {
		GRANITE("granite", () -> Blocks.GRANITE),
		DIORITE("diorite", () -> Blocks.DIORITE),
		ANDESITE("andesite", () -> Blocks.ANDESITE),
		CALCITE("calcite", () -> Blocks.CALCITE),
		DRIPSTONE("dripstone", () -> Blocks.DRIPSTONE_BLOCK),
		DEEPSLATE("deepslate", () -> Blocks.DEEPSLATE),
		TUFF("tuff", () -> Blocks.TUFF);

		public final String id;
		final Supplier<Block> vanilla;

		Stone(String id, Supplier<Block> vanilla) {
			this.id = id;
			this.vanilla = vanilla;
		}
	}

	/** Looks a block up by its id (for example {@code "cut_granite_stairs"}); null if it is not one of these. */
	public static DeferredBlock<? extends Block> get(String id) {
		return BY_ID.get(id);
	}

	/** Forces this class (and so the registrations below) to load; call before the registry events. */
	public static void init() {}

	private static <B extends Block> DeferredBlock<B> add(String id, DeferredBlock<B> block) {
		BY_ID.put(id, block);
		ITEMS.add(AllItems.ITEMS.registerSimpleBlockItem(block));
		return block;
	}

	private static DeferredBlock<Block> cube(Stone stone, String id) {
		return add(id, AllBlocks.BLOCKS.registerBlock(id, Block::new,
			() -> BlockBehaviour.Properties.ofFullCopy(stone.vanilla.get())));
	}

	private static void pillar(Stone stone, String id) {
		add(id, AllBlocks.BLOCKS.registerBlock(id, RotatedPillarBlock::new,
			() -> BlockBehaviour.Properties.ofFullCopy(stone.vanilla.get())));
	}

	private static void stairs(Stone stone, DeferredBlock<Block> parent, String id) {
		add(id, AllBlocks.BLOCKS.registerBlock(id, p -> new StairBlock(parent.get().defaultBlockState(), p),
			() -> BlockBehaviour.Properties.ofFullCopy(stone.vanilla.get())));
	}

	private static void slab(Stone stone, String id) {
		add(id, AllBlocks.BLOCKS.registerBlock(id, SlabBlock::new,
			() -> BlockBehaviour.Properties.ofFullCopy(stone.vanilla.get())));
	}

	private static void wall(Stone stone, String id) {
		add(id, AllBlocks.BLOCKS.registerBlock(id, WallBlock::new,
			() -> BlockBehaviour.Properties.ofFullCopy(stone.vanilla.get())
				.forceSolidOn()));
	}

	// The ids are written out (not built from the stone name) so `modkit check` and grep can see every registration.
	static {
		// granite
		{
			Stone s = Stone.GRANITE;
			DeferredBlock<Block> cut_granite = cube(s, "cut_granite");
			stairs(s, cut_granite, "cut_granite_stairs");
			slab(s, "cut_granite_slab");
			wall(s, "cut_granite_wall");
			DeferredBlock<Block> polished_cut_granite = cube(s, "polished_cut_granite");
			stairs(s, polished_cut_granite, "polished_cut_granite_stairs");
			slab(s, "polished_cut_granite_slab");
			wall(s, "polished_cut_granite_wall");
			DeferredBlock<Block> cut_granite_bricks = cube(s, "cut_granite_bricks");
			stairs(s, cut_granite_bricks, "cut_granite_brick_stairs");
			slab(s, "cut_granite_brick_slab");
			wall(s, "cut_granite_brick_wall");
			DeferredBlock<Block> small_granite_bricks = cube(s, "small_granite_bricks");
			stairs(s, small_granite_bricks, "small_granite_brick_stairs");
			slab(s, "small_granite_brick_slab");
			wall(s, "small_granite_brick_wall");
			cube(s, "layered_granite");
			pillar(s, "granite_pillar");
		}
		// diorite
		{
			Stone s = Stone.DIORITE;
			DeferredBlock<Block> cut_diorite = cube(s, "cut_diorite");
			stairs(s, cut_diorite, "cut_diorite_stairs");
			slab(s, "cut_diorite_slab");
			wall(s, "cut_diorite_wall");
			DeferredBlock<Block> polished_cut_diorite = cube(s, "polished_cut_diorite");
			stairs(s, polished_cut_diorite, "polished_cut_diorite_stairs");
			slab(s, "polished_cut_diorite_slab");
			wall(s, "polished_cut_diorite_wall");
			DeferredBlock<Block> cut_diorite_bricks = cube(s, "cut_diorite_bricks");
			stairs(s, cut_diorite_bricks, "cut_diorite_brick_stairs");
			slab(s, "cut_diorite_brick_slab");
			wall(s, "cut_diorite_brick_wall");
			DeferredBlock<Block> small_diorite_bricks = cube(s, "small_diorite_bricks");
			stairs(s, small_diorite_bricks, "small_diorite_brick_stairs");
			slab(s, "small_diorite_brick_slab");
			wall(s, "small_diorite_brick_wall");
			cube(s, "layered_diorite");
			pillar(s, "diorite_pillar");
		}
		// andesite
		{
			Stone s = Stone.ANDESITE;
			DeferredBlock<Block> cut_andesite = cube(s, "cut_andesite");
			stairs(s, cut_andesite, "cut_andesite_stairs");
			slab(s, "cut_andesite_slab");
			wall(s, "cut_andesite_wall");
			DeferredBlock<Block> polished_cut_andesite = cube(s, "polished_cut_andesite");
			stairs(s, polished_cut_andesite, "polished_cut_andesite_stairs");
			slab(s, "polished_cut_andesite_slab");
			wall(s, "polished_cut_andesite_wall");
			DeferredBlock<Block> cut_andesite_bricks = cube(s, "cut_andesite_bricks");
			stairs(s, cut_andesite_bricks, "cut_andesite_brick_stairs");
			slab(s, "cut_andesite_brick_slab");
			wall(s, "cut_andesite_brick_wall");
			DeferredBlock<Block> small_andesite_bricks = cube(s, "small_andesite_bricks");
			stairs(s, small_andesite_bricks, "small_andesite_brick_stairs");
			slab(s, "small_andesite_brick_slab");
			wall(s, "small_andesite_brick_wall");
			cube(s, "layered_andesite");
			pillar(s, "andesite_pillar");
		}
		// calcite
		{
			Stone s = Stone.CALCITE;
			DeferredBlock<Block> cut_calcite = cube(s, "cut_calcite");
			stairs(s, cut_calcite, "cut_calcite_stairs");
			slab(s, "cut_calcite_slab");
			wall(s, "cut_calcite_wall");
			DeferredBlock<Block> polished_cut_calcite = cube(s, "polished_cut_calcite");
			stairs(s, polished_cut_calcite, "polished_cut_calcite_stairs");
			slab(s, "polished_cut_calcite_slab");
			wall(s, "polished_cut_calcite_wall");
			DeferredBlock<Block> cut_calcite_bricks = cube(s, "cut_calcite_bricks");
			stairs(s, cut_calcite_bricks, "cut_calcite_brick_stairs");
			slab(s, "cut_calcite_brick_slab");
			wall(s, "cut_calcite_brick_wall");
			DeferredBlock<Block> small_calcite_bricks = cube(s, "small_calcite_bricks");
			stairs(s, small_calcite_bricks, "small_calcite_brick_stairs");
			slab(s, "small_calcite_brick_slab");
			wall(s, "small_calcite_brick_wall");
			cube(s, "layered_calcite");
			pillar(s, "calcite_pillar");
		}
		// dripstone
		{
			Stone s = Stone.DRIPSTONE;
			DeferredBlock<Block> cut_dripstone = cube(s, "cut_dripstone");
			stairs(s, cut_dripstone, "cut_dripstone_stairs");
			slab(s, "cut_dripstone_slab");
			wall(s, "cut_dripstone_wall");
			DeferredBlock<Block> polished_cut_dripstone = cube(s, "polished_cut_dripstone");
			stairs(s, polished_cut_dripstone, "polished_cut_dripstone_stairs");
			slab(s, "polished_cut_dripstone_slab");
			wall(s, "polished_cut_dripstone_wall");
			DeferredBlock<Block> cut_dripstone_bricks = cube(s, "cut_dripstone_bricks");
			stairs(s, cut_dripstone_bricks, "cut_dripstone_brick_stairs");
			slab(s, "cut_dripstone_brick_slab");
			wall(s, "cut_dripstone_brick_wall");
			DeferredBlock<Block> small_dripstone_bricks = cube(s, "small_dripstone_bricks");
			stairs(s, small_dripstone_bricks, "small_dripstone_brick_stairs");
			slab(s, "small_dripstone_brick_slab");
			wall(s, "small_dripstone_brick_wall");
			cube(s, "layered_dripstone");
			pillar(s, "dripstone_pillar");
		}
		// deepslate
		{
			Stone s = Stone.DEEPSLATE;
			DeferredBlock<Block> cut_deepslate = cube(s, "cut_deepslate");
			stairs(s, cut_deepslate, "cut_deepslate_stairs");
			slab(s, "cut_deepslate_slab");
			wall(s, "cut_deepslate_wall");
			DeferredBlock<Block> polished_cut_deepslate = cube(s, "polished_cut_deepslate");
			stairs(s, polished_cut_deepslate, "polished_cut_deepslate_stairs");
			slab(s, "polished_cut_deepslate_slab");
			wall(s, "polished_cut_deepslate_wall");
			DeferredBlock<Block> cut_deepslate_bricks = cube(s, "cut_deepslate_bricks");
			stairs(s, cut_deepslate_bricks, "cut_deepslate_brick_stairs");
			slab(s, "cut_deepslate_brick_slab");
			wall(s, "cut_deepslate_brick_wall");
			DeferredBlock<Block> small_deepslate_bricks = cube(s, "small_deepslate_bricks");
			stairs(s, small_deepslate_bricks, "small_deepslate_brick_stairs");
			slab(s, "small_deepslate_brick_slab");
			wall(s, "small_deepslate_brick_wall");
			cube(s, "layered_deepslate");
			pillar(s, "deepslate_pillar");
		}
		// tuff
		{
			Stone s = Stone.TUFF;
			DeferredBlock<Block> cut_tuff = cube(s, "cut_tuff");
			stairs(s, cut_tuff, "cut_tuff_stairs");
			slab(s, "cut_tuff_slab");
			wall(s, "cut_tuff_wall");
			DeferredBlock<Block> polished_cut_tuff = cube(s, "polished_cut_tuff");
			stairs(s, polished_cut_tuff, "polished_cut_tuff_stairs");
			slab(s, "polished_cut_tuff_slab");
			wall(s, "polished_cut_tuff_wall");
			DeferredBlock<Block> cut_tuff_bricks = cube(s, "cut_tuff_bricks");
			stairs(s, cut_tuff_bricks, "cut_tuff_brick_stairs");
			slab(s, "cut_tuff_brick_slab");
			wall(s, "cut_tuff_brick_wall");
			DeferredBlock<Block> small_tuff_bricks = cube(s, "small_tuff_bricks");
			stairs(s, small_tuff_bricks, "small_tuff_brick_stairs");
			slab(s, "small_tuff_brick_slab");
			wall(s, "small_tuff_brick_wall");
			cube(s, "layered_tuff");
			pillar(s, "tuff_pillar");
		}
	}

	private VanillaPaletteBlocks() {}

}
