package com.simibubi.create.api.stress;

import java.util.function.DoubleSupplier;

import com.simibubi.create.api.registry.SimpleRegistry;
import com.simibubi.create.infrastructure.config.AllConfigs;

import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.level.block.Block;

/**
 * Port of Create's BlockStressValues. As in Create, addons register values per 1 RPM in {@link #IMPACTS} /
 * {@link #CAPACITIES}. Port change: Create registers its own blocks' config values as providers of these registries;
 * here a block with no registered value falls back to the stress section of {@link AllConfigs}, which gives the same
 * result for Create's blocks. {@code RPM} / {@code setGeneratorSpeed} (Registrate consumers) are not ported.
 */
public class BlockStressValues {
	public static final SimpleRegistry<Block, DoubleSupplier> IMPACTS = SimpleRegistry.create();
	public static final SimpleRegistry<Block, DoubleSupplier> CAPACITIES = SimpleRegistry.create();

	public static double getImpact(Block block) {
		DoubleSupplier supplier = IMPACTS.get(block);
		return supplier != null ? supplier.getAsDouble()
			: AllConfigs.getStressImpact(BuiltInRegistries.BLOCK.getKey(block));
	}

	public static double getCapacity(Block block) {
		DoubleSupplier supplier = CAPACITIES.get(block);
		return supplier != null ? supplier.getAsDouble()
			: AllConfigs.getStressCapacity(BuiltInRegistries.BLOCK.getKey(block));
	}

	private BlockStressValues() {
		throw new AssertionError("This class should not be instantiated");
	}
}
