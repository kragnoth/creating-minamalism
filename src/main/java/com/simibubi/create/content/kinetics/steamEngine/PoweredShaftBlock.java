package com.simibubi.create.content.kinetics.steamEngine;

import net.minecraft.world.level.material.FluidState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.ScheduledTickAccess;
import net.minecraft.world.item.context.BlockPlaceContext;
import com.simibubi.create.foundation.block.ProperWaterloggedBlock;
import org.jspecify.annotations.Nullable;

import com.mojang.serialization.MapCodec;

import com.simibubi.create.AllBlockEntityTypes;
import com.simibubi.create.AllBlocks;
import com.simibubi.create.AllShapes;
import com.simibubi.create.content.kinetics.base.RotatedPillarKineticBlock;
import com.simibubi.create.content.kinetics.simpleRelays.ShaftBlock;

import com.simibubi.create.foundation.block.IBE;
import com.simibubi.create.foundation.utility.Iterate;
import com.simibubi.create.foundation.placement.IPlacementHelper;
import com.simibubi.create.foundation.placement.PlacementHelpers;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.Direction.Axis;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.RandomSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.RenderShape;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityTicker;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.pathfinder.PathComputationType;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;

/**
 * Port of Create's PoweredShaftBlock: the shaft a steam engine turns into a generator.
 * <p>
 * 26.1.2 / port changes: extends {@link RotatedPillarKineticBlock} with {@code IBE<PoweredShaftBlockEntity>} and
 * repeats the shaft basics (axis, no pathfinding, {@code INVISIBLE} render shape: the BE renderer draws it) because
 * the port's {@code AbstractShaftBlock} is typed to {@code SimpleKineticBlockEntity} (Create: {@code KineticBlockEntity}).
 * No waterlogging (the port's shafts have none), new {@code getCloneItemStack} signature, {@code codec()}.
 */
public class PoweredShaftBlock extends RotatedPillarKineticBlock implements IBE<PoweredShaftBlockEntity>, ProperWaterloggedBlock {

	public static final MapCodec<PoweredShaftBlock> CODEC = simpleCodec(PoweredShaftBlock::new);

	public PoweredShaftBlock(Properties properties) {
		super(properties);
		registerDefaultState(defaultBlockState().setValue(WATERLOGGED, false));
	}

	@Override
	protected MapCodec<? extends PoweredShaftBlock> codec() {
		return CODEC;
	}

	@Override
	protected VoxelShape getShape(BlockState pState, BlockGetter pLevel, BlockPos pPos, CollisionContext pContext) {
		return AllShapes.EIGHT_VOXEL_POLE.get(pState.getValue(AXIS));
	}

	@Override
	public Class<PoweredShaftBlockEntity> getBlockEntityClass() {
		return PoweredShaftBlockEntity.class;
	}

	@Override
	public BlockEntityType<? extends PoweredShaftBlockEntity> getBlockEntityType() {
		return AllBlockEntityTypes.POWERED_SHAFT.get();
	}

	/**
	 * Server: the port's usual {@code IBE} ticker. Client: only the warm-up countdown. Create ticks the shaft on both
	 * sides; without it the client copy keeps the {@code Warmup} it was first synced with, never counts as powered
	 * ({@link PoweredShaftBlockEntity#canBePoweredBy}) and the engine draws no piston / linkage and no steam.
	 */
	@Override
	public <S extends BlockEntity> @Nullable BlockEntityTicker<S> getTicker(Level level, BlockState state,
		BlockEntityType<S> type) {
		if (!level.isClientSide())
			return IBE.super.getTicker(level, state, type);
		return (l, p, s, be) -> {
			if (be instanceof PoweredShaftBlockEntity shaft && shaft.initialTicks > 0)
				shaft.initialTicks--;
		};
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
	protected RenderShape getRenderShape(BlockState state) {
		return RenderShape.INVISIBLE;
	}

	@Override
	protected InteractionResult useItemOn(ItemStack stack, BlockState state, Level level, BlockPos pos, Player player, InteractionHand hand, BlockHitResult hitResult) {
		if (player.isShiftKeyDown() || !player.mayBuild())
			return InteractionResult.TRY_WITH_EMPTY_HAND;

		IPlacementHelper helper = PlacementHelpers.get(ShaftBlock.placementHelperId);
		if (helper.matchesItem(stack) && stack.getItem() instanceof BlockItem blockItem)
			return helper.getOffset(player, level, state, pos, hitResult)
				.placeInWorld(level, blockItem, player, hand, hitResult);

		return InteractionResult.TRY_WITH_EMPTY_HAND;
	}

	@Override
	protected void tick(BlockState pState, ServerLevel pLevel, BlockPos pPos, RandomSource pRandom) {
		if (!stillValid(pState, pLevel, pPos))
			pLevel.setBlock(pPos, AllBlocks.SHAFT.get().defaultBlockState()
				.setValue(ShaftBlock.AXIS, pState.getValue(AXIS))
				.setValue(WATERLOGGED, pState.getValue(WATERLOGGED)), Block.UPDATE_ALL);
	}

	@Override
	protected ItemStack getCloneItemStack(LevelReader level, BlockPos pos, BlockState state, boolean includeData) {
		return new ItemStack(AllBlocks.SHAFT.get());
	}

	@Override
	protected boolean canSurvive(BlockState pState, LevelReader pLevel, BlockPos pPos) {
		return stillValid(pState, pLevel, pPos);
	}

	public static boolean stillValid(BlockState pState, LevelReader pLevel, BlockPos pPos) {
		for (Direction d : Iterate.directions) {
			if (d.getAxis() == pState.getValue(AXIS))
				continue;
			BlockPos enginePos = pPos.relative(d, 2);
			BlockState engineState = pLevel.getBlockState(enginePos);
			if (!(engineState.getBlock() instanceof SteamEngineBlock engine))
				continue;
			if (!SteamEngineBlock.getShaftPos(engineState, enginePos)
				.equals(pPos))
				continue;
			if (SteamEngineBlock.isShaftValid(engineState, pState))
				return true;
		}
		return false;
	}

	public static BlockState getEquivalent(BlockState stateForPlacement) {
		return AllBlocks.POWERED_SHAFT.get().defaultBlockState()
			.setValue(PoweredShaftBlock.AXIS, stateForPlacement.getValue(ShaftBlock.AXIS))
			.setValue(WATERLOGGED, stateForPlacement.hasProperty(WATERLOGGED) && stateForPlacement.getValue(WATERLOGGED));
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
