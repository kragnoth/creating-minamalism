package com.simibubi.create;

import com.simibubi.create.api.behaviour.movement.MovementBehaviour;
import com.simibubi.create.content.kinetics.drill.DrillMovementBehaviour;
import com.simibubi.create.content.kinetics.saw.SawMovementBehaviour;

/**
 * Port layer (C1a): Create registers movement behaviours (contraption actors) on its blocks with Registrate's
 * {@code .onRegister(movementBehaviour(...))}; here they are registered once at common setup, on the same
 * {@link MovementBehaviour#REGISTRY}. Add a line as actors are ported (harvester, plough, deployer...).
 */
public final class AllMovementBehaviours {

	private AllMovementBehaviours() {}

	public static void registerDefaults() {
		MovementBehaviour.REGISTRY.register(AllBlocks.MECHANICAL_SAW.get(), new SawMovementBehaviour());
		MovementBehaviour.REGISTRY.register(AllBlocks.MECHANICAL_DRILL.get(), new DrillMovementBehaviour());
		// R1b placeholder: makes deployers contraption actors, so their pole and hand render (R1b) while moving.
		// Acts on nothing. C2d replaces this line with Create's DeployerMovementBehaviour.
		MovementBehaviour.REGISTRY.register(AllBlocks.DEPLOYER.get(), new MovementBehaviour() {});
	}

}
