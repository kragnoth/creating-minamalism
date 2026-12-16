package com.simibubi.create;

import java.util.List;
import java.util.function.Supplier;

import com.mojang.serialization.Codec;
import com.simibubi.create.content.equipment.sandPaper.SandPaperItemComponent;
import com.simibubi.create.content.logistics.filter.AttributeFilterWhitelistMode;
import com.simibubi.create.content.logistics.item.filter.attribute.ItemAttribute.ItemAttributeEntry;
import com.simibubi.create.content.processing.sequenced.SequencedAssemblyRecipe.SequencedAssembly;
import com.simibubi.create.foundation.lib.codecs.CatnipStreamCodecBuilders;

import net.minecraft.core.BlockPos;
import net.minecraft.core.component.DataComponentType;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.world.item.component.ItemContainerContents;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.registries.DeferredRegister;

import net.minecraft.util.ExtraCodecs;
/** The parts of Create's AllDataComponents used so far. Ids match Create's. */
public class AllDataComponents {

	public static final DeferredRegister.DataComponents COMPONENTS =
		DeferredRegister.createDataComponents(Registries.DATA_COMPONENT_TYPE, Create.ID);

	/** E1: air in a backtank (Create's component id, spelling included). */
	public static final Supplier<DataComponentType<Integer>> BACKTANK_AIR =
		COMPONENTS.registerComponentType("banktank_air", builder -> builder.persistent(ExtraCodecs.NON_NEGATIVE_INT)
			.networkSynchronized(ByteBufCodecs.VAR_INT));
	/** E1 port addition: diving boot weights released with the toggle key (absent = Create behaviour). */
	public static final Supplier<DataComponentType<Boolean>> DIVING_BOOTS_RELEASED =
		COMPONENTS.registerComponentType("diving_boots_released", builder -> builder.persistent(Codec.BOOL)
			.networkSynchronized(ByteBufCodecs.BOOL));
	public static final Supplier<DataComponentType<SequencedAssembly>> SEQUENCED_ASSEMBLY =
		COMPONENTS.registerComponentType("sequenced_assembly", builder -> builder.persistent(SequencedAssembly.CODEC)
			.networkSynchronized(SequencedAssembly.STREAM_CODEC));

	/** The first shaft clicked with a belt connector. */
	public static final Supplier<DataComponentType<BlockPos>> BELT_FIRST_SHAFT =
		COMPONENTS.registerComponentType("belt_first_shaft", builder -> builder.persistent(BlockPos.CODEC)
			.networkSynchronized(BlockPos.STREAM_CODEC));

	/** The item a sandpaper is polishing right now. */
	public static final Supplier<DataComponentType<SandPaperItemComponent>> SAND_PAPER_POLISHING =
		COMPONENTS.registerComponentType("sand_paper_polishing", builder -> builder.persistent(SandPaperItemComponent.CODEC)
			.networkSynchronized(SandPaperItemComponent.STREAM_CODEC));

	// Filters (list filter / attribute filter)
	public static final Supplier<DataComponentType<ItemContainerContents>> FILTER_ITEMS =
		COMPONENTS.registerComponentType("filter_items", builder -> builder.persistent(ItemContainerContents.CODEC)
			.networkSynchronized(ItemContainerContents.STREAM_CODEC));

	// These 2 are placed on items inside filters and not the filter itself
	public static final Supplier<DataComponentType<Boolean>> FILTER_ITEMS_RESPECT_NBT =
		COMPONENTS.registerComponentType("filter_items_respect_nbt", builder -> builder.persistent(Codec.BOOL)
			.networkSynchronized(ByteBufCodecs.BOOL));

	public static final Supplier<DataComponentType<Boolean>> FILTER_ITEMS_BLACKLIST =
		COMPONENTS.registerComponentType("filter_items_blacklist", builder -> builder.persistent(Codec.BOOL)
			.networkSynchronized(ByteBufCodecs.BOOL));

	public static final Supplier<DataComponentType<AttributeFilterWhitelistMode>> ATTRIBUTE_FILTER_WHITELIST_MODE =
		COMPONENTS.registerComponentType("attribute_filter_whitelist_mode", builder -> builder
			.persistent(AttributeFilterWhitelistMode.CODEC)
			.networkSynchronized(AttributeFilterWhitelistMode.STREAM_CODEC));

	public static final Supplier<DataComponentType<List<ItemAttributeEntry>>> ATTRIBUTE_FILTER_MATCHED_ATTRIBUTES =
		COMPONENTS.registerComponentType("attribute_filter_matched_attributes", builder -> builder
			.persistent(ItemAttributeEntry.CODEC.listOf())
			.networkSynchronized(CatnipStreamCodecBuilders.list(ItemAttributeEntry.STREAM_CODEC)));

	public static void register(IEventBus modEventBus) {
		COMPONENTS.register(modEventBus);
	}

}
