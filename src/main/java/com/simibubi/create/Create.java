package com.simibubi.create;

import org.slf4j.Logger;

import com.mojang.logging.LogUtils;
import com.simibubi.create.infrastructure.config.AllConfigs;

import net.minecraft.resources.Identifier;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.ModContainer;
import net.neoforged.fml.common.Mod;
import net.neoforged.fml.config.ModConfig;

/**
 * Creating Minimalism - a minimal port of Create to Minecraft 26.1.2 / NeoForge.
 * <p>
 * First pass scope: the rotation network (shaft, cogwheel, large cogwheel, gearbox)
 * driven by the creative motor, plus andesite alloy and the basic crafting recipes.
 */
@Mod(Create.ID)
public class Create {

	public static final String ID = "create";
	public static final String NAME = "Creating Minimalism";
	public static final Logger LOGGER = LogUtils.getLogger();

	public Create(IEventBus modEventBus, ModContainer modContainer) {
		AllBlocks.register(modEventBus);
		AllItems.register(modEventBus);
		AllBlockEntityTypes.register(modEventBus);
		AllCreativeModeTabs.register(modEventBus);

		modContainer.registerConfig(ModConfig.Type.COMMON, AllConfigs.SPEC);
	}

	public static Identifier asResource(String path) {
		return Identifier.fromNamespaceAndPath(ID, path);
	}

}
