package com.simibubi.create.foundation.placement;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/**
 * Stand-in for Catnip's {@code net.createmod.catnip.placement.PlacementHelpers} registry (same API:
 * {@link #register} returns an id, {@link #get} looks it up). The client half (ghost preview and crosshair
 * indicator) is {@code foundation.placement.PlacementClient}.
 */
public class PlacementHelpers {

	private static final List<IPlacementHelper> HELPERS = new ArrayList<>();

	public static synchronized int register(IPlacementHelper helper) {
		HELPERS.add(helper);
		return HELPERS.size() - 1;
	}

	public static IPlacementHelper get(int id) {
		if (id < 0 || id >= HELPERS.size())
			throw new ArrayIndexOutOfBoundsException("id " + id + " for placement helper not known");
		return HELPERS.get(id);
	}

	public static List<IPlacementHelper> getAll() {
		return Collections.unmodifiableList(HELPERS);
	}

}
