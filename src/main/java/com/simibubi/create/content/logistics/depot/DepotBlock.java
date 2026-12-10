package com.simibubi.create.content.logistics.depot;

import com.mojang.serialization.MapCodec;
import com.simibubi.create.AllBlockEntityTypes;
import com.simibubi.create.content.equipment.wrench.IWrenchable;
import com.simibubi.create.foundation.block.IBE;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.pathfinder.PathComputationType;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;

/**
 * Port of Create's DepotBlock (+ SharedDepotBlockMethods#onUse) with one addition for
 * this port: right-clicking the top with an item that a deploying / item application /
 * sequenced assembly step accepts applies it by hand, like a deployer would (see
 * {@link DepotManualApplication}). To put such an item down on an occupied depot, take the
 * depot's item off first (vanilla never calls block use while sneaking with an item in
 * hand, so sneaking can't be used to choose).
 * <p>
 * Not ported yet: waterlogging, catching dropped items, comparator output. Wrench (phase I): sneak-wrench picks it up, as in Create.
 */
public class DepotBlock extends Block implements IBE<DepotBlockEntity>, IWrenchable {

	public static final MapCodec<DepotBlock> CODEC = simpleCodec(DepotBlock::new);

	// Create: AllShapes.CASING_13PX (UP)
	private static final VoxelShape SHAPE = Block.box(0, 0, 0, 16, 13, 16);

	public DepotBlock(Properties properties) {
		super(properties);
	}

	@Override
	protected MapCodec<? extends DepotBlock> codec() {
		return CODEC;
	}

	@Override
	protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
		return SHAPE;
	}

	@Override
	protected InteractionResult useItemOn(ItemStack stack, BlockState state, Level level, BlockPos pos, Player player,
		InteractionHand hand, BlockHitResult hitResult) {
		return onUse(stack, level, pos, player, hand, hitResult);
	}

	@Override
	protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player,
		BlockHitResult hitResult) {
		return onUse(ItemStack.EMPTY, level, pos, player, InteractionHand.MAIN_HAND, hitResult);
	}

	private InteractionResult onUse(ItemStack stack, Level level, BlockPos pos, Player player, InteractionHand hand,
		BlockHitResult ray) {
		if (ray.getDirection() != Direction.UP)
			return InteractionResult.PASS;
		if (level.isClientSide())
			return InteractionResult.SUCCESS;

		DepotBlockEntity be = getBlockEntity(level, pos);
		if (be == null)
			return InteractionResult.PASS;

		// Port addition: work the item on the depot by hand
		if (!stack.isEmpty()
			&& DepotManualApplication.tryApply(level, pos, be, player, hand, stack)) {
			be.sendData();
			return InteractionResult.SUCCESS;
		}

		// Create behaviour: take everything, then put the held stack down
		boolean hadItems = !be.isEmpty();
		for (ItemStack taken : be.takeAll())
			player.getInventory()
				.placeItemBackInInventory(taken);
		if (hadItems)
			level.playSound(null, pos, SoundEvents.ITEM_PICKUP, SoundSource.PLAYERS, .2f,
				1f + level.getRandom()
					.nextFloat());

		if (!stack.isEmpty()) {
			be.setHeldItem(stack.copy());
			player.setItemInHand(hand, ItemStack.EMPTY);
			level.playSound(null, pos, SoundEvents.ITEM_FRAME_ADD_ITEM, SoundSource.BLOCKS, .5f, 1f);
		}

		be.sendData();
		return InteractionResult.SUCCESS;
	}

	@Override
	protected boolean isPathfindable(BlockState state, PathComputationType pathComputationType) {
		return false;
	}

	@Override
	public Class<DepotBlockEntity> getBlockEntityClass() {
		return DepotBlockEntity.class;
	}

	@Override
	public BlockEntityType<? extends DepotBlockEntity> getBlockEntityType() {
		return AllBlockEntityTypes.DEPOT.get();
	}

}
