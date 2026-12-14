package com.simibubi.create;

import com.simibubi.create.api.effect.OpenPipeEffectHandler;
import com.simibubi.create.api.registry.SimpleRegistry;
import com.simibubi.create.impl.effect.LavaEffectHandler;
import com.simibubi.create.impl.effect.MilkEffectHandler;
import com.simibubi.create.impl.effect.WaterEffectHandler;

import net.minecraft.tags.FluidTags;
import net.neoforged.neoforge.common.Tags;

/**
 * Port of Create's AllOpenPipeEffectHandlers. Port change: potion and tea handlers are not registered (no potion or
 * tea fluid in the port yet).
 */
public class AllOpenPipeEffectHandlers {
	public static void registerDefaults() {
		OpenPipeEffectHandler.REGISTRY.registerProvider(
			SimpleRegistry.Provider.forFluidTag(FluidTags.WATER, new WaterEffectHandler()));
		OpenPipeEffectHandler.REGISTRY.registerProvider(
			SimpleRegistry.Provider.forFluidTag(FluidTags.LAVA, new LavaEffectHandler()));
		OpenPipeEffectHandler.REGISTRY.registerProvider(
			SimpleRegistry.Provider.forFluidTag(Tags.Fluids.MILK, new MilkEffectHandler()));
	}
}
