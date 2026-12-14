package com.simibubi.create.content.kinetics.mechanicalArm;

import org.jspecify.annotations.Nullable;

import com.simibubi.create.AllBlockEntityTypes;
import com.simibubi.create.AllItems;
import com.simibubi.create.AllShapes;
import com.simibubi.create.content.kinetics.base.KineticBlock;
import com.simibubi.create.content.kinetics.mechanicalArm.ArmBlockEntity.Phase;
import com.simibubi.create.content.kinetics.simpleRelays.ICogWheel;
import com.simibubi.create.foundation.block.IBE;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.Direction.Axis;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition.Builder;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.level.redstone.Orientation;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;

/**
 * Port of Create's ArmBlock (mechanical arm). 26.1.2 / port changes: the port's {@link IBE} has no
 * {@code withBlockEntityDo} / {@code onBlockEntityUseItemOn}, so they are inlined; {@code onPlace} /
 * {@code neighborChanged} / {@code getShape} / {@code useItemOn} are protected with 26.1.2's signatures
 * ({@code neighborChanged} takes an {@code Orientation}, no neighbour position).
 */
public class ArmBlock extends KineticBlock implements IBE<ArmBlockEntity>, ICogWheel {

	public static final BooleanProperty CEILING = BooleanProperty.create("ceiling");

	public ArmBlock(Properties properties) {
		super(properties);
		registerDefaultState(defaultBlockState().setValue(CEILING, false));
	}

	@Override
	protected void createBlockStateDefinition(Builder<Block, BlockState> p_206840_1_) {
		super.createBlockStateDefinition(p_206840_1_.add(CEILING));
	}

	@Override
	public BlockState getStateForPlacement(BlockPlaceContext ctx) {
		return defaultBlockState().setValue(CEILING, ctx.getClickedFace() == Direction.DOWN);
	}

	@Override
	protected VoxelShape getShape(BlockState state, BlockGetter p_220053_2_, BlockPos p_220053_3_,
		CollisionContext p_220053_4_) {
		return state.getValue(CEILING) ? AllShapes.MECHANICAL_ARM_CEILING : AllShapes.MECHANICAL_ARM;
	}

	@Override
	protected void onPlace(BlockState state, Level world, BlockPos pos, BlockState oldState, boolean isMoving) {
		super.onPlace(state, world, pos, oldState, isMoving);
		ArmBlockEntity be = getBlockEntity(world, pos);
		if (be != null)
			be.redstoneUpdate();
	}

	@Override
	protected void neighborChanged(BlockState state, Level world, BlockPos pos, Block block,
		@Nullable Orientation orientation, boolean isMoving) {
		ArmBlockEntity be = getBlockEntity(world, pos);
		if (be != null)
			be.redstoneUpdate();
	}

	@Override
	public Axis getRotationAxis(BlockState state) {
		return Axis.Y;
	}

	@Override
	public Class<ArmBlockEntity> getBlockEntityClass() {
		return ArmBlockEntity.class;
	}

	@Override
	public BlockEntityType<? extends ArmBlockEntity> getBlockEntityType() {
		return AllBlockEntityTypes.MECHANICAL_ARM.get();
	}

	@Override
	protected InteractionResult useItemOn(ItemStack stack, BlockState state, Level level, BlockPos pos, Player player, InteractionHand hand, BlockHitResult hitResult) {
		ArmBlockEntity arm = getBlockEntity(level, pos);
		if (arm == null)
			return InteractionResult.TRY_WITH_EMPTY_HAND;

		if (stack.is(AllItems.GOGGLES.get()) && !arm.goggles) {
			arm.goggles = true;
			arm.notifyUpdate();
			return InteractionResult.SUCCESS;
		}

		if (arm.heldItem.isEmpty())
			return InteractionResult.TRY_WITH_EMPTY_HAND;
		if (level.isClientSide())
			return InteractionResult.SUCCESS;
		player.getInventory().placeItemBackInInventory(arm.heldItem);
		arm.heldItem = ItemStack.EMPTY;
		arm.phase = Phase.SEARCH_INPUTS;
		arm.setChanged();
		arm.sendData();
		return InteractionResult.SUCCESS;
	}

}
