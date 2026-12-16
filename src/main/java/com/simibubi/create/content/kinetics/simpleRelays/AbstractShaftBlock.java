package com.simibubi.create.content.kinetics.simpleRelays;

import net.minecraft.world.level.material.FluidState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.ScheduledTickAccess;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.util.RandomSource;
import com.simibubi.create.foundation.block.ProperWaterloggedBlock;
import com.simibubi.create.content.decoration.encasing.EncasableBlock;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.BlockHitResult;
import com.simibubi.create.AllBlockEntityTypes;
import com.simibubi.create.content.kinetics.base.RotatedPillarKineticBlock;
import com.simibubi.create.foundation.block.IBE;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.Direction.Axis;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.block.RenderShape;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.pathfinder.PathComputationType;

import com.simibubi.create.content.decoration.bracket.BracketedBlockEntityBehaviour;
import net.minecraft.world.item.context.UseOnContext;
/**
 * Port of Create's AbstractShaftBlock + AbstractSimpleShaftBlock.
 * <p>
 * No waterlogging or brackets. Encasing as in Create ({@link EncasableBlock}). The block itself is not part of the
 * chunk mesh ({@link RenderShape#INVISIBLE}); the rotating model is drawn by
 * {@link com.simibubi.create.content.kinetics.base.KineticBlockEntityRenderer}, which
 * takes over from Create's Flywheel visuals.
 */
public abstract class AbstractShaftBlock extends RotatedPillarKineticBlock
	implements IBE<SimpleKineticBlockEntity>, EncasableBlock, ProperWaterloggedBlock {

	// D7: Create's IWrenchableWithBracket
	@Override
	public InteractionResult onWrenched(BlockState state, UseOnContext context) {
		if (BracketedBlockEntityBehaviour.tryRemoveBracket(context))
			return InteractionResult.SUCCESS;
		return super.onWrenched(state, context);
	}

	public AbstractShaftBlock(Properties properties) {
		super(properties);
		registerDefaultState(defaultBlockState().setValue(WATERLOGGED, false));
	}

	/** Create's ShaftBlock / CogWheelBlock useItemOn: encase with a casing (the girder and placement helper interactions are in ShaftBlock). */
	@Override
	protected InteractionResult useItemOn(ItemStack stack, BlockState state, Level level, BlockPos pos, Player player,
		InteractionHand hand, BlockHitResult hitResult) {
		if (player.isShiftKeyDown() || !player.mayBuild())
			return InteractionResult.TRY_WITH_EMPTY_HAND;
		InteractionResult result = tryEncase(state, level, pos, stack, player, hand, hitResult);
		if (result.consumesAction())
			return result;
		return InteractionResult.TRY_WITH_EMPTY_HAND;
	}

	@Override
	protected boolean isPathfindable(BlockState state, PathComputationType pathComputationType) {
		return false;
	}

	@Override
	protected RenderShape getRenderShape(BlockState state) {
		return RenderShape.INVISIBLE;
	}

	@Override
	public Class<SimpleKineticBlockEntity> getBlockEntityClass() {
		return SimpleKineticBlockEntity.class;
	}

	@Override
	public BlockEntityType<? extends SimpleKineticBlockEntity> getBlockEntityType() {
		return AllBlockEntityTypes.SIMPLE_KINETIC.get();
	}

	@Override
	public boolean hasShaftTowards(LevelReader world, BlockPos pos, BlockState state, Direction face) {
		return face.getAxis() == state.getValue(AXIS);
	}

	@Override
	public Axis getRotationAxis(BlockState state) {
		return state.getValue(AXIS);
	}

	// Create: ProperWaterloggedBlock
	@Override
	protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
		super.createBlockStateDefinition(builder.add(WATERLOGGED));
	}

	@Override
	protected FluidState getFluidState(BlockState state) {
		return fluidState(state);
	}

	@Override
	protected BlockState updateShape(BlockState state, LevelReader level, ScheduledTickAccess ticks, BlockPos pos,
		Direction direction, BlockPos neighbourPos, BlockState neighbourState, RandomSource random) {
		updateWater(level, ticks, state, pos);
		return super.updateShape(state, level, ticks, pos, direction, neighbourPos, neighbourState, random);
	}

	@Override
	public BlockState getStateForPlacement(BlockPlaceContext context) {
		return withWater(super.getStateForPlacement(context), context);
	}

}
