package com.simibubi.create.content.kinetics.transmission;

import org.jspecify.annotations.Nullable;

import com.mojang.serialization.MapCodec;
import com.simibubi.create.AllBlockEntityTypes;
import com.simibubi.create.content.kinetics.RotationPropagator;
import com.simibubi.create.content.kinetics.base.KineticBlockEntity;
import com.simibubi.create.content.kinetics.base.RotatedPillarKineticBlock;
import com.simibubi.create.foundation.block.IBE;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.Direction.Axis;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.RandomSource;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition.Builder;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.pathfinder.PathComputationType;
import net.minecraft.world.level.redstone.Orientation;
import net.minecraft.world.ticks.TickPriority;

/**
 * Port of Create's GearshiftBlock (with AbstractEncasedShaftBlock folded in): a shaft block that reverses the half
 * away from the source while powered. Port changes: 26.1.2's {@code neighborChanged} takes an {@link Orientation}
 * instead of the neighbour position (Create did not use it either); the casing hooks of the encased shaft are not
 * needed, so this extends the pillar kinetic block directly.
 */
public class GearshiftBlock extends RotatedPillarKineticBlock implements IBE<SplitShaftBlockEntity> {

	public static final MapCodec<GearshiftBlock> CODEC = simpleCodec(GearshiftBlock::new);
	public static final BooleanProperty POWERED = BlockStateProperties.POWERED;

	public GearshiftBlock(Properties properties) {
		super(properties);
		registerDefaultState(defaultBlockState().setValue(POWERED, false));
	}

	@Override
	protected MapCodec<? extends GearshiftBlock> codec() {
		return CODEC;
	}

	@Override
	protected void createBlockStateDefinition(Builder<Block, BlockState> builder) {
		builder.add(POWERED);
		super.createBlockStateDefinition(builder);
	}

	@Override
	public BlockState getStateForPlacement(BlockPlaceContext context) {
		return super.getStateForPlacement(context).setValue(POWERED,
			context.getLevel().hasNeighborSignal(context.getClickedPos()));
	}

	@Override
	protected void neighborChanged(BlockState state, Level level, BlockPos pos, Block block,
		@Nullable Orientation orientation, boolean isMoving) {
		if (level.isClientSide())
			return;
		boolean previouslyPowered = state.getValue(POWERED);
		if (previouslyPowered != level.hasNeighborSignal(pos)) {
			detachKinetics(level, pos, true);
			level.setBlock(pos, state.cycle(POWERED), Block.UPDATE_CLIENTS);
		}
	}

	@Override
	public boolean hasShaftTowards(LevelReader world, BlockPos pos, BlockState state, Direction face) {
		return face.getAxis() == state.getValue(AXIS);
	}

	@Override
	public Axis getRotationAxis(BlockState state) {
		return state.getValue(AXIS);
	}

	@Override
	protected boolean isPathfindable(BlockState state, PathComputationType pathComputationType) {
		return false;
	}

	@Override
	public Class<SplitShaftBlockEntity> getBlockEntityClass() {
		return SplitShaftBlockEntity.class;
	}

	@Override
	public BlockEntityType<? extends SplitShaftBlockEntity> getBlockEntityType() {
		return AllBlockEntityTypes.GEARSHIFT.get();
	}

	/** Drops this block's rotation from its network; optionally re-adds it one tick later (before other ticks). */
	public void detachKinetics(Level level, BlockPos pos, boolean reAttachNextTick) {
		BlockEntity be = level.getBlockEntity(pos);
		if (!(be instanceof KineticBlockEntity kte))
			return;
		RotationPropagator.handleRemoved(level, pos, kte);
		if (reAttachNextTick)
			level.scheduleTick(pos, this, 1, TickPriority.EXTREMELY_HIGH);
	}

	@Override
	protected void tick(BlockState state, ServerLevel level, BlockPos pos, RandomSource random) {
		BlockEntity be = level.getBlockEntity(pos);
		if (!(be instanceof KineticBlockEntity kte))
			return;
		RotationPropagator.handleAdded(level, pos, kte);
	}

}
