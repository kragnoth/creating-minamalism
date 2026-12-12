package com.simibubi.create.content.fluids.drain;

import com.mojang.serialization.MapCodec;
import com.simibubi.create.AllBlockEntityTypes;
import com.simibubi.create.AllShapes;
import com.simibubi.create.content.equipment.wrench.IWrenchable;
import com.simibubi.create.content.fluids.transfer.GenericItemEmptying;
import com.simibubi.create.content.kinetics.belt.behaviour.DirectBeltInputBehaviour;
import com.simibubi.create.foundation.block.IBE;
import com.simibubi.create.foundation.blockEntity.ComparatorUtil;
import com.simibubi.create.foundation.blockEntity.behaviour.BlockEntityBehaviour;
import com.simibubi.create.foundation.fluid.FluidHelper;

import org.jspecify.annotations.Nullable;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityTicker;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.pathfinder.PathComputationType;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;

/**
 * Port of Create's ItemDrainBlock: right-click with a fluid container empties it into the drain (or, with an empty
 * hand, takes the held item back); items thrown on top are taken in; comparator output is the tank's fill level.
 * <p>
 * Port changes for 26.1.2: {@code useItemOn} / {@code useWithoutItem} return {@code InteractionResult}; a fluid item
 * answers on both sides so the client never goes on to the item's own use (a bucket placing its fluid in the world);
 * {@code updateEntityMovementAfterFallOn}; ticks on both sides (the client animates the rolling item); the held item
 * drops from the block entity ({@link ItemDrainBlockEntity#preRemoveSideEffects}). Not ported: the placement
 * advancement.
 */
public class ItemDrainBlock extends Block implements IWrenchable, IBE<ItemDrainBlockEntity> {

	public static final MapCodec<ItemDrainBlock> CODEC = simpleCodec(ItemDrainBlock::new);

	public ItemDrainBlock(Properties properties) {
		super(properties);
	}

	@Override
	protected MapCodec<? extends ItemDrainBlock> codec() {
		return CODEC;
	}

	@Override
	public <S extends BlockEntity> @Nullable BlockEntityTicker<S> getTicker(Level level, BlockState state,
		BlockEntityType<S> type) {
		return (l, p, s, be) -> {
			if (be instanceof ItemDrainBlockEntity drain)
				drain.tick();
		};
	}

	@Override
	protected InteractionResult useItemOn(ItemStack stack, BlockState state, Level level, BlockPos pos, Player player,
		InteractionHand hand, BlockHitResult hitResult) {
		if (stack.isEmpty())
			return InteractionResult.TRY_WITH_EMPTY_HAND;
		if (stack.getItem() instanceof BlockItem && !FluidHelper.isFluidContainer(stack))
			return InteractionResult.TRY_WITH_EMPTY_HAND;

		ItemDrainBlockEntity be = getBlockEntity(level, pos);
		if (be == null)
			return InteractionResult.TRY_WITH_EMPTY_HAND;

		be.internalTank.allowInsertion();
		boolean exchanged = tryExchange(level, player, hand, stack, be);
		be.internalTank.forbidInsertion();
		if (exchanged)
			return InteractionResult.SUCCESS;

		takeHeldItem(level, player, be);
		return InteractionResult.SUCCESS;
	}

	@Override
	protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player,
		BlockHitResult hitResult) {
		ItemDrainBlockEntity be = getBlockEntity(level, pos);
		if (be == null)
			return InteractionResult.PASS;
		takeHeldItem(level, player, be);
		return InteractionResult.SUCCESS;
	}

	private static void takeHeldItem(Level level, Player player, ItemDrainBlockEntity be) {
		ItemStack heldItemStack = be.getHeldItemStack();
		if (level.isClientSide() || heldItemStack.isEmpty())
			return;
		player.getInventory()
			.placeItemBackInInventory(heldItemStack);
		be.heldItem = null;
		be.notifyUpdate();
	}

	protected boolean tryExchange(Level level, Player player, InteractionHand hand, ItemStack heldItem,
		ItemDrainBlockEntity be) {
		if (FluidHelper.tryEmptyItemIntoBE(level, player, hand, heldItem, be))
			return true;
		return GenericItemEmptying.canItemBeEmptied(level, heldItem);
	}

	@Override
	public void updateEntityMovementAfterFallOn(BlockGetter worldIn, Entity entityIn) {
		super.updateEntityMovementAfterFallOn(worldIn, entityIn);
		if (!(entityIn instanceof ItemEntity itemEntity))
			return;
		if (!entityIn.isAlive())
			return;
		if (entityIn.level()
			.isClientSide())
			return;

		DirectBeltInputBehaviour inputBehaviour =
			BlockEntityBehaviour.get(worldIn, entityIn.blockPosition(), DirectBeltInputBehaviour.TYPE);
		if (inputBehaviour == null)
			return;
		Vec3 deltaMovement = entityIn.getDeltaMovement()
			.multiply(1, 0, 1)
			.normalize();
		Direction nearest =
			Direction.getApproximateNearest((float) deltaMovement.x, (float) deltaMovement.y, (float) deltaMovement.z);
		ItemStack remainder = inputBehaviour.handleInsertion(itemEntity.getItem(), nearest, false);
		itemEntity.setItem(remainder);
		if (remainder.isEmpty())
			itemEntity.discard();
	}

	@Override
	protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
		return AllShapes.CASING_13PX_UP;
	}

	@Override
	protected boolean hasAnalogOutputSignal(BlockState state) {
		return true;
	}

	@Override
	protected int getAnalogOutputSignal(BlockState blockState, Level level, BlockPos pos, Direction direction) {
		return ComparatorUtil.levelOfSmartFluidTank(level, pos);
	}

	@Override
	protected boolean isPathfindable(BlockState state, PathComputationType pathComputationType) {
		return false;
	}

	@Override
	public Class<ItemDrainBlockEntity> getBlockEntityClass() {
		return ItemDrainBlockEntity.class;
	}

	@Override
	public BlockEntityType<? extends ItemDrainBlockEntity> getBlockEntityType() {
		return AllBlockEntityTypes.ITEM_DRAIN.get();
	}

}
