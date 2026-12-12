package com.simibubi.create.content.kinetics.crusher;

import org.jspecify.annotations.Nullable;

import com.mojang.serialization.MapCodec;
import com.simibubi.create.AllBlockEntityTypes;
import com.simibubi.create.AllBlocks;
import com.simibubi.create.AllShapes;
import com.simibubi.create.foundation.block.IBE;
import com.simibubi.create.foundation.blockEntity.SmartBlockEntity;
import com.simibubi.create.foundation.utility.Iterate;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.Direction.Axis;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.util.RandomSource;
import net.minecraft.world.Difficulty;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.InsideBlockEffectApplier;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.ScheduledTickAccess;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.DirectionalBlock;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityTicker;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition.Builder;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.level.pathfinder.PathComputationType;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.EntityCollisionContext;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;

/**
 * Port of Create's CrushingWheelControllerBlock: the invisible block between two crushing wheels. {@code valid} is
 * set while the wheels turn against each other; {@code facing} is the direction the crushed items leave in. Entities
 * inside it are caught by {@link CrushingWheelControllerBlockEntity}.
 * <p>
 * 26.1.2: {@code entityInside}, {@code updateShape} and the removal hook have the new signatures
 * ({@code updateSpeed} takes a {@link LevelReader}, all it needs); the block entity ticks on both sides (the
 * entity pull is client-authoritative for players), see {@link #getTicker}. Entities remember which controller just
 * released them in their persistent data ({@code BypassCrushingWheel}, an int array position instead of an NBT
 * block pos). Not ported: the advancements.
 */
public class CrushingWheelControllerBlock extends DirectionalBlock
	implements IBE<CrushingWheelControllerBlockEntity> {

	public static final BooleanProperty VALID = BooleanProperty.create("valid");

	public static final MapCodec<CrushingWheelControllerBlock> CODEC =
		simpleCodec(CrushingWheelControllerBlock::new);

	public static final String BYPASS_KEY = "BypassCrushingWheel";

	public CrushingWheelControllerBlock(Properties properties) {
		super(properties);
	}

	/** Whether {@code entity} was just released by the controller at {@code pos} (it must not be caught again). */
	public static boolean isBypassing(Entity entity, BlockPos pos) {
		return entity.getPersistentData()
			.getIntArray(BYPASS_KEY)
			.map(a -> a.length == 3 && a[0] == pos.getX() && a[1] == pos.getY() && a[2] == pos.getZ())
			.orElse(false);
	}

	public static void setBypassing(Entity entity, BlockPos pos) {
		entity.getPersistentData()
			.putIntArray(BYPASS_KEY, new int[] { pos.getX(), pos.getY(), pos.getZ() });
	}

	@Override
	protected MapCodec<? extends DirectionalBlock> codec() {
		return CODEC;
	}

	@Override
	protected boolean canBeReplaced(BlockState state, BlockPlaceContext useContext) {
		return false;
	}

	@Override
	public boolean addRunningEffects(BlockState state, Level world, BlockPos pos, Entity entity) {
		return true;
	}

	@Override
	protected void createBlockStateDefinition(Builder<Block, BlockState> builder) {
		builder.add(VALID);
		builder.add(FACING);
		super.createBlockStateDefinition(builder);
	}

	@Override
	protected void entityInside(BlockState state, Level worldIn, BlockPos pos, Entity entityIn,
		InsideBlockEffectApplier effectApplier, boolean isPrecise) {
		if (!state.getValue(VALID))
			return;

		Direction facing = state.getValue(FACING);
		Axis axis = facing.getAxis();

		checkEntityForProcessing(worldIn, pos, entityIn);

		CrushingWheelControllerBlockEntity be = getBlockEntity(worldIn, pos);
		if (be != null && be.processingEntity == entityIn)
			entityIn.makeStuckInBlock(state, new Vec3(axis == Axis.X ? (double) 0.05F : 0.25D,
				axis == Axis.Y ? (double) 0.05F : 0.25D, axis == Axis.Z ? (double) 0.05F : 0.25D));
	}

	public void checkEntityForProcessing(Level worldIn, BlockPos pos, Entity entityIn) {
		CrushingWheelControllerBlockEntity be = getBlockEntity(worldIn, pos);
		if (be == null)
			return;
		if (be.crushingspeed == 0)
			return;
		if (isBypassing(entityIn, pos))
			return;
		if (be.isOccupied())
			return;
		boolean isPlayer = entityIn instanceof Player;
		if (isPlayer && ((Player) entityIn).isCreative())
			return;
		if (isPlayer && entityIn.level()
			.getDifficulty() == Difficulty.PEACEFUL)
			return;

		be.startCrushing(entityIn);
	}

	@Override
	public void animateTick(BlockState stateIn, Level worldIn, BlockPos pos, RandomSource rand) {
		if (!stateIn.getValue(VALID))
			return;
		double d0 = (double) ((float) pos.getX() + rand.nextFloat());
		double d1 = (double) ((float) pos.getY() + rand.nextFloat());
		double d2 = (double) ((float) pos.getZ() + rand.nextFloat());
		worldIn.addParticle(ParticleTypes.CRIT, d0, d1, d2, 0.0D, 0.0D, 0.0D);
	}

	@Override
	protected BlockState updateShape(BlockState stateIn, LevelReader level, ScheduledTickAccess ticks,
		BlockPos currentPos, Direction facing, BlockPos facingPos, BlockState facingState, RandomSource random) {
		updateSpeed(stateIn, level, currentPos);
		return stateIn;
	}

	/** The controller's crushing speed follows the wheel next to it (the one whose axis is not the side axis). */
	public void updateSpeed(BlockState state, LevelReader world, BlockPos pos) {
		if (!(world.getBlockEntity(pos) instanceof CrushingWheelControllerBlockEntity be))
			return;

		if (!state.getValue(VALID)) {
			if (be.crushingspeed != 0) {
				be.crushingspeed = 0;
				be.sendData();
			}
			return;
		}

		for (Direction d : Iterate.directions) {
			BlockState neighbour = world.getBlockState(pos.relative(d));
			if (!neighbour.is(AllBlocks.CRUSHING_WHEEL.get()))
				continue;
			if (neighbour.getValue(BlockStateProperties.AXIS) == d.getAxis())
				continue;
			BlockEntity adjBE = world.getBlockEntity(pos.relative(d));
			if (!(adjBE instanceof CrushingWheelBlockEntity cwbe))
				continue;
			be.crushingspeed = Math.abs(cwbe.getSpeed() / 50f);
			be.sendData();
			break;
		}
	}

	@Override
	protected VoxelShape getCollisionShape(BlockState state, BlockGetter worldIn, BlockPos pos,
		CollisionContext context) {
		VoxelShape standardShape = AllShapes.CRUSHING_WHEEL_CONTROLLER_COLLISION.get(state.getValue(FACING));

		if (!state.getValue(VALID))
			return standardShape;
		if (!(context instanceof EntityCollisionContext entityContext))
			return standardShape;
		Entity entity = entityContext.getEntity();
		if (entity == null)
			return standardShape;

		if (isBypassing(entity, pos))
			if (state.getValue(FACING) != Direction.UP) // Allow output items to land on top of the block rather
				return Shapes.empty(); // than falling back through.

		CrushingWheelControllerBlockEntity be = getBlockEntity(worldIn, pos);
		if (be != null && be.processingEntity == entity)
			return Shapes.empty();

		return standardShape;
	}

	/** Both sides tick: the entity pull of a player is decided by the client. */
	@Override
	public <S extends BlockEntity> @Nullable BlockEntityTicker<S> getTicker(Level level, BlockState state,
		BlockEntityType<S> type) {
		return (l, p, s, be) -> {
			if (be instanceof SmartBlockEntity sbe)
				sbe.tick();
		};
	}

	@Override
	public Class<CrushingWheelControllerBlockEntity> getBlockEntityClass() {
		return CrushingWheelControllerBlockEntity.class;
	}

	@Override
	public BlockEntityType<? extends CrushingWheelControllerBlockEntity> getBlockEntityType() {
		return AllBlockEntityTypes.CRUSHING_WHEEL_CONTROLLER.get();
	}

	@Override
	protected boolean isPathfindable(BlockState state, PathComputationType pathComputationType) {
		return false;
	}

}
