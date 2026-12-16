package com.simibubi.create.content.decoration;

import java.util.ArrayList;
import java.util.List;

import com.simibubi.create.AllBlocks;
import com.simibubi.create.AllItems;
import com.simibubi.create.content.decoration.bracket.BracketBlock;
import com.simibubi.create.content.decoration.bracket.BracketBlockItem;

import net.minecraft.world.item.BlockItem;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.IronBarsBlock;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.state.BlockBehaviour.Properties;
import net.minecraft.world.level.material.MapColor;
import net.neoforged.neoforge.registries.DeferredBlock;
import net.neoforged.neoforge.registries.DeferredItem;

/**
 * Create's metal decoration blocks (D7): andesite / brass / copper ladders, bars and scaffolding, the weathered
 * iron block, and the wooden / metal brackets (items that attach to shafts, cogwheels and pipes).
 * Create registers them in {@code AllBlocks} through {@code BuilderTransformers.ladder} and
 * {@code MetalBarsGen.createBars}; the properties here are the ones those builders set. Kept in a holder like the
 * palette blocks (D4-D6) so the stage only adds an {@link #init} call and a creative tab loop.
 */
public final class MetalDecorationBlocks {

	/** Block items in Create's creative tab order. */
	public static final List<DeferredItem<? extends BlockItem>> ITEMS = new ArrayList<>();

	// Create: BuilderTransformers.ladder: Blocks.LADDER properties, map colour, copper sound; tag climbable
	public static final DeferredBlock<MetalLadderBlock> ANDESITE_LADDER = ladder("andesite_ladder", MapColor.STONE);
	public static final DeferredBlock<MetalLadderBlock> BRASS_LADDER = ladder("brass_ladder", MapColor.TERRACOTTA_YELLOW);
	public static final DeferredBlock<MetalLadderBlock> COPPER_LADDER = ladder("copper_ladder", MapColor.COLOR_ORANGE);

	// Create: MetalBarsGen.createBars: Blocks.IRON_BARS properties, copper sound, map colour; wrench pickup, fan transparent
	public static final DeferredBlock<IronBarsBlock> ANDESITE_BARS = bars("andesite_bars", MapColor.STONE);
	public static final DeferredBlock<IronBarsBlock> BRASS_BARS = bars("brass_bars", MapColor.TERRACOTTA_YELLOW);
	public static final DeferredBlock<IronBarsBlock> COPPER_BARS = bars("copper_bars", MapColor.COLOR_ORANGE);

	// Create: BuilderTransformers.scaffold: Blocks.SCAFFOLDING properties, map colour, copper sound; tag climbable;
	// MetalScaffoldingBlockItem (vanilla scaffolding placement); CT in AllCTBehaviours (MetalScaffoldingCTBehaviour)
	public static final DeferredBlock<MetalScaffoldingBlock> ANDESITE_SCAFFOLD =
		scaffold("andesite_scaffolding", MapColor.STONE);
	public static final DeferredBlock<MetalScaffoldingBlock> BRASS_SCAFFOLD =
		scaffold("brass_scaffolding", MapColor.TERRACOTTA_YELLOW);
	public static final DeferredBlock<MetalScaffoldingBlock> COPPER_SCAFFOLD =
		scaffold("copper_scaffolding", MapColor.COLOR_ORANGE);

	// Create: same builder as the industrial iron block
	public static final DeferredBlock<Block> WEATHERED_IRON_BLOCK = add(AllBlocks.BLOCKS.registerBlock(
		"weathered_iron_block", Block::new, p -> p.strength(3.0f, 6.0f)
			.requiresCorrectToolForDrops()
			.mapColor(MapColor.COLOR_GRAY)
			.sound(SoundType.NETHERITE_BLOCK)));

	// Create: block(BracketBlock::new), sound SCAFFOLDING / NETHERITE_BLOCK, BracketBlockItem; never placed itself
	public static final DeferredBlock<BracketBlock> WOODEN_BRACKET = bracket("wooden_bracket", SoundType.SCAFFOLDING);
	public static final DeferredBlock<BracketBlock> METAL_BRACKET = bracket("metal_bracket", SoundType.NETHERITE_BLOCK);

	/** Forces this class (and so the registrations above) to load; call before the registry events. */
	public static void init() {}

	private static <B extends Block> DeferredBlock<B> add(DeferredBlock<B> block) {
		ITEMS.add(AllItems.ITEMS.registerSimpleBlockItem(block));
		return block;
	}

	private static DeferredBlock<MetalLadderBlock> ladder(String id, MapColor color) {
		return add(AllBlocks.BLOCKS.registerBlock(id, MetalLadderBlock::new,
			() -> Properties.ofFullCopy(Blocks.LADDER)
				.mapColor(color)
				.sound(SoundType.COPPER)));
	}

	private static DeferredBlock<MetalScaffoldingBlock> scaffold(String id, MapColor color) {
		DeferredBlock<MetalScaffoldingBlock> block = AllBlocks.BLOCKS.registerBlock(id, MetalScaffoldingBlock::new,
			() -> Properties.ofFullCopy(Blocks.SCAFFOLDING)
				.mapColor(color)
				.sound(SoundType.COPPER));
		ITEMS.add(AllItems.ITEMS.registerItem(id, p -> new MetalScaffoldingBlockItem(block.get(), p),
			p -> p.useBlockDescriptionPrefix()));
		return block;
	}

	private static DeferredBlock<BracketBlock> bracket(String id, SoundType sound) {
		DeferredBlock<BracketBlock> block = AllBlocks.BLOCKS.registerBlock(id, BracketBlock::new, p -> p.sound(sound));
		ITEMS.add(AllItems.ITEMS.registerItem(id, p -> new BracketBlockItem(block.get(), p),
			p -> p.useBlockDescriptionPrefix()));
		return block;
	}

	private static DeferredBlock<IronBarsBlock> bars(String id, MapColor color) {
		return add(AllBlocks.BLOCKS.registerBlock(id, IronBarsBlock::new,
			() -> Properties.ofFullCopy(Blocks.IRON_BARS)
				.sound(SoundType.COPPER)
				.mapColor(color)));
	}

	private MetalDecorationBlocks() {}
}
