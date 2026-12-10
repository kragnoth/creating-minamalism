package com.simibubi.create.content.kinetics.simpleRelays.encased;

import com.mojang.serialization.MapCodec;
import com.simibubi.create.AllBlockEntityTypes;
import com.simibubi.create.AllBlocks;
import com.simibubi.create.content.decoration.encasing.CasingType;
import com.simibubi.create.content.decoration.encasing.Casings;
import com.simibubi.create.content.decoration.encasing.EncasedBlock;
import com.simibubi.create.content.kinetics.base.RotatedPillarKineticBlock;
import com.simibubi.create.content.kinetics.simpleRelays.SimpleKineticBlockEntity;
import com.simibubi.create.foundation.block.IBE;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.Direction.Axis;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.pathfinder.PathComputationType;
import net.minecraft.world.phys.BlockHitResult;

/**
 * Port of Create's EncasedShaftBlock (+ AbstractEncasedShaftBlock) as ONE block for every casing
 * ({@link CasingType#PROPERTY}). Drops / picks as a shaft. Right-click with another casing swaps it; sneak +
 * empty hand removes the casing (Create's sneak-wrench, no wrench ported yet). The shaft inside is drawn by
 * {@link EncasedShaftRenderer}.
 */
public class EncasedShaftBlock extends RotatedPillarKineticBlock implements IBE<SimpleKineticBlockEntity>, EncasedBlock {

	public static final MapCodec<EncasedShaftBlock> CODEC = simpleCodec(EncasedShaftBlock::new);

	public EncasedShaftBlock(Properties properties) {
		super(properties);
		registerDefaultState(defaultBlockState().setValue(CasingType.PROPERTY, CasingType.ANDESITE));
	}

	@Override
	protected MapCodec<? extends EncasedShaftBlock> codec() {
		return CODEC;
	}

	@Override
	protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
		super.createBlockStateDefinition(builder);
		builder.add(CasingType.PROPERTY);
	}

	@Override
	public boolean hasShaftTowards(LevelReader world, BlockPos pos, BlockState state, Direction face) {
		return face.getAxis() == state.getValue(AXIS);
	}

	@Override
	public Axis getRotationAxis(BlockState state) {
		return state.getValue(AXIS);
	}

	@Override
	protected InteractionResult useItemOn(ItemStack stack, BlockState state, Level level, BlockPos pos, Player player,
		InteractionHand hand, BlockHitResult hitResult) {
		InteractionResult swap = Casings.trySwap(state, level, pos, stack);
		if (swap.consumesAction())
			return swap;
		return InteractionResult.TRY_WITH_EMPTY_HAND;
	}

	@Override
	protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player,
		BlockHitResult hitResult) {
		if (!player.isShiftKeyDown() || !player.getMainHandItem()
			.isEmpty())
			return InteractionResult.PASS;
		if (!level.isClientSide())
			unencase(state, level, pos);
		return InteractionResult.SUCCESS;
	}

	@Override
	protected ItemStack getCloneItemStack(LevelReader level, BlockPos pos, BlockState state, boolean includeData) {
		return new ItemStack(AllBlocks.SHAFT.get());
	}

	// EncasedBlock

	@Override
	public Block getBaseBlock() {
		return AllBlocks.SHAFT.get();
	}

	@Override
	public BlockState getEncasedState(BlockState baseState, Level level, BlockPos pos, CasingType casing) {
		return defaultBlockState().setValue(AXIS, baseState.getValue(AXIS))
			.setValue(CasingType.PROPERTY, casing);
	}

	@Override
	public BlockState getBaseState(BlockState encasedState) {
		return AllBlocks.SHAFT.get()
			.defaultBlockState()
			.setValue(AXIS, encasedState.getValue(AXIS));
	}

	@Override
	protected boolean isPathfindable(BlockState state, PathComputationType pathComputationType) {
		return false;
	}

	@Override
	public Class<SimpleKineticBlockEntity> getBlockEntityClass() {
		return SimpleKineticBlockEntity.class;
	}

	@Override
	public BlockEntityType<? extends SimpleKineticBlockEntity> getBlockEntityType() {
		return AllBlockEntityTypes.ENCASED_SHAFT.get();
	}

}
