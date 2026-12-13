package com.simibubi.create.content.kinetics.chainDrive;

import org.jspecify.annotations.Nullable;

import com.mojang.serialization.MapCodec;
import com.simibubi.create.AllBlockEntityTypes;
import com.simibubi.create.content.kinetics.base.KineticBlockEntity;

import net.minecraft.core.BlockPos;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition.Builder;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.level.redstone.Orientation;

/**
 * Port of Create's ChainGearshiftBlock (adjustable chain gearshift): a chain drive whose redstone signal changes the
 * speed passed along the chain ({@link ChainGearshiftBlockEntity}).
 * 26.1.2 / port changes: {@code neighborChanged} takes an {@link Orientation} instead of the neighbour position
 * (Create did not use it); the port's {@code IBE} has no {@code withBlockEntityDo}, so the block entity is looked up
 * inline. Not a gear mesh (no gear slipping), like the chain drive.
 */
public class ChainGearshiftBlock extends ChainDriveBlock {

	public static final MapCodec<ChainGearshiftBlock> CODEC = simpleCodec(ChainGearshiftBlock::new);

	public static final BooleanProperty POWERED = BlockStateProperties.POWERED;

	public ChainGearshiftBlock(Properties properties) {
		super(properties);
		registerDefaultState(defaultBlockState().setValue(POWERED, false));
	}

	@Override
	protected MapCodec<? extends ChainGearshiftBlock> codec() {
		return CODEC;
	}

	@Override
	protected void createBlockStateDefinition(Builder<Block, BlockState> builder) {
		super.createBlockStateDefinition(builder.add(POWERED));
	}

	@Override
	public void onPlace(BlockState state, Level worldIn, BlockPos pos, BlockState oldState, boolean isMoving) {
		super.onPlace(state, worldIn, pos, oldState, isMoving);
		if (oldState.getBlock() == state.getBlock())
			return;
		if (worldIn.getBlockEntity(pos) instanceof ChainGearshiftBlockEntity be)
			be.neighbourChanged();
	}

	@Override
	public BlockState getStateForPlacement(BlockPlaceContext context) {
		return super.getStateForPlacement(context).setValue(POWERED, context.getLevel()
			.hasNeighborSignal(context.getClickedPos()));
	}

	@Override
	protected boolean areStatesKineticallyEquivalent(BlockState oldState, BlockState newState) {
		return super.areStatesKineticallyEquivalent(oldState, newState)
			&& oldState.getValue(POWERED) == newState.getValue(POWERED);
	}

	@Override
	protected void neighborChanged(BlockState state, Level worldIn, BlockPos pos, Block blockIn,
		@Nullable Orientation orientation, boolean isMoving) {
		if (worldIn.isClientSide())
			return;

		if (worldIn.getBlockEntity(pos) instanceof ChainGearshiftBlockEntity be)
			be.neighbourChanged();

		boolean previouslyPowered = state.getValue(POWERED);
		if (previouslyPowered != worldIn.hasNeighborSignal(pos))
			worldIn.setBlock(pos, state.cycle(POWERED), Block.UPDATE_CLIENTS | Block.UPDATE_KNOWN_SHAPE);
	}

	@Override
	public BlockEntityType<? extends KineticBlockEntity> getBlockEntityType() {
		return AllBlockEntityTypes.ADJUSTABLE_CHAIN_GEARSHIFT.get();
	}

}
