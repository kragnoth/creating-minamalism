package com.simibubi.create.content.kinetics.hydrodam;

import org.jspecify.annotations.Nullable;

import com.mojang.serialization.MapCodec;
import com.simibubi.create.AllBlockEntityTypes;
import com.simibubi.create.AllBlocks;
import com.simibubi.create.content.kinetics.base.KineticBlock;
import com.simibubi.create.foundation.block.IBE;
import com.simibubi.create.foundation.model.TiledBlock;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.Direction.Axis;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.Mirror;
import net.minecraft.world.level.block.Rotation;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition.Builder;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.EnumProperty;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;

/**
 * Hydro dam housing (NOT in Create): a weathered-metal 2 deep x 3 high x 1 wide box with the same
 * footprint as a {@link HydroDamBlock}, meant to stand beside a dam (either side, placed facing the same
 * way) and turn the dam's flow into rotation. This is the master block (bottom upstream cell); the other
 * five cells are {@link HydroDamHousingStructuralBlock}s.
 * <p>
 * Phase 6a: looks and multiblock only. The housing has a horizontal groove across its upstream face at the
 * bottom (the master cell) where an exposed drive shaft will turn once the kinetics are in (phase 6b): the
 * shaft runs along the width axis through the centre of the master cell, so its ends line up with the
 * neighbouring housings and any shaft or cog placed at the end of a row.
 * <p>
 * Phase 6b: the master is a kinetic block with a shaft along the width axis. Its block entity renders a normal
 * Create shaft in the centre of the master cell (seen turning in the groove and through the holes in the end
 * faces) and generates from the dams in its chain (see {@link HydroDamHousingBlockEntity}).
 * <p>
 * Placement: like the dam, the aimed cell becomes the front (see {@link HydroDamBlock#masterForFront}).
 * Placement snaps to an adjacent dam or housing: facing is copied from a dam or housing master directly
 * beside the new master (see {@link #snapFacing}); {@link HydroDamHousingBlockItem} moves the placement to the
 * right spot when the player clicks any cell of a dam or housing.
 */
public class HydroDamHousingBlock extends KineticBlock implements IBE<HydroDamHousingBlockEntity>, TiledBlock {

	public static final MapCodec<HydroDamHousingBlock> CODEC = simpleCodec(HydroDamHousingBlock::new);

	public static final EnumProperty<Direction> FACING = BlockStateProperties.HORIZONTAL_FACING;

	public HydroDamHousingBlock(Properties properties) {
		super(properties);
		registerDefaultState(defaultBlockState().setValue(FACING, Direction.NORTH));
	}

	/**
	 * Not Create: the wrench mirrors the housing front to back along its 2-block depth axis, so it can be swapped
	 * to match a flipped dam ({@link HydroDamFlip}). Sneak + right-click still picks it up.
	 */
	@Override
	public InteractionResult onWrenched(BlockState state, UseOnContext context) {
		return HydroDamFlip.flip(context.getLevel(), context.getClickedPos(), state);
	}

	/** Where the master goes so that the front (downstream bottom cell) is at {@code front}. */
	public static BlockPos masterForFront(BlockPos front, Direction facing) {
		return HydroDamBlock.masterForFront(front, facing);
	}

	@Override
	protected MapCodec<? extends HydroDamHousingBlock> codec() {
		return CODEC;
	}

	@Override
	protected void createBlockStateDefinition(Builder<Block, BlockState> builder) {
		builder.add(FACING);
		super.createBlockStateDefinition(builder);
	}

	@Override
	protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
		return Shapes.block();
	}

	@Override
	public @Nullable BlockState getStateForPlacement(BlockPlaceContext context) {
		// Snap to a dam / housing beside us; otherwise the dam's convention: facing = the way the player looks.
		Level level = context.getLevel();
		BlockPos pos = context.getClickedPos();
		Direction facing = snapFacing(level, pos);
		if (facing == null)
			facing = context.getHorizontalDirection();
		for (HydroDamPart part : HydroDamPart.values()) {
			if (part == HydroDamPart.D0H0)
				continue;
			BlockPos target = pos.offset(part.offset(facing));
			if (level.isOutsideBuildHeight(target) || !level.getBlockState(target)
				.canBeReplaced())
				return null;
		}
		return defaultBlockState().setValue(FACING, facing);
	}

	/**
	 * Facing of a dam or housing master directly beside {@code pos} along its width (so the two segments line
	 * up cell for cell), or null if there is none.
	 */
	public static @Nullable Direction snapFacing(LevelReader level, BlockPos pos) {
		for (Direction side : Direction.Plane.HORIZONTAL) {
			BlockState neighbour = level.getBlockState(pos.relative(side));
			Direction facing = masterFacing(neighbour);
			if (facing != null && facing.getAxis() != side.getAxis())
				return facing;
		}
		return null;
	}

	/** Facing of a dam or housing master block state, or null. */
	static @Nullable Direction masterFacing(BlockState state) {
		if (state.is(AllBlocks.HYDRO_DAM.get()))
			return state.getValue(HydroDamBlock.FACING);
		if (state.is(AllBlocks.HYDRO_DAM_HOUSING.get()))
			return state.getValue(FACING);
		return null;
	}

	/** Shaft axis: across the dam, along the row. */
	@Override
	public Axis getRotationAxis(BlockState state) {
		return state.getValue(FACING)
			.getClockWise()
			.getAxis();
	}

	@Override
	public boolean hasShaftTowards(LevelReader world, BlockPos pos, BlockState state, Direction face) {
		return face.getAxis() == getRotationAxis(state);
	}

	@Override
	public Class<HydroDamHousingBlockEntity> getBlockEntityClass() {
		return HydroDamHousingBlockEntity.class;
	}

	@Override
	public BlockEntityType<? extends HydroDamHousingBlockEntity> getBlockEntityType() {
		return AllBlockEntityTypes.HYDRO_DAM_HOUSING.get();
	}

	@Override
	protected void onPlace(BlockState state, Level level, BlockPos pos, BlockState oldState, boolean movedByPiston) {
		super.onPlace(state, level, pos, oldState, movedByPiston);
		if (level.isClientSide() || oldState.is(this))
			return;
		Direction facing = state.getValue(FACING);
		for (HydroDamPart part : HydroDamPart.values()) {
			if (part == HydroDamPart.D0H0)
				continue;
			level.setBlock(pos.offset(part.offset(facing)), AllBlocks.HYDRO_DAM_HOUSING_STRUCTURE.get()
				.defaultBlockState()
				.setValue(HydroDamHousingStructuralBlock.FACING, facing)
				.setValue(HydroDamHousingStructuralBlock.PART, part), 3);
		}
	}

	@Override
	protected void affectNeighborsAfterRemoval(BlockState state, ServerLevel level, BlockPos pos,
		boolean movedByPiston) {
		Direction facing = state.getValue(FACING);
		for (HydroDamPart part : HydroDamPart.values()) {
			if (part == HydroDamPart.D0H0)
				continue;
			BlockPos target = pos.offset(part.offset(facing));
			BlockState targetState = level.getBlockState(target);
			if (targetState.is(AllBlocks.HYDRO_DAM_HOUSING_STRUCTURE.get())
				&& targetState.getValue(HydroDamHousingStructuralBlock.FACING) == facing
				&& targetState.getValue(HydroDamHousingStructuralBlock.PART) == part)
				level.setBlock(target, Blocks.AIR.defaultBlockState(), 3);
		}
		super.affectNeighborsAfterRemoval(state, level, pos, movedByPiston);
	}

	@Override
	protected BlockState rotate(BlockState state, Rotation rot) {
		return state;
	}

	@Override
	protected BlockState mirror(BlockState state, Mirror mirror) {
		return state;
	}

}
