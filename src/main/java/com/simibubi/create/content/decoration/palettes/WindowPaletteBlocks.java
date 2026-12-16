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
import net.minecraft.world.level.block.TransparentBlock;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.material.MapColor;
import net.neoforged.neoforge.registries.DeferredBlock;
import net.neoforged.neoforge.registries.DeferredItem;

/**
 * Port of the "Windows and Glass" part of Create's {@code AllPaletteBlocks} and of {@code WindowGen}: tiled glass,
 * three framed glass blocks, eleven wooden windows, ornate / industrial / weathered iron windows, and a pane for each.
 * Same registration style as {@link AllPaletteBlocks}: explicit ids, no Registrate.
 * <p>
 * Properties are {@code ofFullCopy} of vanilla glass (blocks; Create: {@code initialProperties(GLASS)} + never-spawn /
 * never-conductor / never-suffocating / never-view-blocking, all already on glass) or glass pane, with the map colour of
 * the planks / iron (panes: of their window). Block render layers need no registration in 26.1.2: the layer is taken
 * from each sprite's transparency (cutout for the framed and iron windows, translucent for the birch and weathered iron
 * windows, whose textures have translucent pixels). Connected textures are registered in {@code AllCTBehaviours}.
 * Loot (silk touch only), recipes, models and lang are in the staged resources; tags are added by {@code apply.py}.
 */
public final class WindowPaletteBlocks {

	/** Every window / glass block item, in registration order (creative tab). */
	public static final List<DeferredItem<BlockItem>> ITEMS = new ArrayList<>();
	private static final Map<String, DeferredBlock<? extends Block>> BY_ID = new LinkedHashMap<>();

	/** Looks a block up by its id (for example {@code "oak_window_pane"}); null if it is not one of these. */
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

	/** Create: a plain {@code TransparentBlock} (its constructor is protected in 26.1.2, hence the subclass). */
	private static DeferredBlock<TransparentBlock> tiledGlass(String id) {
		return add(id, AllBlocks.BLOCKS.registerBlock(id, p -> new TransparentBlock(p) {},
			() -> BlockBehaviour.Properties.ofFullCopy(Blocks.GLASS)));
	}

	private static DeferredBlock<ConnectedGlassBlock> framedGlass(String id) {
		return add(id, AllBlocks.BLOCKS.registerBlock(id, ConnectedGlassBlock::new,
			() -> BlockBehaviour.Properties.ofFullCopy(Blocks.GLASS)));
	}

	private static DeferredBlock<WindowBlock> window(String id, boolean translucent, Supplier<MapColor> color) {
		return add(id, AllBlocks.BLOCKS.registerBlock(id, p -> new WindowBlock(p, translucent),
			() -> BlockBehaviour.Properties.ofFullCopy(Blocks.GLASS)
				.mapColor(color.get())));
	}

	private static DeferredBlock<GlassPaneBlock> standardPane(String id, DeferredBlock<? extends Block> parent) {
		return add(id, AllBlocks.BLOCKS.registerBlock(id, GlassPaneBlock::new,
			() -> BlockBehaviour.Properties.ofFullCopy(Blocks.GLASS_PANE)
				.mapColor(parent.get()
					.defaultMapColor())));
	}

	private static DeferredBlock<ConnectedGlassPaneBlock> connectedPane(String id, DeferredBlock<? extends Block> parent) {
		return add(id, AllBlocks.BLOCKS.registerBlock(id, ConnectedGlassPaneBlock::new,
			() -> BlockBehaviour.Properties.ofFullCopy(Blocks.GLASS_PANE)
				.mapColor(parent.get()
					.defaultMapColor())));
	}

	// The ids are written out (not built from the wood name) so `modkit check` and grep can see every registration.
	static {
		// Windows and glass, in Create's registration order
		DeferredBlock<TransparentBlock> tiledGlass = tiledGlass("tiled_glass");
		DeferredBlock<ConnectedGlassBlock> framedGlass = framedGlass("framed_glass");
		DeferredBlock<ConnectedGlassBlock> horizontalFramedGlass = framedGlass("horizontal_framed_glass");
		DeferredBlock<ConnectedGlassBlock> verticalFramedGlass = framedGlass("vertical_framed_glass");
		standardPane("tiled_glass_pane", tiledGlass);
		connectedPane("framed_glass_pane", framedGlass);
		connectedPane("horizontal_framed_glass_pane", horizontalFramedGlass);
		connectedPane("vertical_framed_glass_pane", verticalFramedGlass);
		DeferredBlock<WindowBlock> oak_window = window("oak_window", false, () -> Blocks.OAK_PLANKS.defaultMapColor());
		DeferredBlock<WindowBlock> spruce_window = window("spruce_window", false, () -> Blocks.SPRUCE_PLANKS.defaultMapColor());
		DeferredBlock<WindowBlock> birch_window = window("birch_window", true, () -> Blocks.BIRCH_PLANKS.defaultMapColor());
		DeferredBlock<WindowBlock> jungle_window = window("jungle_window", false, () -> Blocks.JUNGLE_PLANKS.defaultMapColor());
		DeferredBlock<WindowBlock> acacia_window = window("acacia_window", false, () -> Blocks.ACACIA_PLANKS.defaultMapColor());
		DeferredBlock<WindowBlock> dark_oak_window = window("dark_oak_window", false, () -> Blocks.DARK_OAK_PLANKS.defaultMapColor());
		DeferredBlock<WindowBlock> mangrove_window = window("mangrove_window", false, () -> Blocks.MANGROVE_PLANKS.defaultMapColor());
		DeferredBlock<WindowBlock> crimson_window = window("crimson_window", false, () -> Blocks.CRIMSON_PLANKS.defaultMapColor());
		DeferredBlock<WindowBlock> warped_window = window("warped_window", false, () -> Blocks.WARPED_PLANKS.defaultMapColor());
		DeferredBlock<WindowBlock> cherry_window = window("cherry_window", false, () -> Blocks.CHERRY_PLANKS.defaultMapColor());
		DeferredBlock<WindowBlock> bamboo_window = window("bamboo_window", false, () -> Blocks.BAMBOO_PLANKS.defaultMapColor());
		DeferredBlock<WindowBlock> ornate_iron_window = window("ornate_iron_window", false, () -> MapColor.TERRACOTTA_LIGHT_GRAY);
		DeferredBlock<WindowBlock> industrial_iron_window = window("industrial_iron_window", false, () -> MapColor.COLOR_GRAY);
		DeferredBlock<WindowBlock> weathered_iron_window = window("weathered_iron_window", true, () -> MapColor.TERRACOTTA_LIGHT_GRAY);
		connectedPane("oak_window_pane", oak_window);
		connectedPane("spruce_window_pane", spruce_window);
		connectedPane("birch_window_pane", birch_window);
		connectedPane("jungle_window_pane", jungle_window);
		connectedPane("acacia_window_pane", acacia_window);
		connectedPane("dark_oak_window_pane", dark_oak_window);
		connectedPane("mangrove_window_pane", mangrove_window);
		connectedPane("crimson_window_pane", crimson_window);
		connectedPane("warped_window_pane", warped_window);
		connectedPane("cherry_window_pane", cherry_window);
		connectedPane("bamboo_window_pane", bamboo_window);
		connectedPane("ornate_iron_window_pane", ornate_iron_window);
		connectedPane("industrial_iron_window_pane", industrial_iron_window);
		connectedPane("weathered_iron_window_pane", weathered_iron_window);
	}

	private WindowPaletteBlocks() {}

}
