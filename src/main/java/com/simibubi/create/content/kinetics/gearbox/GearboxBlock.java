package com.simibubi.create.content.kinetics.gearbox;

import com.mojang.serialization.MapCodec;
import com.simibubi.create.AllBlockEntityTypes;
import com.simibubi.create.content.kinetics.base.RotatedPillarKineticBlock;
import com.simibubi.create.foundation.block.IBE;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.Direction.Axis;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;

/**
 * Port of Create's GearboxBlock.
 * <p>
 * First pass: there is no separate vertical gearbox item yet. Placing normally gives the
 * standard (axis = Y, four horizontal shafts) gearbox; sneak-placing uses the clicked
 * face's axis, which covers the vertical variants.
 */
public class GearboxBlock extends RotatedPillarKineticBlock implements IBE<GearboxBlockEntity> {

	public static final MapCodec<GearboxBlock> CODEC = simpleCodec(GearboxBlock::new);

	public GearboxBlock(Properties properties) {
		super(properties);
	}

	@Override
	protected MapCodec<? extends GearboxBlock> codec() {
		return CODEC;
	}

	@Override
	public BlockState getStateForPlacement(BlockPlaceContext context) {
		if (context.getPlayer() != null && context.getPlayer()
			.isShiftKeyDown())
			return defaultBlockState().setValue(AXIS, context.getClickedFace()
				.getAxis());
		return defaultBlockState().setValue(AXIS, Axis.Y);
	}

	// IRotate:

	@Override
	public boolean hasShaftTowards(LevelReader world, BlockPos pos, BlockState state, Direction face) {
		return face.getAxis() != state.getValue(AXIS);
	}

	@Override
	public Axis getRotationAxis(BlockState state) {
		return state.getValue(AXIS);
	}

	@Override
	public Class<GearboxBlockEntity> getBlockEntityClass() {
		return GearboxBlockEntity.class;
	}

	@Override
	public BlockEntityType<? extends GearboxBlockEntity> getBlockEntityType() {
		return AllBlockEntityTypes.GEARBOX.get();
	}
}
