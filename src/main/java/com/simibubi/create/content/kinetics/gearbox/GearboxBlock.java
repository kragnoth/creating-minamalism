package com.simibubi.create.content.kinetics.gearbox;

import com.mojang.serialization.MapCodec;
import com.simibubi.create.AllBlockEntityTypes;
import com.simibubi.create.AllItems;
import com.simibubi.create.content.kinetics.base.RotatedPillarKineticBlock;
import com.simibubi.create.foundation.block.IBE;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.Direction.Axis;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;

/**
 * Port of Create's GearboxBlock. The horizontal-axis variant is placed by
 * {@link VerticalGearboxItem}; drops are handled by the loot table (vertical gearbox for
 * a horizontal axis) instead of a getDrops override.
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
		return defaultBlockState().setValue(AXIS, Axis.Y);
	}

	@Override
	public ItemStack getCloneItemStack(LevelReader level, BlockPos pos, BlockState state,
		boolean includeData, Player player) {
		if (state.getValue(AXIS)
			.isVertical())
			return super.getCloneItemStack(level, pos, state, includeData, player);
		return new ItemStack(AllItems.VERTICAL_GEARBOX.get());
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
