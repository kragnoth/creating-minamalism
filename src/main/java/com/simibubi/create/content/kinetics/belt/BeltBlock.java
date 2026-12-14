package com.simibubi.create.content.kinetics.belt;

import java.util.ArrayList;
import java.util.List;

import org.apache.commons.lang3.mutable.MutableBoolean;
import org.jspecify.annotations.Nullable;

import com.simibubi.create.AllBlockEntityTypes;
import com.simibubi.create.AllBlocks;
import com.simibubi.create.AllItems;
import com.simibubi.create.api.contraption.transformable.TransformableBlock;
import com.simibubi.create.content.contraptions.StructureTransform;
import com.simibubi.create.content.fluids.transfer.GenericItemEmptying;
import com.simibubi.create.content.kinetics.base.HorizontalKineticBlock;
import com.simibubi.create.content.kinetics.base.KineticBlockEntity;
import com.simibubi.create.content.kinetics.belt.BeltBlockEntity.CasingType;
import com.simibubi.create.content.kinetics.belt.behaviour.TransportedItemStackHandlerBehaviour.TransportedResult;
import com.simibubi.create.content.kinetics.belt.transport.BeltMovementHandler.TransportedEntityInfo;
import com.simibubi.create.content.logistics.funnel.AbstractFunnelBlock;
import com.simibubi.create.foundation.block.IBE;
import com.simibubi.create.foundation.utility.Iterate;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.Direction.Axis;
import net.minecraft.core.Direction.AxisDirection;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.RandomSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.InsideBlockEffectApplier;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.DyeColor;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelAccessor;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.ScheduledTickAccess;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.LevelEvent;
import net.minecraft.world.level.block.Rotation;
import net.minecraft.world.level.block.SimpleWaterloggedBlock;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition.Builder;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.level.block.state.properties.EnumProperty;
import net.minecraft.world.level.levelgen.DebugLevelSource;
import net.minecraft.world.level.material.FluidState;
import net.minecraft.world.level.material.Fluids;
import net.minecraft.world.level.pathfinder.PathComputationType;
import net.minecraft.world.level.storage.loot.LootParams;
import net.minecraft.world.level.storage.loot.parameters.LootContextParams;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.EntityCollisionContext;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;
import net.neoforged.neoforge.capabilities.Capabilities;
import net.neoforged.neoforge.common.Tags;
import net.neoforged.neoforge.transfer.ResourceHandler;
import net.neoforged.neoforge.transfer.item.ItemResource;
import net.neoforged.neoforge.transfer.item.ItemUtil;

/**
 * Port of Create's BeltBlock: a chain of segments between two shafts, built by the belt connector.
 * Each segment knows its part (start / middle / end / pulley) and slope; the chain is walked with
 * {@link #nextSegmentPosition} and initialised by its block entities ({@link #initBelt}). Breaking any segment
 * removes the whole chain, leaving the pulley shafts behind.
 * <p>
 * 26.1.2 / port changes: {@code onRemove} is {@code affectNeighborsAfterRemoval} (only called when the block
 * actually changed); waterlogging uses vanilla's {@link SimpleWaterloggedBlock}; the casing=false model is Create's
 * empty particle model (the belt is drawn by its renderer).
 * <p>
 * Andesite casing (static block-state models, covers drawn by the renderer) and the wrench / connector slicer are
 * in; brass casing waits for brass. Not yet: packages, tunnels.
 * Washing dye off accepts any item that empties water (Create's GenericItemEmptying check). Ticks on both sides, as in
 * Create, so riding players are moved client-side and items move smoothly.
 */
public class BeltBlock extends HorizontalKineticBlock implements IBE<BeltBlockEntity>, SimpleWaterloggedBlock,
	TransformableBlock {

	public static final EnumProperty<BeltSlope> SLOPE = EnumProperty.create("slope", BeltSlope.class);
	public static final EnumProperty<BeltPart> PART = EnumProperty.create("part", BeltPart.class);
	public static final BooleanProperty CASING = BooleanProperty.create("casing");
	public static final BooleanProperty WATERLOGGED = BlockStateProperties.WATERLOGGED;

	public BeltBlock(Properties properties) {
		super(properties);
		registerDefaultState(defaultBlockState().setValue(SLOPE, BeltSlope.HORIZONTAL)
			.setValue(PART, BeltPart.START)
			.setValue(CASING, false)
			.setValue(WATERLOGGED, false));
	}

	@Override
	protected boolean areStatesKineticallyEquivalent(BlockState oldState, BlockState newState) {
		return super.areStatesKineticallyEquivalent(oldState, newState)
			&& oldState.getValue(PART) == newState.getValue(PART);
	}

	@Override
	public boolean hasShaftTowards(LevelReader world, BlockPos pos, BlockState state, Direction face) {
		if (face.getAxis() != getRotationAxis(state))
			return false;
		BeltBlockEntity be = getBlockEntity(world, pos);
		return be != null && be.hasPulley();
	}

	@Override
	public Axis getRotationAxis(BlockState state) {
		if (state.getValue(SLOPE) == BeltSlope.SIDEWAYS)
			return Axis.Y;
		return state.getValue(HORIZONTAL_FACING)
			.getClockWise()
			.getAxis();
	}

	@Override
	public ItemStack getCloneItemStack(LevelReader level, BlockPos pos, BlockState state,
		boolean includeData, Player player) {
		return AllItems.BELT_CONNECTOR.toStack();
	}

	@Override
	protected List<ItemStack> getDrops(BlockState state, LootParams.Builder builder) {
		List<ItemStack> drops = new ArrayList<>(super.getDrops(state, builder));
		if (builder.getOptionalParameter(LootContextParams.BLOCK_ENTITY) instanceof BeltBlockEntity belt
			&& belt.hasPulley())
			drops.addAll(AllBlocks.SHAFT.get()
				.defaultBlockState()
				.getDrops(builder));
		return drops;
	}

	@Override
	protected void spawnAfterBreak(BlockState state, ServerLevel worldIn, BlockPos pos, ItemStack tool,
		boolean dropExperience) {
		BeltBlockEntity controllerBE = BeltHelper.getControllerBE(worldIn, pos);
		if (controllerBE != null && controllerBE.getInventory() != null)
			controllerBE.getInventory()
				.ejectAll();
	}

	@Override
	public void updateEntityMovementAfterFallOn(BlockGetter worldIn, Entity entityIn) {
		super.updateEntityMovementAfterFallOn(worldIn, entityIn);
		BlockPos entityPosition = entityIn.blockPosition();
		BlockPos beltPos = null;

		if (worldIn.getBlockState(entityPosition)
			.is(this))
			beltPos = entityPosition;
		else if (worldIn.getBlockState(entityPosition.below())
			.is(this))
			beltPos = entityPosition.below();
		if (beltPos == null)
			return;
		if (!(worldIn instanceof Level level))
			return;

		onEntityInside(worldIn.getBlockState(beltPos), level, beltPos, entityIn);
	}

	@Override
	protected void entityInside(BlockState state, Level worldIn, BlockPos pos, Entity entityIn,
		InsideBlockEffectApplier effectApplier, boolean isPrecise) {
		onEntityInside(state, worldIn, pos, entityIn);
	}

	private void onEntityInside(BlockState state, Level worldIn, BlockPos pos, Entity entityIn) {
		if (!canTransportObjects(state))
			return;
		if (entityIn instanceof Player player) {
			if (player.isShiftKeyDown())
				return;
			if (player.getAbilities().flying)
				return;
		}

		BeltBlockEntity belt = BeltHelper.getSegmentBE(worldIn, pos);
		if (belt == null)
			return;
		if (entityIn instanceof ItemEntity itemEntity && entityIn.isAlive()) {
			ItemStack asItem = itemEntity.getItem();
			if (asItem.isEmpty() || worldIn.isClientSide())
				return;
			if (entityIn.getDeltaMovement().y > 0)
				return;
			ResourceHandler<ItemResource> handler =
				worldIn.getCapability(Capabilities.Item.BLOCK, pos, state, belt, null);
			if (handler == null)
				return;
			ItemStack remainder = ItemUtil.insertItemReturnRemaining(handler, asItem.copy(), false, null);
			if (remainder.isEmpty())
				entityIn.discard();
			else if (remainder.getCount() != asItem.getCount())
				itemEntity.setItem(remainder);
			return;
		}

		BeltBlockEntity controller = BeltHelper.getControllerBE(worldIn, pos);
		if (controller == null || controller.passengers == null)
			return;
		if (controller.passengers.containsKey(entityIn)) {
			TransportedEntityInfo info = controller.passengers.get(entityIn);
			if (info.getTicksSinceLastCollision() != 0 || pos.equals(entityIn.blockPosition()))
				info.refresh(pos, state);
		} else {
			controller.passengers.put(entityIn, new TransportedEntityInfo(pos, state));
			entityIn.setOnGround(true);
		}
	}

	public static boolean canTransportObjects(BlockState state) {
		if (!state.is(AllBlocks.BELT.get()))
			return false;
		BeltSlope slope = state.getValue(SLOPE);
		return slope != BeltSlope.VERTICAL && slope != BeltSlope.SIDEWAYS;
	}

	@Override
	protected InteractionResult useItemOn(ItemStack stack, BlockState state, Level level, BlockPos pos, Player player,
		InteractionHand hand, BlockHitResult hitResult) {
		if (player.isShiftKeyDown() || !player.mayBuild())
			return InteractionResult.TRY_WITH_EMPTY_HAND;

		boolean isDye = stack.is(Tags.Items.DYES);
		boolean hasWater = GenericItemEmptying.emptyItem(level, stack, true)
			.getFirst()
			.getFluid()
			.isSame(Fluids.WATER);
		if (isDye || hasWater) {
			BeltBlockEntity be = getBlockEntity(level, pos);
			DyeColor dye = isDye ? DyeColor.getColor(stack) : null;
			return be != null && be.applyColor(dye) ? InteractionResult.SUCCESS : InteractionResult.TRY_WITH_EMPTY_HAND;
		}

		if (stack.is(AllItems.BELT_CONNECTOR.get()))
			return BeltSlicer.useConnector(state, level, pos, player, hand, hitResult);

		if (stack.is(AllItems.ANDESITE_CASING.get())) {
			BeltBlockEntity be = getBlockEntity(level, pos);
			if (be == null)
				return InteractionResult.TRY_WITH_EMPTY_HAND;
			be.setCasingType(CasingType.ANDESITE);
			updateCoverProperty(level, pos, level.getBlockState(pos));

			SoundType soundType = AllBlocks.ANDESITE_CASING.get()
				.defaultBlockState()
				.getSoundType(level, pos, player);
			level.playSound(null, pos, soundType.getPlaceSound(), SoundSource.BLOCKS,
				(soundType.getVolume() + 1.0F) / 2.0F, soundType.getPitch() * 0.8F);
			return InteractionResult.SUCCESS;
		}

		if (stack.is(AllItems.SHAFT.get())) {
			if (state.getValue(PART) != BeltPart.MIDDLE)
				return InteractionResult.TRY_WITH_EMPTY_HAND;
			if (level.isClientSide())
				return InteractionResult.SUCCESS;
			if (!player.isCreative())
				stack.shrink(1);
			KineticBlockEntity.switchToBlockState(level, pos, state.setValue(PART, BeltPart.PULLEY));
			return InteractionResult.SUCCESS;
		}

		return InteractionResult.TRY_WITH_EMPTY_HAND;
	}

	/** Empty main hand: take the items on this segment (Create's isHand branch of {@code useItemOn}). */
	@Override
	protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player,
		BlockHitResult hitResult) {
		if (player.isShiftKeyDown() || !player.mayBuild())
			return InteractionResult.PASS;
		BeltBlockEntity belt = BeltHelper.getSegmentBE(level, pos);
		if (belt == null)
			return InteractionResult.PASS;
		BeltBlockEntity controllerBelt = belt.getControllerBE();
		if (controllerBelt == null || controllerBelt.getInventory() == null)
			return InteractionResult.PASS;
		if (level.isClientSide())
			return InteractionResult.SUCCESS;
		MutableBoolean success = new MutableBoolean(false);
		controllerBelt.getInventory()
			.applyToEachWithin(belt.index + .5f, .55f, (transportedItemStack) -> {
				player.getInventory()
					.placeItemBackInInventory(transportedItemStack.stack);
				success.setTrue();
				return TransportedResult.removeItem();
			});
		if (success.isTrue())
			level.playSound(null, pos, SoundEvents.ITEM_PICKUP, SoundSource.PLAYERS, .2f, 1f + level.getRandom()
				.nextFloat());
		return InteractionResult.SUCCESS;
	}

	@Override
	public InteractionResult onWrenched(BlockState state, UseOnContext context) {
		Level world = context.getLevel();
		Player player = context.getPlayer();
		BlockPos pos = context.getClickedPos();

		// Create routes the wrench through BeltBlock.useItemOn first (slicer), then the wrench's own use
		if (player != null && !player.isShiftKeyDown() && player.mayBuild()) {
			BlockHitResult hit = new BlockHitResult(context.getClickLocation(), context.getClickedFace(), pos,
				context.isInside());
			InteractionResult sliced = BeltSlicer.useWrench(state, world, pos, player, context.getHand(), hit);
			if (sliced != InteractionResult.TRY_WITH_EMPTY_HAND)
				return sliced;
		}

		if (state.getValue(CASING)) {
			if (world.isClientSide())
				return InteractionResult.SUCCESS;
			BeltBlockEntity be = getBlockEntity(world, pos);
			if (be != null)
				be.setCasingType(CasingType.NONE);
			return InteractionResult.SUCCESS;
		}

		if (state.getValue(PART) == BeltPart.PULLEY) {
			if (world.isClientSide())
				return InteractionResult.SUCCESS;
			KineticBlockEntity.switchToBlockState(world, pos, state.setValue(PART, BeltPart.MIDDLE));
			if (player != null && !player.isCreative())
				player.getInventory()
					.placeItemBackInInventory(AllItems.SHAFT.toStack());
			return InteractionResult.SUCCESS;
		}

		return InteractionResult.PASS;
	}

	@Override
	protected void createBlockStateDefinition(Builder<Block, BlockState> builder) {
		builder.add(SLOPE, PART, CASING, WATERLOGGED);
		super.createBlockStateDefinition(builder);
	}

	@Override
	protected VoxelShape getShape(BlockState state, BlockGetter worldIn, BlockPos pos, CollisionContext context) {
		return BeltShapes.getShape(state);
	}

	/** Riding entities get the belt's full shape; others the collision variant (Create's behaviour). */
	@Override
	protected VoxelShape getCollisionShape(BlockState state, BlockGetter worldIn, BlockPos pos,
		CollisionContext context) {
		if (state.getBlock() != this)
			return Shapes.empty();

		VoxelShape shape = BeltShapes.getShape(state);
		if (!(context instanceof EntityCollisionContext entityContext))
			return shape;
		Entity entity = entityContext.getEntity();
		if (entity == null)
			return shape;
		BeltBlockEntity be = getBlockEntity(worldIn, pos);
		if (be == null)
			return shape;
		BeltBlockEntity controller = be.getControllerBE();
		if (controller == null)
			return shape;
		if (controller.passengers == null || !controller.passengers.containsKey(entity))
			return BeltShapes.getCollisionShape(state);
		return shape;
	}

	public static void initBelt(Level world, BlockPos pos) {
		if (world.isClientSide())
			return;
		if (world instanceof ServerLevel serverLevel && serverLevel.getChunkSource()
			.getGenerator() instanceof DebugLevelSource)
			return;

		BlockState state = world.getBlockState(pos);
		if (!state.is(AllBlocks.BELT.get()))
			return;
		// Find controller
		int limit = 1000;
		BlockPos currentPos = pos;
		while (limit-- > 0) {
			BlockState currentState = world.getBlockState(currentPos);
			if (!currentState.is(AllBlocks.BELT.get())) {
				world.destroyBlock(pos, true);
				return;
			}
			BlockPos nextSegmentPosition = nextSegmentPosition(currentState, currentPos, false);
			if (nextSegmentPosition == null)
				break;
			if (!world.isLoaded(nextSegmentPosition))
				return;
			currentPos = nextSegmentPosition;
		}

		// Init belts
		int index = 0;
		List<BlockPos> beltChain = getBeltChain(world, currentPos);
		if (beltChain.size() < 2) {
			world.destroyBlock(currentPos, true);
			return;
		}

		for (BlockPos beltPos : beltChain) {
			BlockState currentState = world.getBlockState(beltPos);
			if (world.getBlockEntity(beltPos) instanceof BeltBlockEntity be && currentState.is(AllBlocks.BELT.get())) {
				be.setController(currentPos);
				be.beltLength = beltChain.size();
				be.index = index;
				be.attachKinetics();
				be.setChanged();
				be.sendData();

				if (be.isController() && !canTransportObjects(currentState) && be.getInventory() != null)
					be.getInventory()
						.ejectAll();
			} else {
				world.destroyBlock(currentPos, true);
				return;
			}
			index++;
		}
	}

	@Override
	protected void affectNeighborsAfterRemoval(BlockState state, ServerLevel world, BlockPos pos,
		boolean movedByPiston) {
		super.affectNeighborsAfterRemoval(state, world, pos, movedByPiston);
		if (movedByPiston)
			return;

		// Destroy chain
		for (boolean forward : Iterate.trueAndFalse) {
			BlockPos currentPos = nextSegmentPosition(state, pos, forward);
			if (currentPos == null)
				continue;
			BlockState currentState = world.getBlockState(currentPos);
			if (!currentState.is(AllBlocks.BELT.get()))
				continue;

			boolean hasPulley = false;
			if (world.getBlockEntity(currentPos) instanceof BeltBlockEntity belt) {
				if (belt.isController() && belt.getInventory() != null)
					belt.getInventory()
						.ejectAll();
				hasPulley = belt.hasPulley();
			}

			world.removeBlockEntity(currentPos);
			BlockState shaftState = AllBlocks.SHAFT.get()
				.defaultBlockState()
				.setValue(BlockStateProperties.AXIS, getRotationAxis(currentState));
			BlockState replacement = hasPulley ? shaftState : Blocks.AIR.defaultBlockState();
			if (currentState.getValue(WATERLOGGED)) {
				if (replacement.hasProperty(WATERLOGGED))
					replacement = replacement.setValue(WATERLOGGED, true);
				else if (replacement.isAir())
					replacement = Blocks.WATER.defaultBlockState();
			}
			world.setBlock(currentPos, replacement, Block.UPDATE_ALL);
			world.levelEvent(LevelEvent.PARTICLES_DESTROY_BLOCK, currentPos, Block.getId(currentState));
		}
	}

	@Override
	protected BlockState updateShape(BlockState state, LevelReader level, ScheduledTickAccess ticks, BlockPos pos,
		Direction direction, BlockPos neighbourPos, BlockState neighbourState, RandomSource random) {
		if (state.getValue(WATERLOGGED))
			ticks.scheduleTick(pos, Fluids.WATER, Fluids.WATER.getTickDelay(level));
		if (direction == Direction.UP && level instanceof Level world)
			updateCoverProperty(world, pos, state);
		return state;
	}

	public void updateCoverProperty(LevelAccessor world, BlockPos pos, BlockState state) {
		if (world.isClientSide())
			return;
		if (state.getValue(CASING) && state.getValue(SLOPE) == BeltSlope.HORIZONTAL) {
			BeltBlockEntity be = getBlockEntity(world, pos);
			if (be != null)
				be.setCovered(isBlockCoveringBelt(world, pos.above()));
		}
	}

	/** Create's rule (tunnels are excluded there too; not ported yet). */
	public static boolean isBlockCoveringBelt(LevelAccessor world, BlockPos pos) {
		BlockState blockState = world.getBlockState(pos);
		VoxelShape collisionShape = blockState.getCollisionShape(world, pos);
		if (collisionShape.isEmpty())
			return false;
		AABB bounds = collisionShape.bounds();
		if (bounds.getXsize() < .5f || bounds.getZsize() < .5f)
			return false;
		if (bounds.minY > 0)
			return false;
		if (blockState.is(AllBlocks.CRUSHING_WHEEL_CONTROLLER.get()))
			return false;
		if (AbstractFunnelBlock.isFunnel(blockState) && AbstractFunnelBlock.getFunnelFacing(blockState) != Direction.UP)
			return false;
		return true;
	}

	@Override
	protected FluidState getFluidState(BlockState state) {
		return state.getValue(WATERLOGGED) ? Fluids.WATER.getSource(false) : super.getFluidState(state);
	}

	/** Create's ProperWaterloggedBlock.withWater: waterlogged when placed into water. */
	public static BlockState withWater(LevelAccessor level, BlockState state, BlockPos pos) {
		return state.setValue(WATERLOGGED, level.getFluidState(pos)
			.is(Fluids.WATER));
	}

	public static List<BlockPos> getBeltChain(LevelAccessor world, BlockPos controllerPos) {
		List<BlockPos> positions = new ArrayList<>();

		BlockState blockState = world.getBlockState(controllerPos);
		if (!blockState.is(AllBlocks.BELT.get()))
			return positions;

		int limit = 1000;
		BlockPos current = controllerPos;
		while (limit-- > 0 && current != null) {
			BlockState state = world.getBlockState(current);
			if (!state.is(AllBlocks.BELT.get()))
				break;
			positions.add(current);
			current = nextSegmentPosition(state, current, true);
		}

		return positions;
	}

	public static @Nullable BlockPos nextSegmentPosition(BlockState state, BlockPos pos, boolean forward) {
		Direction direction = state.getValue(HORIZONTAL_FACING);
		BeltSlope slope = state.getValue(SLOPE);
		BeltPart part = state.getValue(PART);

		int offset = forward ? 1 : -1;

		if (part == BeltPart.END && forward || part == BeltPart.START && !forward)
			return null;
		if (slope == BeltSlope.VERTICAL)
			return pos.above(direction.getAxisDirection() == AxisDirection.POSITIVE ? offset : -offset);
		pos = pos.relative(direction, offset);
		if (slope != BeltSlope.HORIZONTAL && slope != BeltSlope.SIDEWAYS)
			return pos.above(slope == BeltSlope.UPWARD ? offset : -offset);
		return pos;
	}

	@Override
	public Class<BeltBlockEntity> getBlockEntityClass() {
		return BeltBlockEntity.class;
	}

	@Override
	public BlockEntityType<? extends BeltBlockEntity> getBlockEntityType() {
		return AllBlockEntityTypes.BELT.get();
	}

	@Override
	protected BlockState rotate(BlockState state, Rotation rot) {
		BlockState rotate = super.rotate(state, rot);

		if (state.getValue(SLOPE) != BeltSlope.VERTICAL)
			return rotate;
		if (state.getValue(HORIZONTAL_FACING)
			.getAxisDirection() != rotate.getValue(HORIZONTAL_FACING)
			.getAxisDirection()) {
			if (state.getValue(PART) == BeltPart.START)
				return rotate.setValue(PART, BeltPart.END);
			if (state.getValue(PART) == BeltPart.END)
				return rotate.setValue(PART, BeltPart.START);
		}

		return rotate;
	}

	@Override
	protected boolean isPathfindable(BlockState state, PathComputationType pathComputationType) {
		return false;
	}

	@Override
	public BlockState transform(BlockState state, StructureTransform transform) {
		if (transform.mirror != null) {
			state = mirror(state, transform.mirror);
		}

		if (transform.rotationAxis == Direction.Axis.Y) {
			return rotate(state, transform.rotation);
		}
		return transformInner(state, transform);
	}

	protected BlockState transformInner(BlockState state, StructureTransform transform) {
		boolean halfTurn = transform.rotation == Rotation.CLOCKWISE_180;

		Direction initialDirection = state.getValue(HORIZONTAL_FACING);
		boolean diagonal =
			state.getValue(SLOPE) == BeltSlope.DOWNWARD || state.getValue(SLOPE) == BeltSlope.UPWARD;

		if (!diagonal) {
			for (int i = 0; i < transform.rotation.ordinal(); i++) {
				Direction direction = state.getValue(HORIZONTAL_FACING);
				BeltSlope slope = state.getValue(SLOPE);
				boolean vertical = slope == BeltSlope.VERTICAL;
				boolean horizontal = slope == BeltSlope.HORIZONTAL;
				boolean sideways = slope == BeltSlope.SIDEWAYS;

				Direction newDirection = direction.getOpposite();
				BeltSlope newSlope = BeltSlope.VERTICAL;

				if (vertical) {
					if (direction.getAxis() == transform.rotationAxis) {
						newDirection = direction.getCounterClockWise();
						newSlope = BeltSlope.SIDEWAYS;
					} else {
						newSlope = BeltSlope.HORIZONTAL;
						newDirection = direction;
						if (direction.getAxis() == Axis.Z)
							newDirection = direction.getOpposite();
					}
				}

				if (sideways) {
					newDirection = direction;
					if (direction.getAxis() == transform.rotationAxis)
						newSlope = BeltSlope.HORIZONTAL;
					else
						newDirection = direction.getCounterClockWise();
				}

				if (horizontal) {
					newDirection = direction;
					if (direction.getAxis() == transform.rotationAxis)
						newSlope = BeltSlope.SIDEWAYS;
					else if (direction.getAxis() != Axis.Z)
						newDirection = direction.getOpposite();
				}

				state = state.setValue(HORIZONTAL_FACING, newDirection);
				state = state.setValue(SLOPE, newSlope);
			}

		} else if (initialDirection.getAxis() != transform.rotationAxis) {
			for (int i = 0; i < transform.rotation.ordinal(); i++) {
				Direction direction = state.getValue(HORIZONTAL_FACING);
				Direction newDirection = direction.getOpposite();
				BeltSlope slope = state.getValue(SLOPE);
				boolean upward = slope == BeltSlope.UPWARD;
				boolean downward = slope == BeltSlope.DOWNWARD;

				// Rotate diagonal
				if (direction.getAxisDirection() == AxisDirection.POSITIVE ^ downward ^ direction.getAxis() == Axis.Z) {
					state = state.setValue(SLOPE, upward ? BeltSlope.DOWNWARD : BeltSlope.UPWARD);
				} else {
					state = state.setValue(HORIZONTAL_FACING, newDirection);
				}
			}

		} else if (halfTurn) {
			Direction direction = state.getValue(HORIZONTAL_FACING);
			Direction newDirection = direction.getOpposite();
			BeltSlope slope = state.getValue(SLOPE);
			boolean vertical = slope == BeltSlope.VERTICAL;

			if (diagonal) {
				state = state.setValue(SLOPE, slope == BeltSlope.UPWARD ? BeltSlope.DOWNWARD
					: slope == BeltSlope.DOWNWARD ? BeltSlope.UPWARD : slope);
			} else if (vertical) {
				state = state.setValue(HORIZONTAL_FACING, newDirection);
			}
		}

		return state;
	}

}
