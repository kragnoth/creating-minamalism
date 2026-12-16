package com.simibubi.create.content.decoration;

import com.simibubi.create.content.equipment.wrench.IWrenchable;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.Direction.Axis;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.ScheduledTickAccess;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.ScaffoldingBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;

/**
 * Port of Create's {@code MetalScaffoldingBlock}: vanilla scaffolding without the distance / falling rules (no tick,
 * always survives), a half-slab shape when not standing on something, climbable through NeoForge
 * {@code isScaffolding}, and inner faces hidden between neighbours ({@code hidesNeighborFace}).
 */
public class MetalScaffoldingBlock extends ScaffoldingBlock implements IWrenchable {

	// Create: AllShapes.SCAFFOLD_HALF / SCAFFOLD_FULL (kept here, only this block uses them)
	public static final VoxelShape SCAFFOLD_HALF = Block.box(0, 8, 0, 16, 16, 16);
	public static final VoxelShape SCAFFOLD_FULL = Shapes.or(SCAFFOLD_HALF, Block.box(0, 0, 0, 2, 16, 2),
		Block.box(0, 0, 14, 2, 16, 16), Block.box(14, 0, 0, 16, 16, 2), Block.box(14, 0, 14, 16, 16, 16));

	public MetalScaffoldingBlock(Properties p) {
		super(p);
	}

	@Override
	protected void tick(BlockState state, ServerLevel level, BlockPos pos, RandomSource random) {}

	@Override
	protected boolean canSurvive(BlockState state, LevelReader level, BlockPos pos) {
		return true;
	}

	@Override
	protected VoxelShape getCollisionShape(BlockState state, BlockGetter level, BlockPos pos,
		CollisionContext context) {
		if (state.getValue(BOTTOM))
			return SCAFFOLD_HALF;
		return super.getCollisionShape(state, level, pos, context);
	}

	@Override
	public boolean isScaffolding(BlockState state, LevelReader level, BlockPos pos, LivingEntity entity) {
		return true;
	}

	@Override
	protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
		if (state.getValue(BOTTOM))
			return SCAFFOLD_HALF;
		if (!context.isHoldingItem(state.getBlock()
			.asItem()))
			return SCAFFOLD_FULL;
		return Shapes.block();
	}

	@Override
	protected VoxelShape getInteractionShape(BlockState state, BlockGetter level, BlockPos pos) {
		return Shapes.block();
	}

	@Override
	protected BlockState updateShape(BlockState state, LevelReader level, ScheduledTickAccess ticks, BlockPos pos,
		Direction facing, BlockPos facingPos, BlockState facingState, RandomSource random) {
		super.updateShape(state, level, ticks, pos, facing, facingPos, facingState, random);
		BlockState below = level.getBlockState(pos.below());
		return facing == Direction.DOWN
			? state.setValue(BOTTOM, !below.is(this) && !below.isFaceSturdy(level, pos.below(), Direction.UP))
			: state;
	}

	@Override
	public boolean supportsExternalFaceHiding(BlockState state) {
		return true;
	}

	@Override
	public boolean hidesNeighborFace(BlockGetter level, BlockPos pos, BlockState state, BlockState neighborState,
		Direction dir) {
		if (!(neighborState.getBlock() instanceof MetalScaffoldingBlock))
			return false;
		if (!neighborState.getValue(BOTTOM) && state.getValue(BOTTOM))
			return false;
		return dir.getAxis() != Axis.Y;
	}
}
