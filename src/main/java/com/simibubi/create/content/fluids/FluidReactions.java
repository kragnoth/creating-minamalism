package com.simibubi.create.content.fluids;

import com.simibubi.create.Create;
import com.simibubi.create.api.event.PipeCollisionEvent;
import com.simibubi.create.foundation.fluid.FluidHelper;

import net.minecraft.core.BlockPos;
import net.minecraft.tags.FluidTags;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.material.Fluid;
import net.minecraft.world.level.material.FluidState;
import net.minecraft.world.level.material.Fluids;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.fluids.FluidStack;

/**
 * Port of Create's FluidReactions: two fluids meeting in a pipe break it and leave a block (water + lava =
 * cobblestone); pipe fluid meeting a world fluid leaves obsidian / cobblestone / stone. Both post Create's
 * {@link PipeCollisionEvent} so other mods can change the result.
 * <p>
 * Not ported: Create's own lava interactions ({@code AllFluids.getLavaInteraction}: honey, chocolate), the
 * "cross streams" advancement; the pipe is broken with vanilla's {@code destroyBlock}.
 */
@EventBusSubscriber(modid = Create.ID)
public class FluidReactions {

	public static void handlePipeFlowCollision(Level level, BlockPos pos, FluidStack fluid, FluidStack fluid2) {
		Fluid f1 = fluid.getFluid();
		Fluid f2 = fluid2.getFluid();

		level.destroyBlock(pos, true);

		PipeCollisionEvent.Flow event = new PipeCollisionEvent.Flow(level, pos, f1, f2, null);
		NeoForge.EVENT_BUS.post(event);
		if (event.getState() != null)
			level.setBlockAndUpdate(pos, event.getState());
	}

	@SubscribeEvent(priority = EventPriority.HIGH)
	public static void handlePipeFlowCollisionFallback(PipeCollisionEvent.Flow event) {
		Fluid f1 = event.getFirstFluid();
		Fluid f2 = event.getSecondFluid();

		if (f1 == Fluids.WATER && f2 == Fluids.LAVA || f2 == Fluids.WATER && f1 == Fluids.LAVA)
			event.setState(Blocks.COBBLESTONE.defaultBlockState());
	}

	public static void handlePipeSpillCollision(Level level, BlockPos pos, Fluid pipeFluid, FluidState worldFluid) {
		Fluid pf = FluidHelper.convertToStill(pipeFluid);
		Fluid wf = worldFluid.getType();

		PipeCollisionEvent.Spill event = new PipeCollisionEvent.Spill(level, pos, wf, pf, null);
		NeoForge.EVENT_BUS.post(event);
		if (event.getState() != null)
			level.setBlockAndUpdate(pos, event.getState());
	}

	@SubscribeEvent(priority = EventPriority.HIGH)
	public static void handlePipeSpillCollisionFallback(PipeCollisionEvent.Spill event) {
		Fluid pf = event.getPipeFluid();
		Fluid wf = event.getWorldFluid();

		if (FluidHelper.isTag(pf, FluidTags.WATER) && wf == Fluids.LAVA)
			event.setState(Blocks.OBSIDIAN.defaultBlockState());
		else if (pf == Fluids.WATER && wf == Fluids.FLOWING_LAVA)
			event.setState(Blocks.COBBLESTONE.defaultBlockState());
		else if (pf == Fluids.LAVA && wf == Fluids.WATER)
			event.setState(Blocks.STONE.defaultBlockState());
		else if (pf == Fluids.LAVA && wf == Fluids.FLOWING_WATER)
			event.setState(Blocks.COBBLESTONE.defaultBlockState());
	}

}
