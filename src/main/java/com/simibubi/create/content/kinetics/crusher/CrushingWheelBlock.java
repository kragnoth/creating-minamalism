package com.simibubi.create.content.kinetics.crusher;

import com.mojang.serialization.MapCodec;
import com.simibubi.create.AllBlockEntityTypes;
import com.simibubi.create.AllBlocks;
import com.simibubi.create.AllShapes;
import com.simibubi.create.content.kinetics.base.RotatedPillarKineticBlock;
import com.simibubi.create.foundation.block.IBE;
import com.simibubi.create.foundation.utility.Iterate;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.Direction.Axis;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.InsideBlockEffectApplier;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.RenderShape;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;

/**
 * Port of Create's CrushingWheelBlock: a wheel on a rotation axis. Two wheels two blocks apart, turning towards each
 * other, get an invisible {@link CrushingWheelControllerBlock} between them, which is where items and mobs are
 * crushed. The wheel keeps the controllers beside it in sync ({@link #updateControllers}).
 * <p>
 * 26.1.2: {@code onRemove} is {@code affectNeighborsAfterRemoval}; {@code entityInside} has the effect applier and
 * precision arguments; the wheel is drawn by its block entity renderer (1.21.1 {@code ENTITYBLOCK_ANIMATED} is
 * {@link RenderShape#INVISIBLE}), like the water wheels. {@code AllBlocks.X.has(state)} is {@code state.is(block)}.
 */
public class CrushingWheelBlock extends RotatedPillarKineticBlock implements IBE<CrushingWheelBlockEntity> {

	public static final MapCodec<CrushingWheelBlock> CODEC = simpleCodec(CrushingWheelBlock::new);

	public CrushingWheelBlock(Properties properties) {
		super(properties);
	}

	@Override
	protected MapCodec<? extends CrushingWheelBlock> codec() {
		return CODEC;
	}

	@Override
	public Axis getRotationAxis(BlockState state) {
		return state.getValue(AXIS);
	}

	@Override
	protected RenderShape getRenderShape(BlockState state) {
		return RenderShape.INVISIBLE;
	}

	@Override
	protected VoxelShape getCollisionShape(BlockState state, BlockGetter worldIn, BlockPos pos,
		CollisionContext context) {
		return AllShapes.CRUSHING_WHEEL_COLLISION_SHAPE;
	}

	@Override
	protected void affectNeighborsAfterRemoval(BlockState state, ServerLevel level, BlockPos pos,
		boolean movedByPiston) {
		for (Direction d : Iterate.directions) {
			if (d.getAxis() == state.getValue(AXIS))
				continue;
			if (level.getBlockState(pos.relative(d))
				.is(AllBlocks.CRUSHING_WHEEL_CONTROLLER.get()))
				level.removeBlock(pos.relative(d), movedByPiston);
		}

		super.affectNeighborsAfterRemoval(state, level, pos, movedByPiston);
	}

	public void updateControllers(BlockState state, Level world, BlockPos pos, Direction side) {
		if (side.getAxis() == state.getValue(AXIS))
			return;
		if (world == null)
			return;

		BlockPos controllerPos = pos.relative(side);
		BlockPos otherWheelPos = pos.relative(side, 2);

		BlockState controllerState = world.getBlockState(controllerPos);
		boolean controllerExists = controllerState.is(AllBlocks.CRUSHING_WHEEL_CONTROLLER.get());
		boolean controllerIsValid = controllerExists && controllerState.getValue(CrushingWheelControllerBlock.VALID);
		Direction controllerOldDirection =
			controllerExists ? controllerState.getValue(CrushingWheelControllerBlock.FACING) : null;

		boolean controllerShouldExist = false;
		boolean controllerShouldBeValid = false;
		Direction controllerNewDirection = Direction.DOWN;

		BlockState otherState = world.getBlockState(otherWheelPos);
		if (otherState.is(AllBlocks.CRUSHING_WHEEL.get())) {
			controllerShouldExist = true;

			CrushingWheelBlockEntity be = getBlockEntity(world, pos);
			CrushingWheelBlockEntity otherBE = getBlockEntity(world, otherWheelPos);

			if (be != null && otherBE != null && (be.getSpeed() > 0) != (otherBE.getSpeed() > 0)
				&& be.getSpeed() != 0 && otherBE.getSpeed() != 0) {
				Axis wheelAxis = state.getValue(AXIS);
				Axis sideAxis = side.getAxis();
				int controllerADO = Math.round(Math.signum(be.getSpeed())) * side.getAxisDirection()
					.getStep();
				Vec3 controllerDirVec = new Vec3(wheelAxis == Axis.X ? 1 : 0, wheelAxis == Axis.Y ? 1 : 0,
					wheelAxis == Axis.Z ? 1 : 0).cross(
						new Vec3(sideAxis == Axis.X ? 1 : 0, sideAxis == Axis.Y ? 1 : 0, sideAxis == Axis.Z ? 1 : 0));

				controllerNewDirection = Direction.getApproximateNearest(controllerDirVec.x * controllerADO,
					controllerDirVec.y * controllerADO, controllerDirVec.z * controllerADO);

				controllerShouldBeValid = true;
			}
			if (otherState.getValue(AXIS) != state.getValue(AXIS))
				controllerShouldExist = false;
		}

		if (!controllerShouldExist) {
			if (controllerExists)
				world.setBlockAndUpdate(controllerPos, Blocks.AIR.defaultBlockState());
			return;
		}

		if (!controllerExists) {
			if (!controllerState.canBeReplaced())
				return;
			world.setBlockAndUpdate(controllerPos, AllBlocks.CRUSHING_WHEEL_CONTROLLER.get()
				.defaultBlockState()
				.setValue(CrushingWheelControllerBlock.VALID, controllerShouldBeValid)
				.setValue(CrushingWheelControllerBlock.FACING, controllerNewDirection));
		} else if (controllerIsValid != controllerShouldBeValid || controllerOldDirection != controllerNewDirection) {
			world.setBlockAndUpdate(controllerPos, controllerState
				.setValue(CrushingWheelControllerBlock.VALID, controllerShouldBeValid)
				.setValue(CrushingWheelControllerBlock.FACING, controllerNewDirection));
		}

		AllBlocks.CRUSHING_WHEEL_CONTROLLER.get()
			.updateSpeed(world.getBlockState(controllerPos), world, controllerPos);

	}

	/** Entities standing on a wheel are carried along its rotation. */
	@Override
	protected void entityInside(BlockState state, Level worldIn, BlockPos pos, Entity entityIn,
		InsideBlockEffectApplier effectApplier, boolean isPrecise) {
		if (entityIn.getY() < pos.getY() + 1.25f || !entityIn.onGround())
			return;

		CrushingWheelBlockEntity wheel = getBlockEntity(worldIn, pos);
		float speed = wheel == null ? 0f : wheel.getSpeed();

		double x = 0;
		double z = 0;

		if (state.getValue(AXIS) == Axis.X) {
			z = speed / 20f;
			x += (pos.getX() + .5f - entityIn.getX()) * .1f;
		}
		if (state.getValue(AXIS) == Axis.Z) {
			x = speed / -20f;
			z += (pos.getZ() + .5f - entityIn.getZ()) * .1f;
		}
		entityIn.setDeltaMovement(entityIn.getDeltaMovement()
			.add(x, 0, z));
	}

	@Override
	protected boolean canSurvive(BlockState state, LevelReader worldIn, BlockPos pos) {
		for (Direction direction : Iterate.directions) {
			BlockPos neighbourPos = pos.relative(direction);
			BlockState neighbourState = worldIn.getBlockState(neighbourPos);
			Axis stateAxis = state.getValue(AXIS);
			if (neighbourState.is(AllBlocks.CRUSHING_WHEEL_CONTROLLER.get()) && direction.getAxis() != stateAxis)
				return false;
			if (!neighbourState.is(AllBlocks.CRUSHING_WHEEL.get()))
				continue;
			if (neighbourState.getValue(AXIS) != stateAxis || stateAxis != direction.getAxis())
				return false;
		}

		return true;
	}

	@Override
	public boolean hasShaftTowards(LevelReader world, BlockPos pos, BlockState state, Direction face) {
		return face.getAxis() == state.getValue(AXIS);
	}

	@Override
	public float getParticleTargetRadius() {
		return 1.125f;
	}

	@Override
	public float getParticleInitialRadius() {
		return 1f;
	}

	@Override
	public Class<CrushingWheelBlockEntity> getBlockEntityClass() {
		return CrushingWheelBlockEntity.class;
	}

	@Override
	public BlockEntityType<? extends CrushingWheelBlockEntity> getBlockEntityType() {
		return AllBlockEntityTypes.CRUSHING_WHEEL.get();
	}

}
