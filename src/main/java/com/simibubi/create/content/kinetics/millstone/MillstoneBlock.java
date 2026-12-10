package com.simibubi.create.content.kinetics.millstone;

import org.jspecify.annotations.Nullable;

import com.mojang.serialization.MapCodec;
import com.simibubi.create.AllBlockEntityTypes;
import com.simibubi.create.AllShapes;
import com.simibubi.create.content.kinetics.base.KineticBlock;
import com.simibubi.create.content.kinetics.simpleRelays.ICogWheel;
import com.simibubi.create.foundation.block.IBE;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.Direction.Axis;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityTicker;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.pathfinder.PathComputationType;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;
import net.neoforged.neoforge.transfer.item.ItemResource;
import net.neoforged.neoforge.transfer.item.ItemUtil;

/**
 * Port of Create's MillstoneBlock: a small cog with a shaft input from below. Items are fed by throwing them on
 * top, or by anything using the item capability (hoppers, chutes); the GUI-less inventory is emptied by hand.
 * <p>
 * Empty hand right-click is Create's: takes all outputs, or the input if there are no outputs.
 * Sneak + empty hand (author's request, not in Create): takes outputs and input at once.
 */
public class MillstoneBlock extends KineticBlock implements IBE<MillstoneBlockEntity>, ICogWheel {

	public static final MapCodec<MillstoneBlock> CODEC = simpleCodec(MillstoneBlock::new);

	public MillstoneBlock(Properties properties) {
		super(properties);
	}

	@Override
	protected MapCodec<? extends MillstoneBlock> codec() {
		return CODEC;
	}

	@Override
	protected VoxelShape getShape(BlockState state, BlockGetter worldIn, BlockPos pos, CollisionContext context) {
		return AllShapes.MILLSTONE;
	}

	@Override
	public boolean hasShaftTowards(LevelReader world, BlockPos pos, BlockState state, Direction face) {
		return face == Direction.DOWN;
	}

	@Override
	protected InteractionResult useItemOn(ItemStack stack, BlockState state, Level level, BlockPos pos, Player player,
		InteractionHand hand, BlockHitResult hitResult) {
		if (!stack.isEmpty())
			return InteractionResult.TRY_WITH_EMPTY_HAND;
		return takeContents(level, pos, player);
	}

	@Override
	protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player,
		BlockHitResult hitResult) {
		return takeContents(level, pos, player);
	}

	private InteractionResult takeContents(Level level, BlockPos pos, Player player) {
		if (!player.getMainHandItem()
			.isEmpty())
			return InteractionResult.PASS;
		if (level.isClientSide())
			return InteractionResult.SUCCESS;
		if (!(level.getBlockEntity(pos) instanceof MillstoneBlockEntity millstone))
			return InteractionResult.PASS;

		boolean both = player.isShiftKeyDown();
		boolean outputs = both || millstone.hasOutput();
		boolean input = both || !millstone.hasOutput();
		for (ItemStack taken : millstone.takeContents(outputs, input))
			player.getInventory()
				.placeItemBackInInventory(taken);

		millstone.setChanged();
		millstone.sendData();
		return InteractionResult.SUCCESS;
	}

	@Override
	public void updateEntityMovementAfterFallOn(BlockGetter worldIn, Entity entityIn) {
		super.updateEntityMovementAfterFallOn(worldIn, entityIn);

		if (entityIn.level()
			.isClientSide())
			return;
		if (!(entityIn instanceof ItemEntity itemEntity))
			return;
		if (!entityIn.isAlive())
			return;

		MillstoneBlockEntity millstone = null;
		BlockPos at = entityIn.blockPosition();
		for (BlockPos pos : new BlockPos[] { at, at.below() })
			if (millstone == null && worldIn.getBlockEntity(pos) instanceof MillstoneBlockEntity found)
				millstone = found;
		if (millstone == null)
			return;

		ItemStack item = itemEntity.getItem();
		ItemStack remainder = ItemUtil.insertItemReturnRemaining(millstone.capability, 0, item, false, null);
		if (remainder.isEmpty())
			itemEntity.discard();
		else if (remainder.getCount() < item.getCount())
			itemEntity.setItem(remainder);
	}

	@Override
	public Axis getRotationAxis(BlockState state) {
		return Axis.Y;
	}

	/** Grinding particles run on the client (IBE's ticker is server-only). */
	@Override
	public <S extends BlockEntity> @Nullable BlockEntityTicker<S> getTicker(Level level, BlockState state,
		BlockEntityType<S> type) {
		if (level.isClientSide())
			return (l, p, s, be) -> {
				if (be instanceof MillstoneBlockEntity millstone)
					millstone.clientTick();
			};
		return IBE.super.getTicker(level, state, type);
	}

	@Override
	public Class<MillstoneBlockEntity> getBlockEntityClass() {
		return MillstoneBlockEntity.class;
	}

	@Override
	public BlockEntityType<? extends MillstoneBlockEntity> getBlockEntityType() {
		return AllBlockEntityTypes.MILLSTONE.get();
	}

	@Override
	protected boolean isPathfindable(BlockState state, PathComputationType pathComputationType) {
		return false;
	}

}
