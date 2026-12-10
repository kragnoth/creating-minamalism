package com.simibubi.create.foundation.utility;

import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.Property;

/** The parts of Create's BlockHelper used by the port. */
public class BlockHelper {

	/** Copies every property the target state also has from {@code fromState}. */
	public static BlockState copyProperties(BlockState fromState, BlockState toState) {
		for (Property<?> property : fromState.getProperties())
			toState = copyProperty(property, fromState, toState);
		return toState;
	}

	private static <T extends Comparable<T>> BlockState copyProperty(Property<T> property, BlockState fromState,
		BlockState toState) {
		if (fromState.hasProperty(property) && toState.hasProperty(property))
			return toState.setValue(property, fromState.getValue(property));
		return toState;
	}

	private BlockHelper() {}

}
