package com.simibubi.create;

import java.util.function.Supplier;

import com.simibubi.create.content.equipment.sandPaper.SandPaperItemComponent;
import com.simibubi.create.content.processing.sequenced.SequencedAssemblyRecipe.SequencedAssembly;

import net.minecraft.core.BlockPos;
import net.minecraft.core.component.DataComponentType;
import net.minecraft.core.registries.Registries;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.registries.DeferredRegister;

/** The parts of Create's AllDataComponents used so far. Ids match Create's. */
public class AllDataComponents {

	public static final DeferredRegister.DataComponents COMPONENTS =
		DeferredRegister.createDataComponents(Registries.DATA_COMPONENT_TYPE, Create.ID);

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

	public static void register(IEventBus modEventBus) {
		COMPONENTS.register(modEventBus);
	}

}
