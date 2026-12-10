package com.simibubi.create.api.registry;

import com.simibubi.create.Create;
import com.simibubi.create.content.kinetics.fan.processing.FanProcessingType;

import net.minecraft.core.Registry;
import net.minecraft.resources.ResourceKey;

/** Port of Create's CreateRegistries (only the registries ported so far). Keys are Create's. */
public class CreateRegistries {

	public static final ResourceKey<Registry<FanProcessingType>> FAN_PROCESSING_TYPE = key("fan_processing_type");

	private static <T> ResourceKey<Registry<T>> key(String name) {
		return ResourceKey.createRegistryKey(Create.asResource(name));
	}

}
