package com.simibubi.create.api.registry;

import com.simibubi.create.Create;
import com.simibubi.create.api.data.datamaps.BlazeBurnerFluidFuel;
import com.simibubi.create.api.data.datamaps.BlazeBurnerFuel;

import net.minecraft.core.registries.Registries;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.material.Fluid;
import net.neoforged.neoforge.registries.datamaps.DataMapType;
import net.neoforged.neoforge.registries.datamaps.RegisterDataMapTypesEvent;

/**
 * Port of Create's CreateDataMaps (the parts that exist so far): item data maps for blaze burner fuel, plus the port's
 * fluid data map for liquid burner fuel (not in Create; from the Liquid Burner addon, see
 * {@code licenses/LiquidBurner-NOTICE.md}). Registered on the mod bus from {@link Create}.
 */
public class CreateDataMaps {

	/** Items the blaze burner burns as regular fuel ({@code create/data_maps/item/regular_blaze_burner_fuels.json}). */
	public static final DataMapType<Item, BlazeBurnerFuel> REGULAR_BLAZE_BURNER_FUELS = DataMapType
		.builder(Create.asResource("regular_blaze_burner_fuels"), Registries.ITEM, BlazeBurnerFuel.CODEC)
		.build();

	/** Items that superheat the burner ({@code .../superheated_blaze_burner_fuels.json}). */
	public static final DataMapType<Item, BlazeBurnerFuel> SUPERHEATED_BLAZE_BURNER_FUELS = DataMapType
		.builder(Create.asResource("superheated_blaze_burner_fuels"), Registries.ITEM, BlazeBurnerFuel.CODEC)
		.build();

	/**
	 * Port addition: fluids a blaze burner burns from its tank ({@link BlazeBurnerFluidFuel}), at
	 * {@code data/<namespace>/data_maps/fluid/blaze_burner_fuel.json}.
	 */
	public static final DataMapType<Fluid, BlazeBurnerFluidFuel> BLAZE_BURNER_FLUID_FUEL = DataMapType
		.builder(Create.asResource("blaze_burner_fuel"), Registries.FLUID, BlazeBurnerFluidFuel.CODEC)
		.build();

	public static void register(RegisterDataMapTypesEvent event) {
		event.register(REGULAR_BLAZE_BURNER_FUELS);
		event.register(SUPERHEATED_BLAZE_BURNER_FUELS);
		event.register(BLAZE_BURNER_FLUID_FUEL);
	}

	private CreateDataMaps() {
		throw new AssertionError("This class should not be instantiated");
	}

}
