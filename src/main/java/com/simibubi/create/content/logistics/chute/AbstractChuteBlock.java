package com.simibubi.create.content.logistics.chute;

import org.jspecify.annotations.Nullable;

import com.simibubi.create.content.equipment.wrench.IWrenchable;
import com.simibubi.create.content.kinetics.belt.behaviour.DirectBeltInputBehaviour;
import com.simibubi.create.foundation.block.IBE;
import com.simibubi.create.foundation.blockEntity.behaviour.BlockEntityBehaviour;
import com.simibubi.create.foundation.item.ItemHelper;
import com.simibubi.create.foundation.utility.Iterate;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.RandomSource;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelAccessor;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.ScheduledTickAccess;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityTicker;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;

/**
 * Port of Create's AbstractChuteBlock: items falling onto a chute go in from the top; an empty hand takes the item
 * out; placing / removing a chute reschedules the diagonal chutes around it so their shapes update.
 * <p>
 * 26.1.2: {@code neighborChanged} no longer names the neighbour, so "the block below changed" comes from
 * {@code updateShape}; removal work runs in {@code affectNeighborsAfterRemoval} (the block entity's own part in
 * {@link ChuteBlockEntity#preRemoveSideEffects}); {@code updateEntityMovementAfterFallOn}; the block entity ticks
 * on both sides. Not ported: packages, the placement advancement.
 */
public abstract class AbstractChuteBlock extends Block implements IWrenchable, IBE<ChuteBlockEntity> {

	public AbstractChuteBlock(Properties p_i48440_1_) {
		super(p_i48440_1_);
	}

	public static boolean isChute(BlockState state) {
		return state.getBlock() instanceof AbstractChuteBlock;
	}

	public static boolean isOpenChute(BlockState state) {
		return isChute(state) && ((AbstractChuteBlock) state.getBlock()).isOpen(state);
	}

	public static boolean isTransparentChute(BlockState state) {
		return isChute(state) && ((AbstractChuteBlock) state.getBlock()).isTransparent(state);
	}

	public static @Nullable Direction getChuteFacing(BlockState state) {
		return !isChute(state) ? null : ((AbstractChuteBlock) state.getBlock()).getFacing(state);
	}

	public Direction getFacing(BlockState state) {
		return Direction.DOWN;
	}

	public boolean isOpen(BlockState state) {
		return true;
	}

	public boolean isTransparent(BlockState state) {
		return false;
	}

	@Override
	public void updateEntityMovementAfterFallOn(BlockGetter worldIn, Entity entityIn) {
		super.updateEntityMovementAfterFallOn(worldIn, entityIn);
		ItemStack stack = ItemHelper.fromItemEntity(entityIn);
		if (stack.isEmpty())
			return;
		if (entityIn.level()
			.isClientSide())
			return;
		if (!entityIn.isAlive())
			return;
		BlockPos pos = BlockPos.containing(entityIn.position()
			.add(0, 0.5f, 0))
			.below();
		DirectBeltInputBehaviour input =
			BlockEntityBehaviour.get(entityIn.level(), pos, DirectBeltInputBehaviour.TYPE);
		if (input == null)
			return;
		if (!input.canInsertFromSide(Direction.UP))
			return;

		ItemStack remainder = input.handleInsertion(stack, Direction.UP, false);
		if (remainder.isEmpty())
			entityIn.discard();
		else if (remainder.getCount() < stack.getCount() && entityIn instanceof ItemEntity itemEntity)
			itemEntity.setItem(remainder);
	}

	@Override
	protected void onPlace(BlockState state, Level world, BlockPos pos, BlockState oldState, boolean movedByPiston) {
		if (!world.isClientSide() && world.getBlockEntity(pos) instanceof ChuteBlockEntity chute)
			chute.onAdded();
		updateDiagonalNeighbour(state, world, pos);
	}

	protected void updateDiagonalNeighbour(BlockState state, Level world, BlockPos pos) {
		if (!isChute(state))
			return;
		AbstractChuteBlock block = (AbstractChuteBlock) state.getBlock();
		Direction facing = block.getFacing(state);
		BlockPos toUpdate = pos.below();
		if (facing.getAxis()
			.isHorizontal())
			toUpdate = toUpdate.relative(facing.getOpposite());

		scheduleChuteTick(world, toUpdate);
	}

	private static void scheduleChuteTick(LevelAccessor world, BlockPos toUpdate) {
		BlockState stateToUpdate = world.getBlockState(toUpdate);
		if (isChute(stateToUpdate) && !world.getBlockTicks()
			.hasScheduledTick(toUpdate, stateToUpdate.getBlock()))
			world.scheduleTick(toUpdate, stateToUpdate.getBlock(), 1);
	}

	@Override
	protected void affectNeighborsAfterRemoval(BlockState state, ServerLevel world, BlockPos pos,
		boolean movedByPiston) {
		super.affectNeighborsAfterRemoval(state, world, pos, movedByPiston);
		if (world.getBlockState(pos)
			.is(state.getBlock()))
			return;

		updateDiagonalNeighbour(state, world, pos);

		for (Direction direction : Iterate.horizontalDirections)
			scheduleChuteTick(world, pos.above()
				.relative(direction));
	}

	@Override
	protected void tick(BlockState pState, ServerLevel pLevel, BlockPos pPos, RandomSource pRandom) {
		BlockState updated = updateChuteState(pState, pLevel.getBlockState(pPos.above()), pLevel, pPos);
		if (pState != updated)
			pLevel.setBlockAndUpdate(pPos, updated);
	}

	@Override
	protected BlockState updateShape(BlockState state, LevelReader world, ScheduledTickAccess ticks, BlockPos pos,
		Direction direction, BlockPos neighbourPos, BlockState neighbourState, RandomSource random) {
		if (direction == Direction.DOWN && world.getBlockEntity(pos) instanceof ChuteBlockEntity chute)
			chute.blockBelowChanged();
		if (direction != Direction.UP)
			return state;
		return updateChuteState(state, neighbourState, world, pos);
	}

	public abstract BlockState updateChuteState(BlockState state, BlockState above, BlockGetter world, BlockPos pos);

	@Override
	protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
		return ChuteShapes.getShape(state);
	}

	@Override
	protected VoxelShape getCollisionShape(BlockState state, BlockGetter level, BlockPos pos,
		CollisionContext context) {
		return ChuteShapes.getCollisionShape(state);
	}

	@Override
	public <S extends BlockEntity> @Nullable BlockEntityTicker<S> getTicker(Level level, BlockState state,
		BlockEntityType<S> type) {
		return (l, p, s, be) -> {
			if (be instanceof ChuteBlockEntity chute)
				chute.tick();
		};
	}

	@Override
	public Class<ChuteBlockEntity> getBlockEntityClass() {
		return ChuteBlockEntity.class;
	}

	@Override
	protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player,
		BlockHitResult hitResult) {
		ChuteBlockEntity be = getBlockEntity(level, pos);
		if (be == null || be.item.isEmpty())
			return InteractionResult.PASS;
		if (level.isClientSide())
			return InteractionResult.SUCCESS;
		player.getInventory()
			.placeItemBackInInventory(be.item);
		be.setItem(ItemStack.EMPTY);
		return InteractionResult.SUCCESS;
	}

}
