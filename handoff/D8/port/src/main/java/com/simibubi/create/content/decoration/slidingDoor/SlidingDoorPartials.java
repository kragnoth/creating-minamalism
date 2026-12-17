package com.simibubi.create.content.decoration.slidingDoor;

import java.util.HashMap;
import java.util.Map;

import com.simibubi.create.Create;
import com.simibubi.create.AllPartialModels.Partial;
import com.simibubi.create.foundation.lib.data.Couple;

import net.minecraft.resources.Identifier;

/**
 * Create's {@code AllPartialModels.FOLDING_DOORS}: the two leaves of each folding door ({@code fold_left},
 * {@code fold_right}), keyed by the door's block id. Partials must exist before the models register, so this class
 * is loaded from {@link SlidingDoorBlocks}' static initialiser (run from the mod constructor).
 */
public final class SlidingDoorPartials {

	public static final Map<Identifier, Couple<Partial>> FOLDING_DOORS = new HashMap<>();

	static {
		putFoldingDoor("andesite_door");
		putFoldingDoor("copper_door");
	}

	private static void putFoldingDoor(String path) {
		FOLDING_DOORS.put(Create.asResource(path), Couple.create(
			Partial.of(Create.asResource("block/" + path + "/fold_left")),
			Partial.of(Create.asResource("block/" + path + "/fold_right"))));
	}

	/** Forces this class to load. */
	public static void init() {}

	private SlidingDoorPartials() {}
}
