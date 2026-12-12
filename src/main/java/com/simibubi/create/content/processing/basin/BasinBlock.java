package com.simibubi.create.content.processing.basin;

import org.jspecify.annotations.Nullable;

import com.simibubi.create.AllBlockEntityTypes;
import com.simibubi.create.AllShapes;
import com.simibubi.create.content.equipment.wrench.IWrenchable;
import com.simibubi.create.content.kinetics.belt.BeltBlockEntity;
import com.simibubi.create.content.kinetics.belt.behaviour.DirectBeltInputBehaviour;
import com.simibubi.create.content.logistics.funnel.AbstractFunnelBlock;
import com.simibubi.create.foundation.block.IBE;
import com.simibubi.create.foundation.blockEntity.behaviour.BlockEntityBehaviour;
import com.simibubi.create.foundation.fluid.FluidHelper;
import com.simibubi.create.foundation.item.ItemHelper;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityTicker;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition.Builder;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.EnumProperty;
import net.minecraft.world.level.pathfinder.PathComputationType;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.EntityCollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;
import net.neoforged.neoforge.capabilities.Capabilities;
import net.neoforged.neoforge.transfer.ResourceHandler;
import net.neoforged.neoforge.transfer.fluid.FluidResource;
import net.neoforged.neoforge.transfer.fluid.FluidUtil;
import net.neoforged.neoforge.transfer.item.ItemUtil;
import net.neoforged.neoforge.transfer.transaction.Transaction;

/**
 * Port of Create's BasinBlock (phase L2a: the basin itself).
 * <p>
 * {@code FACING} is the side the basin spouts its outputs to ({@code DOWN} = into its own output buffer).
 * <p>
 * Port changes for 26.1.2: {@code useItemOn} / {@code useWithoutItem} return {@code InteractionResult} (the empty-hand
 * pick-up moved to {@code useWithoutItem}); {@code updateEntityMovementAfterFallOn}; the analog output takes a
 * direction; items and fluids go through the transfer API (bucket and item interaction through
 * {@link FluidHelper} and {@code FluidUtil.interactWithFluidHandler}).
 * <p>
 * Not ported yet (later L2 steps / other features): the operator
 * check in {@code canSurvive} ({@code BasinOperatingBlockEntity}), the movement behaviour (contraptions), and
 * Create's {@code GenericItemFilling} (filling held items goes through NeoForge's fluid item handling instead).
 */
public class BasinBlock extends Block implements IBE<BasinBlockEntity>, IWrenchable {

	public static final EnumProperty<Direction> FACING = BlockStateProperties.FACING_HOPPER;

	public BasinBlock(Properties properties) {
		super(properties);
		registerDefaultState(defaultBlockState().setValue(FACING, Direction.DOWN));
	}

	/** Ticks on both sides: the client animates ingredients and outputs (Create's basin ticks everywhere). */
	@Override
	public <S extends BlockEntity> @Nullable BlockEntityTicker<S> getTicker(Level level, BlockState state,
		BlockEntityType<S> type) {
		return (l, p, s, be) -> {
			if (be instanceof BasinBlockEntity basin)
				basin.tick();
		};
	}

	@Override
	protected void createBlockStateDefinition(Builder<Block, BlockState> builder) {
		super.createBlockStateDefinition(builder.add(FACING));
	}

	public static boolean isBasin(LevelReader world, BlockPos pos) {
		return world.getBlockEntity(pos) instanceof BasinBlockEntity;
	}

	@Override
	public InteractionResult onWrenched(BlockState state, UseOnContext context) {
		if (!context.getLevel()
			.isClientSide()) {
			BasinBlockEntity be = getBlockEntity(context.getLevel(), context.getClickedPos());
			if (be != null)
				be.onWrenched(context.getClickedFace());
		}
		return InteractionResult.SUCCESS;
	}

	@Override
	protected InteractionResult useItemOn(ItemStack stack, BlockState state, Level level, BlockPos pos, Player player,
		InteractionHand hand, BlockHitResult hitResult) {
		BasinBlockEntity be = getBlockEntity(level, pos);
		if (be == null || stack.isEmpty())
			return InteractionResult.TRY_WITH_EMPTY_HAND;

		// Create answers on both sides: any fluid container is consumed by the basin, so the client never goes on to
		// the item's own use (a bucket placing its fluid in the world). The work itself is done on the server.
		boolean fluidContainer = FluidHelper.isFluidContainer(stack);
		if (level.isClientSide()) {
			if (fluidContainer)
				return InteractionResult.SUCCESS;
			if (stack.is(Items.SPONGE) && !be.fluidCapabilityIsEmpty())
				return InteractionResult.SUCCESS;
			return InteractionResult.TRY_WITH_EMPTY_HAND;
		}

		if (FluidHelper.tryEmptyItemIntoBE(level, player, hand, stack, be))
			return InteractionResult.SUCCESS_SERVER;
		// Buckets and any other fluid container: fill the item from the basin, or empty it into the basin
		if (FluidUtil.interactWithFluidHandler(player, hand, level, pos, (Direction) null, null))
			return InteractionResult.SUCCESS_SERVER;
		// Create: a fluid container that could not be used here still does nothing else
		if (fluidContainer)
			return InteractionResult.SUCCESS_SERVER;

		if (stack.is(Items.SPONGE)) {
			ResourceHandler<FluidResource> fluids = level.getCapability(Capabilities.Fluid.BLOCK, pos, null);
			if (fluids != null && soakUp(fluids))
				return InteractionResult.SUCCESS_SERVER;
		}
		return InteractionResult.TRY_WITH_EMPTY_HAND;
	}

	/** The sponge: drains every tank. */
	private static boolean soakUp(ResourceHandler<FluidResource> fluids) {
		boolean drained = false;
		try (Transaction transaction = Transaction.openRoot()) {
			for (int tank = 0; tank < fluids.size(); tank++) {
				FluidResource resource = fluids.getResource(tank);
				if (resource.isEmpty())
					continue;
				if (fluids.extract(tank, resource, Integer.MAX_VALUE, transaction) > 0)
					drained = true;
			}
			if (drained)
				transaction.commit();
		}
		return drained;
	}

	@Override
	protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player,
		BlockHitResult hitResult) {
		if (!player.getMainHandItem()
			.isEmpty())
			return InteractionResult.PASS;
		BasinBlockEntity be = getBlockEntity(level, pos);
		if (be == null)
			return InteractionResult.PASS;
		if (level.isClientSide())
			return InteractionResult.SUCCESS;

		boolean success = false;
		for (BasinInventory inv : new BasinInventory[] {be.inputInventory, be.outputInventory}) {
			for (int slot = 0; slot < inv.getSlots(); slot++) {
				ItemStack stackInSlot = inv.getStackInSlot(slot);
				if (stackInSlot.isEmpty())
					continue;
				player.getInventory()
					.placeItemBackInInventory(stackInSlot);
				inv.setStackInSlot(slot, ItemStack.EMPTY);
				success = true;
			}
		}
		if (success)
			level.playSound(null, pos, SoundEvents.ITEM_PICKUP, SoundSource.PLAYERS, .2f,
				1f + level.getRandom()
					.nextFloat());
		be.onEmptied();
		return InteractionResult.SUCCESS_SERVER;
	}

	@Override
	public void updateEntityMovementAfterFallOn(BlockGetter level, Entity entity) {
		super.updateEntityMovementAfterFallOn(level, entity);
		if (!level.getBlockState(entity.blockPosition())
			.is(this))
			return;
		if (!(entity instanceof ItemEntity itemEntity))
			return;
		if (!entity.isAlive())
			return;
		BasinBlockEntity be = getBlockEntity(level, entity.blockPosition());
		if (be == null)
			return;
		ItemStack remainder = ItemUtil.insertItemReturnRemaining(be.inputInventory, itemEntity.getItem()
			.copy(), false, null);
		if (remainder.isEmpty()) {
			itemEntity.discard();
			return;
		}
		itemEntity.setItem(remainder);
	}

	@Override
	protected VoxelShape getInteractionShape(BlockState state, BlockGetter level, BlockPos pos) {
		return AllShapes.BASIN_RAYTRACE_SHAPE;
	}

	@Override
	protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
		return AllShapes.BASIN_BLOCK_SHAPE;
	}

	@Override
	protected VoxelShape getCollisionShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext ctx) {
		if (ctx instanceof EntityCollisionContext && ((EntityCollisionContext) ctx).getEntity() instanceof ItemEntity)
			return AllShapes.BASIN_COLLISION_SHAPE;
		return getShape(state, level, pos, ctx);
	}

	@Override
	protected boolean hasAnalogOutputSignal(BlockState state) {
		return true;
	}

	@Override
	protected int getAnalogOutputSignal(BlockState state, Level level, BlockPos pos, Direction direction) {
		BasinBlockEntity be = getBlockEntity(level, pos);
		return be == null ? 0 : ItemHelper.calcRedstoneFromInventory(be.getInputInventory());
	}

	@Override
	public Class<BasinBlockEntity> getBlockEntityClass() {
		return BasinBlockEntity.class;
	}

	@Override
	public BlockEntityType<? extends BasinBlockEntity> getBlockEntityType() {
		return AllBlockEntityTypes.BASIN.get();
	}

	/** Whether the basin may spout towards {@code direction}: free space there and a belt (or similar) below it. */
	public static boolean canOutputTo(BlockGetter world, BlockPos basinPos, Direction direction) {
		BlockPos neighbour = basinPos.relative(direction);
		BlockPos output = neighbour.below();
		BlockState blockState = world.getBlockState(neighbour);

		if (AbstractFunnelBlock.isFunnel(blockState)) {
			if (AbstractFunnelBlock.getFunnelFacing(blockState) == direction)
				return false;
		} else if (!blockState.getCollisionShape(world, neighbour)
			.isEmpty()) {
			return false;
		} else {
			BlockEntity blockEntity = world.getBlockEntity(output);
			if (blockEntity instanceof BeltBlockEntity belt)
				return belt.getSpeed() == 0 || belt.getMovementFacing() != direction.getOpposite();
		}

		DirectBeltInputBehaviour directBeltInputBehaviour =
			BlockEntityBehaviour.get(world, output, DirectBeltInputBehaviour.TYPE);
		if (directBeltInputBehaviour != null)
			return directBeltInputBehaviour.canInsertFromSide(direction);
		return false;
	}

	@Override
	protected boolean isPathfindable(BlockState state, PathComputationType pathComputationType) {
		return false;
	}

}
