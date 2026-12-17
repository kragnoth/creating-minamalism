package com.simibubi.create.content.decoration.slidingDoor;

import java.util.ArrayList;
import java.util.List;
import java.util.function.Function;

import com.simibubi.create.AllBlocks;
import com.simibubi.create.AllItems;
import com.simibubi.create.content.decoration.TrainTrapdoorBlock;

import net.minecraft.world.item.BlockItem;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.material.MapColor;
import net.neoforged.neoforge.registries.DeferredBlock;
import net.neoforged.neoforge.registries.DeferredItem;

/**
 * Port of the sliding doors and train / framed glass trapdoors from Create's {@code AllBlocks} and
 * {@code BuilderTransformers.slidingDoor / trapdoor}. Same registration style as the palettes: explicit ids, no
 * Registrate. Doors copy the iron door ({@code requiresCorrectToolForDrops}, strength 3 / 6, no occlusion); the train
 * trapdoors copy the gold block (Create's {@code SharedProperties.softMetal}). Loot, recipes, models, tags and lang
 * are staged resources; interaction / movement behaviours and connected textures are registered by {@code apply.py}.
 */
public final class SlidingDoorBlocks {

	/** Every door / trapdoor block item, in registration order (creative tab). */
	public static final List<DeferredItem<BlockItem>> ITEMS = new ArrayList<>();

	static {
		SlidingDoorPartials.init();
	}

	public static final DeferredBlock<SlidingDoorBlock> ANDESITE_DOOR =
		door("andesite_door", p -> SlidingDoorBlock.stone(p, true), MapColor.STONE);
	public static final DeferredBlock<SlidingDoorBlock> BRASS_DOOR =
		door("brass_door", p -> SlidingDoorBlock.stone(p, false), MapColor.TERRACOTTA_YELLOW);
	public static final DeferredBlock<SlidingDoorBlock> COPPER_DOOR =
		door("copper_door", p -> SlidingDoorBlock.stone(p, true), MapColor.COLOR_ORANGE);
	public static final DeferredBlock<SlidingDoorBlock> TRAIN_DOOR =
		door("train_door", p -> SlidingDoorBlock.metal(p, false), MapColor.TERRACOTTA_CYAN);
	public static final DeferredBlock<TrainTrapdoorBlock> TRAIN_TRAPDOOR = add(AllBlocks.BLOCKS.registerBlock(
		"train_trapdoor", TrainTrapdoorBlock::metal,
		() -> BlockBehaviour.Properties.ofFullCopy(Blocks.GOLD_BLOCK)
			.mapColor(MapColor.TERRACOTTA_CYAN)));
	public static final DeferredBlock<SlidingDoorBlock> FRAMED_GLASS_DOOR =
		door("framed_glass_door", p -> SlidingDoorBlock.glass(p, false), MapColor.NONE);
	public static final DeferredBlock<TrainTrapdoorBlock> FRAMED_GLASS_TRAPDOOR = add(AllBlocks.BLOCKS.registerBlock(
		"framed_glass_trapdoor", TrainTrapdoorBlock::glass,
		() -> BlockBehaviour.Properties.ofFullCopy(Blocks.GOLD_BLOCK)
			.mapColor(MapColor.NONE)
			.noOcclusion()));

	private static DeferredBlock<SlidingDoorBlock> door(String id,
		Function<BlockBehaviour.Properties, SlidingDoorBlock> factory, MapColor color) {
		return add(AllBlocks.BLOCKS.registerBlock(id, factory, () -> BlockBehaviour.Properties.ofFullCopy(Blocks.IRON_DOOR)
			.requiresCorrectToolForDrops()
			.strength(3.0F, 6.0F)
			.mapColor(color)
			.noOcclusion()));
	}

	private static <B extends Block> DeferredBlock<B> add(DeferredBlock<B> block) {
		ITEMS.add(AllItems.ITEMS.registerSimpleBlockItem(block));
		return block;
	}

	/** Forces this class (and so the registrations above) to load; call before the registry events. */
	public static void init() {}

	private SlidingDoorBlocks() {}
}
