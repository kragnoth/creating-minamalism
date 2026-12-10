package com.simibubi.create.content.kinetics.simpleRelays.encased;

import com.mojang.serialization.Codec;
import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import com.simibubi.create.AllBlockEntityTypes;
import com.simibubi.create.AllBlocks;
import com.simibubi.create.content.decoration.encasing.CasingType;
import com.simibubi.create.content.decoration.encasing.Casings;
import com.simibubi.create.content.decoration.encasing.EncasedBlock;
import com.simibubi.create.content.kinetics.base.IRotate;
import com.simibubi.create.content.kinetics.base.RotatedPillarKineticBlock;
import com.simibubi.create.content.kinetics.simpleRelays.CogWheelBlock;
import com.simibubi.create.content.kinetics.simpleRelays.ICogWheel;
import com.simibubi.create.content.kinetics.simpleRelays.SimpleKineticBlockEntity;
import com.simibubi.create.foundation.block.IBE;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.Direction.Axis;
import net.minecraft.core.Direction.AxisDirection;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Mirror;
import net.minecraft.world.level.block.Rotation;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.level.pathfinder.PathComputationType;
import net.minecraft.world.phys.BlockHitResult;
import com.simibubi.create.content.kinetics.base.KineticBlockEntity;

/**
 * Port of Create's EncasedCogwheelBlock (small and large) as ONE block per size for every casing
 * ({@link CasingType#PROPERTY}). Shaft ends ({@link #TOP_SHAFT} positive side, {@link #BOTTOM_SHAFT}
 * negative side) are picked up from adjacent shafts when encasing, as in Create.
 * <p>
 * No wrench yet: empty hand on a face along the axis toggles that shaft end (Create's wrench on an axis face);
 * sneak + empty hand removes the casing (Create's sneak-wrench). Right-click with another casing swaps it.
 * Contraption transforms and connected textures are not ported.
 */
public class EncasedCogwheelBlock extends RotatedPillarKineticBlock
	implements ICogWheel, IBE<SimpleKineticBlockEntity>, EncasedBlock {

	public static final MapCodec<EncasedCogwheelBlock> CODEC = RecordCodecBuilder.mapCodec(i -> i.group(
		Codec.BOOL.fieldOf("large")
			.forGetter(b -> b.isLarge),
		propertiesCodec())
		.apply(i, EncasedCogwheelBlock::new));

	public static final BooleanProperty TOP_SHAFT = BooleanProperty.create("top_shaft");
	public static final BooleanProperty BOTTOM_SHAFT = BooleanProperty.create("bottom_shaft");

	protected final boolean isLarge;

	public EncasedCogwheelBlock(boolean large, Properties properties) {
		super(properties);
		isLarge = large;
		registerDefaultState(defaultBlockState().setValue(TOP_SHAFT, false)
			.setValue(BOTTOM_SHAFT, false)
			.setValue(CasingType.PROPERTY, CasingType.ANDESITE));
	}

	public static EncasedCogwheelBlock small(Properties properties) {
		return new EncasedCogwheelBlock(false, properties);
	}

	public static EncasedCogwheelBlock large(Properties properties) {
		return new EncasedCogwheelBlock(true, properties);
	}

	@Override
	protected MapCodec<? extends EncasedCogwheelBlock> codec() {
		return CODEC;
	}

	@Override
	protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
		super.createBlockStateDefinition(builder);
		builder.add(TOP_SHAFT, BOTTOM_SHAFT, CasingType.PROPERTY);
	}

	@Override
	protected ItemStack getCloneItemStack(LevelReader level, BlockPos pos, BlockState state, boolean includeData) {
		return new ItemStack(getBaseBlock());
	}

	/** Create: hide faces between neighbouring encased cogs on the same axis. */
	@Override
	protected boolean skipRendering(BlockState state, BlockState adjacent, Direction direction) {
		return state.getBlock() == adjacent.getBlock() && state.getValue(AXIS) == adjacent.getValue(AXIS);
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
		if (!player.getMainHandItem()
			.isEmpty())
			return InteractionResult.PASS;

		if (player.isShiftKeyDown()) {
			if (!level.isClientSide())
				unencase(state, level, pos);
			return InteractionResult.SUCCESS;
		}

		Direction face = hitResult.getDirection();
		if (face.getAxis() != state.getValue(AXIS))
			return InteractionResult.PASS;
		if (!level.isClientSide()) {
			KineticBlockEntity.switchToBlockState(level, pos,
				state.cycle(face.getAxisDirection() == AxisDirection.POSITIVE ? TOP_SHAFT : BOTTOM_SHAFT));
			// Create's IWrenchable.playRotateSound
			level.playSound(null, pos, SoundEvents.ITEM_FRAME_ROTATE_ITEM, SoundSource.BLOCKS, 1, .75f);
		}
		return InteractionResult.SUCCESS;
	}

	@Override
	public boolean hasShaftTowards(LevelReader world, BlockPos pos, BlockState state, Direction face) {
		return face.getAxis() == state.getValue(AXIS)
			&& state.getValue(face.getAxisDirection() == AxisDirection.POSITIVE ? TOP_SHAFT : BOTTOM_SHAFT);
	}

	@Override
	protected boolean areStatesKineticallyEquivalent(BlockState oldState, BlockState newState) {
		if (newState.getBlock() instanceof EncasedCogwheelBlock && oldState.getBlock() instanceof EncasedCogwheelBlock) {
			if (newState.getValue(TOP_SHAFT) != oldState.getValue(TOP_SHAFT))
				return false;
			if (newState.getValue(BOTTOM_SHAFT) != oldState.getValue(BOTTOM_SHAFT))
				return false;
		}
		return super.areStatesKineticallyEquivalent(oldState, newState);
	}

	@Override
	public boolean isSmallCog() {
		return !isLarge;
	}

	@Override
	public boolean isLargeCog() {
		return isLarge;
	}

	@Override
	protected boolean canSurvive(BlockState state, LevelReader worldIn, BlockPos pos) {
		return CogWheelBlock.isValidCogwheelPosition(ICogWheel.isLargeCog(state), worldIn, pos, state.getValue(AXIS));
	}

	@Override
	public Axis getRotationAxis(BlockState state) {
		return state.getValue(AXIS);
	}

	public BlockState swapShafts(BlockState state) {
		boolean bottom = state.getValue(BOTTOM_SHAFT);
		boolean top = state.getValue(TOP_SHAFT);
		return state.setValue(BOTTOM_SHAFT, top)
			.setValue(TOP_SHAFT, bottom);
	}

	/** Create's swapShaftsForRotation, for rotations around Y. */
	public BlockState swapShaftsForRotation(BlockState state, Rotation rotation) {
		if (rotation == Rotation.NONE)
			return state;
		Axis axis = state.getValue(AXIS);
		if (axis == Axis.Y)
			return state;
		if (rotation == Rotation.CLOCKWISE_180)
			return swapShafts(state);
		boolean clockwise = rotation == Rotation.CLOCKWISE_90;
		if (axis == Axis.X && !clockwise || axis == Axis.Z && clockwise)
			return swapShafts(state);
		return state;
	}

	@Override
	protected BlockState mirror(BlockState state, Mirror mirror) {
		Axis axis = state.getValue(AXIS);
		if (axis == Axis.X && mirror == Mirror.FRONT_BACK || axis == Axis.Z && mirror == Mirror.LEFT_RIGHT)
			return swapShafts(state);
		return state;
	}

	@Override
	protected BlockState rotate(BlockState state, Rotation rotation) {
		return super.rotate(swapShaftsForRotation(state, rotation), rotation);
	}

	// EncasedBlock

	@Override
	public Block getBaseBlock() {
		return isLarge ? AllBlocks.LARGE_COGWHEEL.get() : AllBlocks.COGWHEEL.get();
	}

	/** Create's handleEncasing: shaft ends towards neighbours that have a shaft facing this block. */
	@Override
	public BlockState getEncasedState(BlockState baseState, Level level, BlockPos pos, CasingType casing) {
		Axis axis = baseState.getValue(AXIS);
		BlockState encasedState = defaultBlockState().setValue(AXIS, axis)
			.setValue(CasingType.PROPERTY, casing);
		for (AxisDirection axisDirection : AxisDirection.values()) {
			Direction d = Direction.fromAxisAndDirection(axis, axisDirection);
			BlockState adjacentState = level.getBlockState(pos.relative(d));
			if (!(adjacentState.getBlock() instanceof IRotate def))
				continue;
			if (!def.hasShaftTowards(level, pos.relative(d), adjacentState, d.getOpposite()))
				continue;
			encasedState = encasedState.cycle(axisDirection == AxisDirection.POSITIVE ? TOP_SHAFT : BOTTOM_SHAFT);
		}
		return encasedState;
	}

	@Override
	public BlockState getBaseState(BlockState encasedState) {
		return getBaseBlock().defaultBlockState()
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
		return isLarge ? AllBlockEntityTypes.ENCASED_LARGE_COGWHEEL.get() : AllBlockEntityTypes.ENCASED_COGWHEEL.get();
	}

}
