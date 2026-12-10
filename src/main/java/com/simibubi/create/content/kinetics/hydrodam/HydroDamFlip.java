package com.simibubi.create.content.kinetics.hydrodam;

import com.simibubi.create.AllBlocks;
import com.simibubi.create.content.equipment.wrench.IWrenchable;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.phys.BlockHitResult;

/**
 * Wrench mirror for hydro dams and housings (NOT in Create): swaps front and back of the 2 deep segment.
 * <p>
 * The footprint is 2 deep along the facing axis, so mirroring across the middle of that axis keeps exactly the
 * same six cells: the master (upstream bottom cell) moves one block downstream and the facing flips. The old
 * segment is removed without drops (a dam takes its outlet water source with it) and the mirrored one is
 * placed in the same cells; its structure blocks are built by the master's {@code onPlace}.
 */
final class HydroDamFlip {

	private HydroDamFlip() {}

	/** Mirrors the segment whose master is at {@code masterPos}. Server side only does the work. */
	static InteractionResult flip(Level level, BlockPos masterPos, BlockState master) {
		if (level.isClientSide())
			return InteractionResult.SUCCESS;

		Direction facing = master.getValue(BlockStateProperties.HORIZONTAL_FACING);
		BlockPos newMasterPos = masterPos.relative(facing);
		BlockState mirrored = master.setValue(BlockStateProperties.HORIZONTAL_FACING, facing.getOpposite());
		if (mirrored.hasProperty(HydroDamBlock.FLOWING))
			// The dam re-checks its intake a few ticks after being placed.
			mirrored = mirrored.setValue(HydroDamBlock.FLOWING, false);

		// Removing the master also removes its structure blocks (and a dam's outlet source).
		level.setBlock(masterPos, Blocks.AIR.defaultBlockState(), 3);
		clearLeftovers(level, masterPos, facing);

		if (!level.getBlockState(newMasterPos)
			.canBeReplaced()) {
			// Something unexpected is in the way: put the segment back as it was.
			level.setBlock(masterPos, master, 3);
			return InteractionResult.FAIL;
		}

		level.setBlock(newMasterPos, mirrored, 3);
		IWrenchable.playRotateSound(level, newMasterPos);
		return InteractionResult.SUCCESS;
	}

	/** Safety net: remove any structure block of the old footprint that the master's removal left behind. */
	private static void clearLeftovers(Level level, BlockPos masterPos, Direction facing) {
		for (HydroDamPart part : HydroDamPart.values()) {
			if (part == HydroDamPart.D0H0)
				continue;
			BlockPos target = masterPos.offset(part.offset(facing));
			BlockState state = level.getBlockState(target);
			boolean dam = state.is(AllBlocks.HYDRO_DAM_STRUCTURE.get())
				&& state.getValue(HydroDamStructuralBlock.FACING) == facing
				&& state.getValue(HydroDamStructuralBlock.PART) == part;
			boolean housing = state.is(AllBlocks.HYDRO_DAM_HOUSING_STRUCTURE.get())
				&& state.getValue(HydroDamHousingStructuralBlock.FACING) == facing
				&& state.getValue(HydroDamHousingStructuralBlock.PART) == part;
			if (dam || housing)
				level.setBlock(target, Blocks.AIR.defaultBlockState(), 3);
		}
	}

	/**
	 * Context for forwarding a click on a structure block to its master: same click, but on the master's
	 * position.
	 */
	static UseOnContext contextOnMaster(UseOnContext context, BlockPos masterPos) {
		BlockHitResult hit = new BlockHitResult(context.getClickLocation(), context.getClickedFace(), masterPos,
			context.isInside());
		return new UseOnContext(context.getLevel(), context.getPlayer(), context.getHand(), context.getItemInHand(),
			hit) {};
	}

}
