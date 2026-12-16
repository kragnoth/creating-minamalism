package com.simibubi.create.content.contraptions.render.actor;

import java.util.IdentityHashMap;
import java.util.Map;

import org.jspecify.annotations.Nullable;

import com.simibubi.create.AllBlocks;
import com.simibubi.create.content.kinetics.drill.DrillMovementRenderBehaviour;
import com.simibubi.create.content.kinetics.saw.SawMovementRenderBehaviour;

import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;

import com.simibubi.create.content.kinetics.deployer.DeployerMovementRenderBehaviour;
import com.simibubi.create.content.processing.burner.BlazeBurnerMovementRenderBehaviour;
/**
 * Registry of {@link MovementRenderBehaviour}s by block, the client counterpart of {@code AllMovementBehaviours}.
 * Call {@link #registerDefaults()} once from the client setup. Client only; filled and read on the main thread.
 */
public class AllMovementRenders {

	private static final Map<Block, MovementRenderBehaviour> BEHAVIOURS = new IdentityHashMap<>();

	public static void register(Block block, MovementRenderBehaviour behaviour) {
		BEHAVIOURS.put(block, behaviour);
	}

	@Nullable
	public static MovementRenderBehaviour get(BlockState state) {
		return BEHAVIOURS.get(state.getBlock());
	}

	public static void registerDefaults() {
		register(AllBlocks.MECHANICAL_SAW.get(), new SawMovementRenderBehaviour());
		register(AllBlocks.MECHANICAL_DRILL.get(), new DrillMovementRenderBehaviour());
		register(AllBlocks.BLAZE_BURNER.get(), new BlazeBurnerMovementRenderBehaviour()); // C2b
		register(AllBlocks.DEPLOYER.get(), new DeployerMovementRenderBehaviour()); // R1b
	}

}
