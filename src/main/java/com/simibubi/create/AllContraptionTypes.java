package com.simibubi.create;

import java.util.HashMap;
import java.util.Map;
import java.util.function.Supplier;

import com.simibubi.create.api.contraption.ContraptionType;
import com.simibubi.create.api.registry.CreateRegistries;
import com.simibubi.create.content.contraptions.Contraption;
import com.simibubi.create.content.contraptions.bearing.BearingContraption;

import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;

import com.simibubi.create.content.contraptions.piston.PistonContraption;
import com.simibubi.create.content.contraptions.pulley.PulleyContraption;
/**
 * Port of Create's AllContraptionTypes: the contraption types ported so far (C1a: bearing). Ids and legacy names
 * match Create's. Entries are {@link DeferredHolder}s ({@code value()} / {@code get()} as Create's {@code Reference}).
 * Create's piston, pulley, clockwork, mounted, stabilized, gantry, carriage and elevator types come with those
 * contraptions.
 */
public class AllContraptionTypes {
	public static final Map<String, Supplier<ContraptionType>> BY_LEGACY_NAME = new HashMap<>();

	public static final DeferredRegister<ContraptionType> REGISTER =
		DeferredRegister.create(CreateRegistries.CONTRAPTION_TYPE, Create.ID);

	public static final DeferredHolder<ContraptionType, ContraptionType> BEARING =
		register("bearing", BearingContraption::new);
	public static final DeferredHolder<ContraptionType, ContraptionType> PISTON =
		register("piston", PistonContraption::new); // C3
	public static final DeferredHolder<ContraptionType, ContraptionType> PULLEY =
		register("pulley", PulleyContraption::new); // C4

	private static DeferredHolder<ContraptionType, ContraptionType> register(String name,
		Supplier<? extends Contraption> factory) {
		DeferredHolder<ContraptionType, ContraptionType> holder =
			REGISTER.register(name, () -> new ContraptionType(factory));
		BY_LEGACY_NAME.put(name, holder);
		return holder;
	}

	public static void register(IEventBus modEventBus) {
		REGISTER.register(modEventBus);
	}
}
