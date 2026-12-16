package com.simibubi.create.foundation.block;

import java.util.ArrayList;
import java.util.EnumMap;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.function.Function;
import java.util.function.Supplier;

import com.simibubi.create.AllBlocks;
import com.simibubi.create.AllItems;

import net.minecraft.world.item.BlockItem;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.SlabBlock;
import net.minecraft.world.level.block.StairBlock;
import net.minecraft.world.level.block.WeatheringCopper.WeatherState;
import net.minecraft.world.level.block.WeatheringCopperFullBlock;
import net.minecraft.world.level.block.WeatheringCopperSlabBlock;
import net.minecraft.world.level.block.WeatheringCopperStairBlock;
import net.minecraft.world.level.block.state.BlockBehaviour.Properties;
import net.neoforged.neoforge.registries.DeferredBlock;
import net.neoforged.neoforge.registries.DeferredItem;

/**
 * Port of Create's {@code CopperBlockSet}: one block per variant (block, slab, stairs), weather state and waxed flag,
 * with Create's ids ({@code [waxed_][exposed_|weathered_|oxidized_]<name>[_slab|_stairs]}, the variant ids using the
 * singular name). Create builds these with Registrate; this port registers them in {@link AllBlocks#BLOCKS} /
 * {@link AllItems#ITEMS}, and the generated data (models, loot, recipes) is committed as resources.
 * <p>
 * Weathering, waxing (honeycomb) and scraping (axe) need no code: unwaxed blocks are vanilla's
 * {@code WeatheringCopper*} classes, and the chains are NeoForge data maps
 * ({@code data/neoforge/data_maps/block/oxidizables.json} and {@code waxables.json}), which NeoForge's
 * {@code DataMapHooks} also reads backwards for scraping. Create filled those maps from {@code CopperRegistries}.
 */
public class CopperBlockSet {
	protected static final WeatherState[] WEATHER_STATES = WeatherState.values();
	protected static final int WEATHER_STATE_COUNT = WEATHER_STATES.length;

	protected static final Map<WeatherState, Supplier<Block>> BASE_BLOCKS = new EnumMap<>(WeatherState.class);

	static {
		BASE_BLOCKS.put(WeatherState.UNAFFECTED, () -> Blocks.COPPER_BLOCK);
		BASE_BLOCKS.put(WeatherState.EXPOSED, () -> Blocks.EXPOSED_COPPER);
		BASE_BLOCKS.put(WeatherState.WEATHERED, () -> Blocks.WEATHERED_COPPER);
		BASE_BLOCKS.put(WeatherState.OXIDIZED, () -> Blocks.OXIDIZED_COPPER);
	}

	public static final Variant[] DEFAULT_VARIANTS = {Variant.BLOCK, Variant.SLAB, Variant.STAIRS};

	protected final String name;
	protected final String endTextureName;
	protected final Variant[] variants;
	protected final Map<Variant, DeferredBlock<?>[]> entries = new HashMap<>();
	/** The block items, in registration order (creative tab). */
	protected final List<DeferredItem<BlockItem>> items = new ArrayList<>();

	public CopperBlockSet(String name, String endTextureName, Variant[] variants) {
		this.name = name;
		this.endTextureName = endTextureName;
		this.variants = variants;

		// Create's order: all unwaxed variants, then all waxed ones; each variant in weather order
		for (boolean waxed : new boolean[] {false, true}) {
			for (Variant variant : variants) {
				DeferredBlock<?>[] array = waxed ? entries.get(variant) : new DeferredBlock<?>[WEATHER_STATE_COUNT * 2];
				for (WeatherState state : WEATHER_STATES)
					array[getIndex(state, waxed)] = createEntry(variant, state, waxed);
				if (!waxed)
					entries.put(variant, array);
			}
		}
	}

	protected DeferredBlock<?> createEntry(Variant variant, WeatherState state, boolean waxed) {
		String id = getId(variant, state, waxed);
		Supplier<Block> base = BASE_BLOCKS.get(state);
		Function<Properties, ? extends Block> factory = switch (variant) {
			case BLOCK -> waxed ? Block::new : p -> new WeatheringCopperFullBlock(state, p);
			case SLAB -> waxed ? SlabBlock::new : p -> new WeatheringCopperSlabBlock(state, p);
			case STAIRS -> {
				if (!hasVariant(Variant.BLOCK))
					throw new IllegalStateException("Cannot add stairs to copper set '" + name + "' without the block variant");
				DeferredBlock<?> parent = get(Variant.BLOCK, state, waxed);
				yield waxed ? p -> new StairBlock(parent.get().defaultBlockState(), p)
					: p -> new WeatheringCopperStairBlock(state, parent.get().defaultBlockState(), p);
			}
		};
		DeferredBlock<?> block = AllBlocks.BLOCKS.registerBlock(id, factory, () -> Properties.ofFullCopy(base.get()));
		items.add(AllItems.ITEMS.registerSimpleBlockItem(block));
		return block;
	}

	/** Create's id for one block of this set. */
	public String getId(Variant variant, WeatherState state, boolean waxed) {
		String id = (waxed ? "waxed_" : "") + getWeatherStatePrefix(state) + name;
		if (!variant.suffix.isEmpty() && id.endsWith("s"))
			id = id.substring(0, id.length() - 1); // Create: Lang.nonPluralId
		return id + variant.suffix;
	}

	protected int getIndex(WeatherState state, boolean waxed) {
		return state.ordinal() + (waxed ? WEATHER_STATE_COUNT : 0);
	}

	public String getName() {
		return name;
	}

	public String getEndTextureName() {
		return endTextureName;
	}

	public Variant[] getVariants() {
		return variants;
	}

	public boolean hasVariant(Variant variant) {
		for (Variant v : variants)
			if (v == variant)
				return true;
		return false;
	}

	public DeferredBlock<?> get(Variant variant, WeatherState state, boolean waxed) {
		DeferredBlock<?>[] array = entries.get(variant);
		return array == null ? null : array[getIndex(state, waxed)];
	}

	public DeferredBlock<?> getStandard() {
		return get(Variant.BLOCK, WeatherState.UNAFFECTED, false);
	}

	public List<DeferredItem<BlockItem>> getItems() {
		return items;
	}

	public static String getWeatherStatePrefix(WeatherState state) {
		return state == WeatherState.UNAFFECTED ? "" : state.name().toLowerCase(Locale.ROOT) + "_";
	}

	/** Create's {@code BlockVariant}, {@code SlabVariant}, {@code StairVariant} (their datagen is committed data). */
	public enum Variant {
		BLOCK(""),
		SLAB("_slab"),
		STAIRS("_stairs");

		public final String suffix;

		Variant(String suffix) {
			this.suffix = suffix;
		}
	}
}
