package com.simibubi.create;

import com.simibubi.create.api.behaviour.movement.MovementBehaviour;
import com.simibubi.create.content.kinetics.drill.DrillMovementBehaviour;
import com.simibubi.create.content.kinetics.saw.SawMovementBehaviour;

import com.simibubi.create.content.kinetics.deployer.DeployerMovementBehaviour;
import com.simibubi.create.content.logistics.funnel.FunnelMovementBehaviour;
import com.simibubi.create.content.processing.basin.BasinMovementBehaviour;
import com.simibubi.create.content.processing.burner.BlazeBurnerMovementBehaviour;
import com.simibubi.create.content.fluids.tank.FluidTankMovementBehavior;
import com.simibubi.create.content.contraptions.behaviour.BellMovementBehaviour;
import com.simibubi.create.content.contraptions.behaviour.CampfireMovementBehaviour;
import net.minecraft.world.level.block.Blocks;
import com.simibubi.create.content.contraptions.behaviour.dispenser.DispenserMovementBehaviour;
import com.simibubi.create.content.contraptions.behaviour.dispenser.DropperMovementBehaviour;
import com.simibubi.create.content.decoration.slidingDoor.SlidingDoorBlocks;
import com.simibubi.create.content.decoration.slidingDoor.SlidingDoorMovementBehaviour;
/**
 * Port layer (C1a): Create registers movement behaviours (contraption actors) on its blocks with Registrate's
 * {@code .onRegister(movementBehaviour(...))}; here they are registered once at common setup, on the same
 * {@link MovementBehaviour#REGISTRY}. Add a line as actors are ported (harvester, plough, deployer...).
 */
public final class AllMovementBehaviours {

	private AllMovementBehaviours() {}

	public static void registerDefaults() {
		MovementBehaviour.REGISTRY.register(Blocks.DISPENSER, new DispenserMovementBehaviour()); // C2m
		MovementBehaviour.REGISTRY.register(Blocks.DROPPER, new DropperMovementBehaviour()); // C2m
		MovementBehaviour.REGISTRY.register(Blocks.BELL, new BellMovementBehaviour()); // C2m
		MovementBehaviour.REGISTRY.register(Blocks.CAMPFIRE, new CampfireMovementBehaviour()); // C2m
		MovementBehaviour.REGISTRY.register(Blocks.SOUL_CAMPFIRE, new CampfireMovementBehaviour()); // C2m
		MovementBehaviour.REGISTRY.register(AllBlocks.MECHANICAL_SAW.get(), new SawMovementBehaviour());
		MovementBehaviour.REGISTRY.register(AllBlocks.MECHANICAL_DRILL.get(), new DrillMovementBehaviour());
		MovementBehaviour.REGISTRY.register(AllBlocks.FLUID_TANK.get(), new FluidTankMovementBehavior()); // C2t
		MovementBehaviour.REGISTRY.register(AllBlocks.BASIN.get(), new BasinMovementBehaviour()); // C2b
		MovementBehaviour.REGISTRY.register(AllBlocks.BLAZE_BURNER.get(), new BlazeBurnerMovementBehaviour()); // C2b
		MovementBehaviour.REGISTRY.register(AllBlocks.ANDESITE_FUNNEL.get(), FunnelMovementBehaviour.andesite()); // C2f
		MovementBehaviour.REGISTRY.register(AllBlocks.BRASS_FUNNEL.get(), FunnelMovementBehaviour.brass()); // C2f
		MovementBehaviour.REGISTRY.register(AllBlocks.DEPLOYER.get(), new DeployerMovementBehaviour()); // C2d
		for (var door : java.util.List.of(SlidingDoorBlocks.ANDESITE_DOOR, SlidingDoorBlocks.BRASS_DOOR, SlidingDoorBlocks.COPPER_DOOR, // D8
			SlidingDoorBlocks.TRAIN_DOOR, SlidingDoorBlocks.FRAMED_GLASS_DOOR))
			MovementBehaviour.REGISTRY.register(door.get(), new SlidingDoorMovementBehaviour()); // D8
	}

}
