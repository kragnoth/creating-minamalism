package com.simibubi.create.foundation.blockEntity.behaviour.inventory;

import com.simibubi.create.foundation.blockEntity.SmartBlockEntity;
import com.simibubi.create.foundation.blockEntity.behaviour.BehaviourType;
import com.simibubi.create.foundation.blockEntity.behaviour.BlockEntityBehaviour;

import net.neoforged.neoforge.transfer.ResourceHandler;

/**
 * Port of Create's VersionedInventoryTrackerBehaviour, API only. In Create it lets a funnel / chute / belt skip an
 * inventory that has not changed since it last failed, which only works for Create's own inventories (wrapped in its
 * VersionedInventoryWrapper). The port has no versioned inventories yet, so this never waits: every transfer is tried
 * every time, exactly what Create does for any non-Create inventory.
 */
public class VersionedInventoryTrackerBehaviour extends BlockEntityBehaviour {

	public static final BehaviourType<VersionedInventoryTrackerBehaviour> TYPE = new BehaviourType<>();

	public VersionedInventoryTrackerBehaviour(SmartBlockEntity be) {
		super(be);
	}

	public boolean stillWaiting(InvManipulationBehaviour behaviour) {
		return false;
	}

	public boolean stillWaiting(ResourceHandler<?> handler) {
		return false;
	}

	public void awaitNewVersion(InvManipulationBehaviour behaviour) {}

	public void awaitNewVersion(ResourceHandler<?> handler) {}

	public void reset() {}

	@Override
	public BehaviourType<?> getType() {
		return TYPE;
	}

}
