package com.simibubi.create.content.kinetics.simpleRelays;

import net.minecraft.core.Direction.Axis;
import com.simibubi.create.content.kinetics.base.KineticBlockEntity;
import com.simibubi.create.content.decoration.girder.GirderEncasedShaftBlock;
import java.util.function.Predicate;

import com.mojang.serialization.MapCodec;
import com.simibubi.create.AllBlocks;
import com.simibubi.create.AllShapes;
import com.simibubi.create.foundation.placement.IPlacementHelper;
import com.simibubi.create.foundation.placement.PlacementHelpers;
import com.simibubi.create.foundation.placement.PlacementOffset;
import com.simibubi.create.foundation.placement.PoleHelper;
import com.simibubi.create.content.kinetics.steamEngine.PoweredShaftBlock;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;

/**
 * Port of Create's ShaftBlock, with its pole placement helper (phase I): clicking a shaft with a shaft or cogwheel
 * extends the line along the shaft's axis, through powered shafts too. A shaft placed where a steam engine can drive
 * it becomes a powered shaft ({@link #pickCorrectShaftType}), as in Create.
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

	/** Create: a shaft next to a steam engine's shaft position becomes a powered shaft. */
	public static BlockState pickCorrectShaftType(BlockState stateForPlacement, Level level, BlockPos pos) {
		if (PoweredShaftBlock.stillValid(stateForPlacement, level, pos))
			return PoweredShaftBlock.getEquivalent(stateForPlacement);
		return stateForPlacement;
	}

	@Override
	public BlockState getStateForPlacement(BlockPlaceContext context) {
		return pickCorrectShaftType(super.getStateForPlacement(context), context.getLevel(), context.getClickedPos());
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

		// Create: a metal girder on a horizontal shaft makes a girder encased shaft
		if (stack.is(AllBlocks.METAL_GIRDER.asItem()) && state.getValue(AXIS) != Axis.Y) {
			KineticBlockEntity.switchToBlockState(level, pos, AllBlocks.METAL_GIRDER_ENCASED_SHAFT.get()
				.defaultBlockState()
				.setValue(WATERLOGGED, state.getValue(WATERLOGGED))
				.setValue(GirderEncasedShaftBlock.HORIZONTAL_AXIS, state.getValue(AXIS) == Axis.Z ? Axis.Z : Axis.X));
			if (!level.isClientSide() && !player.isCreative()) {
				stack.shrink(1);
				if (stack.isEmpty())
					player.setItemInHand(hand, ItemStack.EMPTY);
			}
			return InteractionResult.SUCCESS;
		}

		IPlacementHelper helper = PlacementHelpers.get(placementHelperId);
		if (helper.matchesItem(stack) && stack.getItem() instanceof BlockItem blockItem)
			return helper.getOffset(player, level, state, pos, hitResult)
				.placeInWorld(level, blockItem, player, hand, hitResult);

		return InteractionResult.TRY_WITH_EMPTY_HAND;
	}

	/** Create: extends a shaft along its axis (works with shafts and cogwheels as the held item). */
	private static class PlacementHelper extends PoleHelper<Direction.Axis> {

		private PlacementHelper() {
			// Create: the line runs through shafts, cogwheels and powered shafts
			super(state -> state.getBlock() instanceof AbstractShaftBlock || state.getBlock() instanceof PoweredShaftBlock,
				state -> state.getValue(AXIS), AXIS);
		}

		@Override
		public Predicate<ItemStack> getItemPredicate() {
			return i -> i.getItem() instanceof BlockItem blockItem && blockItem.getBlock() instanceof AbstractShaftBlock;
		}

		@Override
		public Predicate<BlockState> getStatePredicate() {
			return s -> isShaft(s) || s.is(AllBlocks.POWERED_SHAFT.get());
		}

		@Override
		public PlacementOffset getOffset(Player player, Level level, BlockState state, BlockPos pos,
			BlockHitResult ray) {
			PlacementOffset offset = super.getOffset(player, level, state, pos, ray);
			if (offset.isSuccessful()) {
				BlockPos target = offset.getBlockPos();
				offset.withTransform(offset.getTransform()
					.andThen(s -> level.isClientSide() ? s : pickCorrectShaftType(s, level, target)));
			}
			return offset;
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
