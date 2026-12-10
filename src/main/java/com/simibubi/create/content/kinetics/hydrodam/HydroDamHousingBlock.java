package com.simibubi.create.content.kinetics.hydrodam;

import org.jspecify.annotations.Nullable;

import com.mojang.serialization.MapCodec;
import com.simibubi.create.AllBlocks;
import com.simibubi.create.foundation.model.TiledBlock;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.Mirror;
import net.minecraft.world.level.block.Rotation;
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
 */
public class HydroDamHousingBlock extends Block implements TiledBlock {

	public static final MapCodec<HydroDamHousingBlock> CODEC = simpleCodec(HydroDamHousingBlock::new);

	public static final EnumProperty<Direction> FACING = BlockStateProperties.HORIZONTAL_FACING;

	public HydroDamHousingBlock(Properties properties) {
		super(properties);
		registerDefaultState(defaultBlockState().setValue(FACING, Direction.NORTH));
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
		// Same convention as the dam: facing = the way the player looks, so a housing placed from the same
		// spot lines up with the dam next to it.
		Direction facing = context.getHorizontalDirection();
		Level level = context.getLevel();
		BlockPos pos = context.getClickedPos();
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
