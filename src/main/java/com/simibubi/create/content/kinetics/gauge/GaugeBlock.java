package com.simibubi.create.content.kinetics.gauge;

import java.util.EnumMap;
import java.util.Map;

import org.jspecify.annotations.Nullable;

import com.mojang.math.OctahedralGroup;
import com.mojang.math.Quadrant;
import com.mojang.serialization.MapCodec;
import com.simibubi.create.AllBlockEntityTypes;
import com.simibubi.create.content.kinetics.base.DirectionalAxisKineticBlock;
import com.simibubi.create.content.kinetics.base.IRotate;
import com.simibubi.create.foundation.block.IBE;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.Direction.Axis;
import net.minecraft.core.Direction.AxisDirection;
import net.minecraft.core.particles.DustParticleOptions;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityTicker;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.pathfinder.PathComputationType;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;

/**
 * Port of Create's GaugeBlock (speedometer and stressometer).
 * <p>
 * Changes: shapes are built from the same model boxes and blockstate rotations as the block models
 * (Create's GaugeShaper / VoxelShaper are not ported); the client ticker animates the dial. Engineer's goggles show
 * the reading as in Create (phase I); right-clicking a gauge with an empty hand also shows it in the action bar
 * (see {@link GaugeBlockEntity#getReading}). Comparator output and dial particles are as in Create.
 */
public class GaugeBlock extends DirectionalAxisKineticBlock implements IBE<GaugeBlockEntity> {

	public enum Type {
		SPEED, STRESS
	}

	public static final MapCodec<GaugeBlock> SPEED_CODEC = simpleCodec(GaugeBlock::speed);
	public static final MapCodec<GaugeBlock> STRESS_CODEC = simpleCodec(GaugeBlock::stress);

	private static final VoxelShape BASE = Shapes.or(Block.box(1, 0, 0, 15, 2, 16), Block.box(2, 2, 1, 14, 14, 15));
	private static final VoxelShape BASE_WALL = Shapes.or(Block.box(0, 1, 0, 2, 15, 16), Block.box(2, 2, 1, 14, 14, 15));
	/** Shapes per facing, for axis_along_first = false / true; rotations copied from Create's gauge blockstates. */
	private static final Map<Direction, VoxelShape> SHAPES_FALSE = new EnumMap<>(Direction.class);
	private static final Map<Direction, VoxelShape> SHAPES_TRUE = new EnumMap<>(Direction.class);

	static {
		put(SHAPES_FALSE, Direction.DOWN, BASE, 180, 0);
		put(SHAPES_FALSE, Direction.EAST, BASE_WALL, 0, 0);
		put(SHAPES_FALSE, Direction.NORTH, BASE_WALL, 90, 270);
		put(SHAPES_FALSE, Direction.SOUTH, BASE_WALL, 90, 90);
		put(SHAPES_FALSE, Direction.UP, BASE, 0, 0);
		put(SHAPES_FALSE, Direction.WEST, BASE_WALL, 0, 180);
		put(SHAPES_TRUE, Direction.DOWN, BASE, 180, 90);
		put(SHAPES_TRUE, Direction.EAST, BASE_WALL, 90, 0);
		put(SHAPES_TRUE, Direction.NORTH, BASE_WALL, 0, 270);
		put(SHAPES_TRUE, Direction.SOUTH, BASE_WALL, 0, 90);
		put(SHAPES_TRUE, Direction.UP, BASE, 0, 90);
		put(SHAPES_TRUE, Direction.WEST, BASE_WALL, 90, 180);
	}

	private static void put(Map<Direction, VoxelShape> map, Direction facing, VoxelShape shape, int x, int y) {
		OctahedralGroup rotation = Quadrant.fromXYAngles(quadrant(x), quadrant(y));
		map.put(facing, Shapes.rotate(shape, rotation));
	}

	private static Quadrant quadrant(int degrees) {
		return switch (degrees) {
			case 90 -> Quadrant.R90;
			case 180 -> Quadrant.R180;
			case 270 -> Quadrant.R270;
			default -> Quadrant.R0;
		};
	}

	protected final Type type;

	public static GaugeBlock speed(Properties properties) {
		return new GaugeBlock(properties, Type.SPEED);
	}

	public static GaugeBlock stress(Properties properties) {
		return new GaugeBlock(properties, Type.STRESS);
	}

	protected GaugeBlock(Properties properties, Type type) {
		super(properties);
		this.type = type;
	}

	@Override
	protected MapCodec<? extends GaugeBlock> codec() {
		return type == Type.SPEED ? SPEED_CODEC : STRESS_CODEC;
	}

	@Override
	public BlockState getStateForPlacement(BlockPlaceContext context) {
		Level world = context.getLevel();
		Direction face = context.getClickedFace();
		BlockPos placedOnPos = context.getClickedPos()
			.relative(context.getClickedFace()
				.getOpposite());
		BlockState placedOnState = world.getBlockState(placedOnPos);
		Block block = placedOnState.getBlock();

		if (block instanceof IRotate rotate && rotate.hasShaftTowards(world, placedOnPos, placedOnState, face)) {
			BlockState toPlace = defaultBlockState();
			Direction horizontalFacing = context.getHorizontalDirection();
			Direction nearestLookingDirection = context.getNearestLookingDirection();
			boolean lookPositive = nearestLookingDirection.getAxisDirection() == AxisDirection.POSITIVE;
			if (face.getAxis() == Axis.X) {
				toPlace = toPlace.setValue(FACING, lookPositive ? Direction.NORTH : Direction.SOUTH)
					.setValue(AXIS_ALONG_FIRST_COORDINATE, true);
			} else if (face.getAxis() == Axis.Y) {
				toPlace = toPlace.setValue(FACING, horizontalFacing.getOpposite())
					.setValue(AXIS_ALONG_FIRST_COORDINATE, horizontalFacing.getAxis() == Axis.X);
			} else {
				toPlace = toPlace.setValue(FACING, lookPositive ? Direction.WEST : Direction.EAST)
					.setValue(AXIS_ALONG_FIRST_COORDINATE, false);
			}

			return toPlace;
		}

		return super.getStateForPlacement(context);
	}

	@Override
	protected Direction getFacingForPlacement(BlockPlaceContext context) {
		return context.getClickedFace();
	}

	@Override
	protected boolean getAxisAlignmentForPlacement(BlockPlaceContext context) {
		return context.getHorizontalDirection()
			.getAxis() != Axis.X;
	}

	/** Same rule as Create: dials on horizontal faces that are not the base, not shaft ends and not hidden. */
	public boolean shouldRenderHeadOnFace(BlockGetter world, BlockPos pos, BlockState state, Direction face) {
		if (face.getAxis()
			.isVertical())
			return false;
		if (face == state.getValue(FACING)
			.getOpposite())
			return false;
		if (face.getAxis() == getRotationAxis(state))
			return false;
		if (getRotationAxis(state) == Axis.Y && face != state.getValue(FACING))
			return false;
		// 26.1.2: shouldRenderFace takes the neighbour state; NeoForge's overload adds the level and position
		return Block.shouldRenderFace(world, pos, state, world.getBlockState(pos.relative(face)), face);
	}

	@Override
	protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player,
		BlockHitResult hitResult) {
		if (!level.isClientSide() && level.getBlockEntity(pos) instanceof GaugeBlockEntity gauge)
			player.sendOverlayMessage(gauge.getReading());
		return InteractionResult.SUCCESS;
	}

	@Override
	public void animateTick(BlockState stateIn, Level worldIn, BlockPos pos, RandomSource rand) {
		if (!(worldIn.getBlockEntity(pos) instanceof GaugeBlockEntity gaugeBE))
			return;
		if (gaugeBE.dialTarget == 0)
			return;
		int color = gaugeBE.color;

		for (Direction face : Direction.values()) {
			if (!shouldRenderHeadOnFace(worldIn, pos, stateIn, face))
				continue;

			Vec3 faceVec = Vec3.atLowerCornerOf(face.getUnitVec3i());
			Direction positiveFacing = Direction.get(AxisDirection.POSITIVE, face.getAxis());
			Vec3 positiveFaceVec = Vec3.atLowerCornerOf(positiveFacing.getUnitVec3i());
			int particleCount = gaugeBE.dialTarget > 1 ? 4 : 1;

			if (particleCount == 1 && rand.nextFloat() > 1 / 4f)
				continue;

			for (int i = 0; i < particleCount; i++) {
				Vec3 mul = new Vec3((rand.nextFloat() - .5f) * .5f, (rand.nextFloat() - .5f) * .5f,
					(rand.nextFloat() - .5f) * .5f).multiply(new Vec3(1, 1, 1).subtract(positiveFaceVec))
					.normalize()
					.scale(.3f);
				Vec3 offset = Vec3.atCenterOf(pos)
					.add(faceVec.scale(.55))
					.add(mul);
				worldIn.addParticle(new DustParticleOptions(color, 1), offset.x, offset.y, offset.z, mul.x, mul.y,
					mul.z);
			}
		}
	}

	@Override
	protected VoxelShape getShape(BlockState state, BlockGetter worldIn, BlockPos pos, CollisionContext context) {
		return (state.getValue(AXIS_ALONG_FIRST_COORDINATE) ? SHAPES_TRUE : SHAPES_FALSE).get(state.getValue(FACING));
	}

	@Override
	protected boolean hasAnalogOutputSignal(BlockState state) {
		return true;
	}

	@Override
	protected int getAnalogOutputSignal(BlockState blockState, Level worldIn, BlockPos pos, Direction direction) {
		if (worldIn.getBlockEntity(pos) instanceof GaugeBlockEntity gauge)
			return Mth.ceil(Mth.clamp(gauge.dialTarget * 14, 0, 15));
		return 0;
	}

	@Override
	protected boolean isPathfindable(BlockState state, PathComputationType pathComputationType) {
		return false;
	}

	/** Create ticks the dial on the client; IBE's ticker is server-only, so add a client one. */
	@Override
	public <S extends BlockEntity> @Nullable BlockEntityTicker<S> getTicker(Level level, BlockState state,
		BlockEntityType<S> type) {
		if (level.isClientSide())
			return (l, p, s, be) -> {
				if (be instanceof GaugeBlockEntity gauge)
					gauge.tickDial();
			};
		return IBE.super.getTicker(level, state, type);
	}

	@Override
	public Class<GaugeBlockEntity> getBlockEntityClass() {
		return GaugeBlockEntity.class;
	}

	@Override
	public BlockEntityType<? extends GaugeBlockEntity> getBlockEntityType() {
		return type == Type.SPEED ? AllBlockEntityTypes.SPEEDOMETER.get() : AllBlockEntityTypes.STRESSOMETER.get();
	}

}
