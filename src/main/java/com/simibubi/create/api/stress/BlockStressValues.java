package com.simibubi.create.api.stress;

import com.simibubi.create.infrastructure.config.AllConfigs;

import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.level.block.Block;

/**
 * Port of Create's BlockStressValues. Create backs this with a SimpleRegistry of
 * providers (so addons can register values); this first version reads straight from
 * the stress section of {@link AllConfigs}. Values are per 1 RPM.
 */
public class BlockStressValues {

	public static double getImpact(Block block) {
		return AllConfigs.getStressImpact(BuiltInRegistries.BLOCK.getKey(block));
	}

	public static double getCapacity(Block block) {
		return AllConfigs.getStressCapacity(BuiltInRegistries.BLOCK.getKey(block));
	}

	private BlockStressValues() {
		throw new AssertionError("This class should not be instantiated");
	}
}
