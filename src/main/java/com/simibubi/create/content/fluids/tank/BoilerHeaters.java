package com.simibubi.create.content.fluids.tank;

import com.simibubi.create.AllBlocks;
import com.simibubi.create.api.boiler.BoilerHeater;
import com.simibubi.create.content.processing.basin.BasinBlockEntity;
import com.simibubi.create.content.processing.burner.BlazeBurnerBlock;
import com.simibubi.create.content.processing.burner.BlazeBurnerBlock.HeatLevel;
import com.simibubi.create.foundation.utility.BlockHelper;

import net.minecraft.core.BlockPos;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;

/**
 * Port of Create's BoilerHeaters. 26.1.2 / port changes: the passive tag provider is a plain lambda on the port's
 * {@link BoilerHeater.Registry} (the tag key lives on {@link BasinBlockEntity#PASSIVE_BOILER_HEATERS}; the port has no
 * {@code AllTags}); called from {@code Create}'s common setup.
 */
public class BoilerHeaters {
	public static void registerDefaults() {
		BoilerHeater.REGISTRY.register(AllBlocks.BLAZE_BURNER.get(), BoilerHeater.BLAZE_BURNER);
		BoilerHeater.REGISTRY.registerProvider(block -> block.builtInRegistryHolder()
			.is(BasinBlockEntity.PASSIVE_BOILER_HEATERS) ? BoilerHeater.PASSIVE : null);
	}

	public static int passive(Level level, BlockPos pos, BlockState state) {
		return BlockHelper.isNotUnheated(state) ? BoilerHeater.PASSIVE_HEAT : BoilerHeater.NO_HEAT;
	}

	public static int blazeBurner(Level level, BlockPos pos, BlockState state) {
		HeatLevel value = state.getValue(BlazeBurnerBlock.HEAT_LEVEL);
		if (value == HeatLevel.NONE) {
			return BoilerHeater.NO_HEAT;
		}
		if (value == HeatLevel.SEETHING) {
			return 2;
		}
		if (value.isAtLeast(HeatLevel.FADING)) {
			return 1;
		}
		return BoilerHeater.PASSIVE_HEAT;
	}
}
