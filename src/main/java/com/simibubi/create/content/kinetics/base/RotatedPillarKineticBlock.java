package com.simibubi.create.content.kinetics.base;

import org.jspecify.annotations.Nullable;

import com.simibubi.create.foundation.utility.Iterate;

import net.minecraft.core.Direction;
import net.minecraft.core.Direction.Axis;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Rotation;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.EnumProperty;

public abstract class RotatedPillarKineticBlock extends KineticBlock {

	public static final EnumProperty<Axis> AXIS = BlockStateProperties.AXIS;

	public RotatedPillarKineticBlock(Properties properties) {
		super(properties);
		this.registerDefaultState(this.defaultBlockState()
			.setValue(AXIS, Axis.Y));
	}

	@Override
	protected BlockState rotate(BlockState state, Rotation rot) {
		switch (rot) {
		case COUNTERCLOCKWISE_90:
		case CLOCKWISE_90:
			switch (state.getValue(AXIS)) {
			case X:
				return state.setValue(AXIS, Axis.Z);
			case Z:
				return state.setValue(AXIS, Axis.X);
			default:
				return state;
			}
		default:
			return state;
		}
	}

	public static @Nullable Axis getPreferredAxis(BlockPlaceContext context) {
		Axis prefferedAxis = null;
		for (Direction side : Iterate.directions) {
			BlockState blockState = context.getLevel()
				.getBlockState(context.getClickedPos()
					.relative(side));
			if (blockState.getBlock() instanceof IRotate rotate) {
				if (rotate.hasShaftTowards(context.getLevel(), context.getClickedPos()
					.relative(side), blockState, side.getOpposite()))
					if (prefferedAxis != null && prefferedAxis != side.getAxis()) {
						prefferedAxis = null;
						break;
					} else {
						prefferedAxis = side.getAxis();
					}
			}
		}
		return prefferedAxis;
	}

	@Override
	protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
		builder.add(AXIS);
	}

	@Override
	public BlockState getStateForPlacement(BlockPlaceContext context) {
		Axis preferredAxis = getPreferredAxis(context);
		boolean sneaking = context.getPlayer() != null && context.getPlayer()
			.isShiftKeyDown();
		if (preferredAxis != null && !sneaking)
			return this.defaultBlockState()
				.setValue(AXIS, preferredAxis);
		return this.defaultBlockState()
			.setValue(AXIS, preferredAxis != null && sneaking ? context.getClickedFace()
				.getAxis()
				: context.getNearestLookingDirection()
					.getAxis());
	}
}
