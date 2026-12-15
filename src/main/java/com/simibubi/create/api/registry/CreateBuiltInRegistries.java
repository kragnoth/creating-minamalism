package com.simibubi.create.api.registry;

import com.simibubi.create.api.contraption.ContraptionType;
import com.simibubi.create.content.kinetics.fan.processing.FanProcessingType;
import com.simibubi.create.content.logistics.item.filter.attribute.ItemAttributeType;

import net.minecraft.core.Registry;
import net.neoforged.neoforge.registries.NewRegistryEvent;
import net.neoforged.neoforge.registries.RegistryBuilder;

/**
 * Port of Create's CreateBuiltInRegistries (only the registries ported so far). 26.1.2 / NeoForge: custom
 * registries are built with {@link RegistryBuilder} and announced in {@link NewRegistryEvent}; other mods register
 * entries with a DeferredRegister on the same key, exactly as with Create.
 */
public class CreateBuiltInRegistries {

	public static final Registry<FanProcessingType> FAN_PROCESSING_TYPE =
		new RegistryBuilder<>(CreateRegistries.FAN_PROCESSING_TYPE).create();

	public static final Registry<ItemAttributeType> ITEM_ATTRIBUTE_TYPE =
		new RegistryBuilder<>(CreateRegistries.ITEM_ATTRIBUTE_TYPE).sync(true).create();

	public static final Registry<ContraptionType> CONTRAPTION_TYPE =
		new RegistryBuilder<>(CreateRegistries.CONTRAPTION_TYPE).sync(true).create();

	public static void register(NewRegistryEvent event) {
		event.register(FAN_PROCESSING_TYPE);
		event.register(ITEM_ATTRIBUTE_TYPE);
		event.register(CONTRAPTION_TYPE);
	}

}
