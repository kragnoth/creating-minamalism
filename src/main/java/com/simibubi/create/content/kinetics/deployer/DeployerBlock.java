package com.simibubi.create.content.kinetics.deployer;

import java.util.List;
import java.util.function.Predicate;

import org.jspecify.annotations.Nullable;

import com.mojang.serialization.MapCodec;
import com.simibubi.create.AllBlockEntityTypes;
import com.simibubi.create.AllBlocks;
import com.simibubi.create.AllItems;
import com.simibubi.create.AllShapes;
import com.simibubi.create.content.kinetics.base.DirectionalAxisKineticBlock;
import com.simibubi.create.content.processing.AssemblyOperatorUseContext;
import com.simibubi.create.foundation.block.IBE;
import com.simibubi.create.foundation.placement.IPlacementHelper;
import com.simibubi.create.foundation.placement.PlacementHelpers;
import com.simibubi.create.foundation.placement.PlacementOffset;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityTicker;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.material.PushReaction;
import net.minecraft.world.level.pathfinder.PathComputationType;
import net.minecraft.world.level.redstone.Orientation;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;

/**
 * Port of Create's DeployerBlock.
 * <p>
 * 26.1.2 / port changes: {@code onRemove} is gone, so discarding the fake player (dropping its inventory) happens in
 * {@link DeployerBlockEntity#preRemoveSideEffects}; {@code neighborChanged} has no neighbour position (not needed:
 * it only re-reads redstone); {@code useItemOn} returns {@code InteractionResult} ({@code TRY_WITH_EMPTY_HAND} for
 * Create's {@code PASS_TO_DEFAULT_BLOCK_INTERACTION}); the port's {@code IBE} has no {@code withBlockEntityDo}.
 * The block entity ticks on both sides ({@link #getTicker}) for the renderer's animation. Contraption movement /
 * interaction behaviours are not ported.
 */
public class DeployerBlock extends DirectionalAxisKineticBlock implements IBE<DeployerBlockEntity> {

	public static final MapCodec<DeployerBlock> CODEC = simpleCodec(DeployerBlock::new);

	private static final int placementHelperId = PlacementHelpers.register(new PlacementHelper());

	public DeployerBlock(Properties properties) {
		super(properties);
	}

	@Override
	protected MapCodec<? extends DeployerBlock> codec() {
		return CODEC;
	}

	@Override
	public PushReaction getPistonPushReaction(BlockState state) {
		return PushReaction.NORMAL;
	}

	@Override
	protected VoxelShape getShape(BlockState state, BlockGetter worldIn, BlockPos pos, CollisionContext context) {
		return AllShapes.DEPLOYER_INTERACTION.get(state.getValue(FACING));
	}

	@Override
	protected VoxelShape getCollisionShape(BlockState state, BlockGetter worldIn, BlockPos pos,
		CollisionContext context) {
		return AllShapes.CASING_12PX.get(state.getValue(FACING));
	}

	@Override
	public InteractionResult onWrenched(BlockState state, UseOnContext context) {
		Vec3 normal = Vec3.atLowerCornerOf(state.getValue(FACING)
			.getUnitVec3i());
		Vec3 location = context.getClickLocation()
			.subtract(Vec3.atCenterOf(context.getClickedPos())
				.subtract(normal.scale(.5)))
			.multiply(normal);
		if (location.length() > .75f) {
			if (!context.getLevel()
				.isClientSide()) {
				DeployerBlockEntity be = getBlockEntity(context.getLevel(), context.getClickedPos());
				if (be != null)
					be.changeMode();
			}
			return InteractionResult.SUCCESS;
		}
		return super.onWrenched(state, context);
	}

	@Override
	public void setPlacedBy(Level worldIn, BlockPos pos, BlockState state, @Nullable LivingEntity placer,
		ItemStack stack) {
		super.setPlacedBy(worldIn, pos, state, placer, stack);
		if (placer instanceof ServerPlayer) {
			DeployerBlockEntity be = getBlockEntity(worldIn, pos);
			if (be != null)
				be.owner = placer.getUUID();
		}
	}

	@Override
	protected InteractionResult useItemOn(ItemStack stack, BlockState state, Level level, BlockPos pos, Player player,
		InteractionHand hand, BlockHitResult hitResult) {
		ItemStack heldByPlayer = stack.copy();

		IPlacementHelper placementHelper = PlacementHelpers.get(placementHelperId);
		if (!player.isShiftKeyDown() && player.mayBuild()) {
			if (placementHelper.matchesItem(heldByPlayer) && placementHelper.getOffset(player, level, state, pos,
					hitResult)
				.placeInWorld(level, (BlockItem) heldByPlayer.getItem(), player, hand, hitResult)
				.consumesAction())
				return InteractionResult.SUCCESS;
		}

		if (heldByPlayer.is(AllItems.WRENCH.get()))
			return InteractionResult.TRY_WITH_EMPTY_HAND;

		Vec3 normal = Vec3.atLowerCornerOf(state.getValue(FACING)
			.getUnitVec3i());
		Vec3 location = hitResult.getLocation()
			.subtract(Vec3.atCenterOf(pos)
				.subtract(normal.scale(.5)))
			.multiply(normal);
		if (location.length() < .75f)
			return InteractionResult.TRY_WITH_EMPTY_HAND;
		if (level.isClientSide())
			return InteractionResult.SUCCESS;

		DeployerBlockEntity be = getBlockEntity(level, pos);
		if (be != null && be.player != null) {
			ItemStack heldByDeployer = be.player.getMainHandItem()
				.copy();
			if (!(heldByDeployer.isEmpty() && heldByPlayer.isEmpty())) {
				player.setItemInHand(hand, heldByDeployer);
				be.player.setItemInHand(InteractionHand.MAIN_HAND, heldByPlayer);
				be.notifyUpdate();
			}
		}

		return InteractionResult.SUCCESS;
	}

	/** Create ticks block entities on both sides; the port's IBE ticker is server only. The client tick runs the
	 * timer the pole / hand animation reads (D2). */
	@Override
	public <S extends BlockEntity> @Nullable BlockEntityTicker<S> getTicker(Level level, BlockState state,
		BlockEntityType<S> type) {
		return (l, p, s, be) -> {
			if (be instanceof DeployerBlockEntity deployer)
				deployer.tick();
		};
	}

	@Override
	public Class<DeployerBlockEntity> getBlockEntityClass() {
		return DeployerBlockEntity.class;
	}

	@Override
	public BlockEntityType<? extends DeployerBlockEntity> getBlockEntityType() {
		return AllBlockEntityTypes.DEPLOYER.get();
	}

	@Override
	protected void onPlace(BlockState state, Level world, BlockPos pos, BlockState oldState, boolean movedByPiston) {
		super.onPlace(state, world, pos, oldState, movedByPiston);
		DeployerBlockEntity be = getBlockEntity(world, pos);
		if (be != null)
			be.redstoneUpdate();
	}

	@Override
	protected void neighborChanged(BlockState state, Level world, BlockPos pos, Block block,
		@Nullable Orientation orientation, boolean isMoving) {
		DeployerBlockEntity be = getBlockEntity(world, pos);
		if (be != null)
			be.redstoneUpdate();
	}

	@Override
	protected boolean isPathfindable(BlockState state, PathComputationType pathComputationType) {
		return false;
	}

	@Override
	protected Direction getFacingForPlacement(BlockPlaceContext context) {
		if (context instanceof AssemblyOperatorUseContext)
			return Direction.DOWN;
		else
			return super.getFacingForPlacement(context);
	}

	private static class PlacementHelper implements IPlacementHelper {

		@Override
		public Predicate<ItemStack> getItemPredicate() {
			return stack -> stack.is(AllItems.DEPLOYER.get());
		}

		@Override
		public Predicate<BlockState> getStatePredicate() {
			return state -> state.is(AllBlocks.DEPLOYER.get());
		}

		@Override
		public PlacementOffset getOffset(Player player, Level world, BlockState state, BlockPos pos,
			BlockHitResult ray) {
			List<Direction> directions = IPlacementHelper.orderedByDistanceExceptAxis(pos, ray.getLocation(),
				state.getValue(FACING)
					.getAxis(),
				dir -> world.getBlockState(pos.relative(dir))
					.canBeReplaced());

			if (directions.isEmpty())
				return PlacementOffset.fail();
			else {
				return PlacementOffset.success(pos.relative(directions.get(0)),
					s -> s.setValue(FACING, state.getValue(FACING))
						.setValue(AXIS_ALONG_FIRST_COORDINATE, state.getValue(AXIS_ALONG_FIRST_COORDINATE)));
			}
		}
	}

}
