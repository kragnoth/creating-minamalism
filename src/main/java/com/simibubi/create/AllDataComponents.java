package com.simibubi.create;

import java.util.function.Supplier;

import com.simibubi.create.content.processing.sequenced.SequencedAssemblyRecipe.SequencedAssembly;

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

	public static void register(IEventBus modEventBus) {
		COMPONENTS.register(modEventBus);
	}

}
