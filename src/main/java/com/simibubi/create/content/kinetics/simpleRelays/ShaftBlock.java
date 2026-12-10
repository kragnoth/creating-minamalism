package com.simibubi.create.content.kinetics.simpleRelays;

import java.util.function.Predicate;

import com.mojang.serialization.MapCodec;
import com.simibubi.create.AllBlocks;
import com.simibubi.create.AllShapes;
import com.simibubi.create.foundation.placement.IPlacementHelper;
import com.simibubi.create.foundation.placement.PlacementHelpers;
import com.simibubi.create.foundation.placement.PoleHelper;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;

/**
 * Port of Create's ShaftBlock, with its pole placement helper (phase I): clicking a shaft with a shaft or cogwheel
 * extends the line along the shaft's axis. Girder conversion and powered shafts are not ported.
 */
public class ShaftBlock extends AbstractShaftBlock {

	public static final MapCodec<ShaftBlock> CODEC = simpleCodec(ShaftBlock::new);

	public static final int placementHelperId = PlacementHelpers.register(new PlacementHelper());

	public ShaftBlock(Properties properties) {
		super(properties);
	}

	@Override
	protected MapCodec<? extends ShaftBlock> codec() {
		return CODEC;
	}

	public static boolean isShaft(BlockState state) {
		return state.is(AllBlocks.SHAFT.get());
	}

	@Override
	protected VoxelShape getShape(BlockState state, BlockGetter worldIn, BlockPos pos, CollisionContext context) {
		return AllShapes.SIX_VOXEL_POLE.get(state.getValue(AXIS));
	}

	@Override
	protected InteractionResult useItemOn(ItemStack stack, BlockState state, Level level, BlockPos pos, Player player,
		InteractionHand hand, BlockHitResult hitResult) {
		if (player.isShiftKeyDown() || !player.mayBuild())
			return InteractionResult.TRY_WITH_EMPTY_HAND;

		InteractionResult result = super.useItemOn(stack, state, level, pos, player, hand, hitResult);
		if (result.consumesAction())
			return result;

		IPlacementHelper helper = PlacementHelpers.get(placementHelperId);
		if (helper.matchesItem(stack) && stack.getItem() instanceof BlockItem blockItem)
			return helper.getOffset(player, level, state, pos, hitResult)
				.placeInWorld(level, blockItem, player, hand, hitResult);

		return InteractionResult.TRY_WITH_EMPTY_HAND;
	}

	/** Create: extends a shaft along its axis (works with shafts and cogwheels as the held item). */
	private static class PlacementHelper extends PoleHelper<Direction.Axis> {

		private PlacementHelper() {
			super(state -> state.getBlock() instanceof AbstractShaftBlock, state -> state.getValue(AXIS), AXIS);
		}

		@Override
		public Predicate<ItemStack> getItemPredicate() {
			return i -> i.getItem() instanceof BlockItem blockItem && blockItem.getBlock() instanceof AbstractShaftBlock;
		}

		@Override
		public Predicate<BlockState> getStatePredicate() {
			return ShaftBlock::isShaft;
		}

	}

	@Override
	public float getParticleTargetRadius() {
		return .35f;
	}

	@Override
	public float getParticleInitialRadius() {
		return .125f;
	}

}
