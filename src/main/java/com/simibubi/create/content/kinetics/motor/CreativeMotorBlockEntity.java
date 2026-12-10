package com.simibubi.create.content.kinetics.motor;

import java.util.List;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import com.simibubi.create.content.kinetics.base.GeneratingKineticBlockEntity;
import com.simibubi.create.foundation.blockEntity.behaviour.BlockEntityBehaviour;
import com.simibubi.create.foundation.blockEntity.behaviour.ValueBoxTransform;
import com.simibubi.create.foundation.blockEntity.behaviour.scrollValue.ScrollValueBehaviour;
import com.simibubi.create.foundation.utility.CreateLang;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.util.Mth;
import net.minecraft.world.level.LevelAccessor;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;

/**
 * Port of Create's CreativeMotorBlockEntity: the speed is Create's {@link KineticScrollValueBehaviour} (value box on
 * the motor's sides, hold right-click to edit, -256..256 RPM; saved as {@code ScrollValue} as before). Port extra
 * input kept from phase A: right-clicking elsewhere with an empty hand steps the speed through
 * {@link #SPEED_STEPS} (sneak to step down / reverse). ComputerCraft support is dropped.
 */
public class CreativeMotorBlockEntity extends GeneratingKineticBlockEntity {

	public static final int DEFAULT_SPEED = 16;
	public static final int MAX_SPEED = 256;

	/** Port: speed presets cycled by right-clicking off the value box. */
	private static final int[] SPEED_STEPS = { 1, 2, 4, 8, 16, 32, 64, 128, 256 };

	public ScrollValueBehaviour generatedSpeed;

	public CreativeMotorBlockEntity(BlockEntityType<?> type, BlockPos pos, BlockState state) {
		super(type, pos, state);
	}

	@Override
	public void addBehaviours(List<BlockEntityBehaviour> behaviours) {
		super.addBehaviours(behaviours);
		int max = MAX_SPEED;
		generatedSpeed = new KineticScrollValueBehaviour(
			CreateLang.translateDirect("kinetics.creative_motor.rotation_speed"), this, new MotorValueBox());
		generatedSpeed.between(-max, max);
		generatedSpeed.value = DEFAULT_SPEED;
		generatedSpeed.withCallback(i -> this.updateGeneratedRotation());
		behaviours.add(generatedSpeed);
	}

	@Override
	public void initialize() {
		super.initialize();
		if (!hasSource() || getGeneratedSpeed() > getTheoreticalSpeed())
			updateGeneratedRotation();
	}

	@Override
	public float getGeneratedSpeed() {
		if (!(getBlockState().getBlock() instanceof CreativeMotorBlock))
			return 0;
		return convertToDirection(generatedSpeed.getValue(), getBlockState().getValue(CreativeMotorBlock.FACING));
	}

	/**
	 * Port: steps the motor through {@link #SPEED_STEPS}; going below the smallest step flips
	 * the direction. Returns the new configured speed.
	 */
	public int cycleSpeed(boolean down) {
		int current = generatedSpeed.getValue();
		int magnitude = Math.abs(current);
		int sign = current < 0 ? -1 : 1;
		int index = 0;
		for (int i = 0; i < SPEED_STEPS.length; i++)
			if (SPEED_STEPS[i] <= magnitude)
				index = i;

		if (down) {
			if (index == 0)
				sign = -sign;
			else
				index--;
		} else {
			index = Math.min(index + 1, SPEED_STEPS.length - 1);
		}

		generatedSpeed.setValue(Mth.clamp(sign * SPEED_STEPS[index], -MAX_SPEED, MAX_SPEED));
		return generatedSpeed.getValue();
	}

	/** Create's MotorValueBox: on the four sides around the shaft axis (not the bottom of a horizontal motor). */
	static class MotorValueBox extends ValueBoxTransform.Sided {
		@Override
		protected Vec3 getSouthLocation() {
			return voxelSpace(8, 8, 12.5);
		}

		@Override
		public Vec3 getLocalOffset(LevelAccessor level, BlockPos pos, BlockState state) {
			Direction facing = state.getValue(CreativeMotorBlock.FACING);
			return super.getLocalOffset(level, pos, state).add(Vec3.atLowerCornerOf(facing.getUnitVec3i())
				.scale(-1 / 16f));
		}

		@Override
		public void rotate(LevelAccessor level, BlockPos pos, BlockState state, PoseStack ms) {
			super.rotate(level, pos, state, ms);
			Direction facing = state.getValue(CreativeMotorBlock.FACING);
			if (facing.getAxis() == Direction.Axis.Y)
				return;
			if (getSide() != Direction.UP)
				return;
			ms.mulPose(Axis.ZP.rotationDegrees(-horizontalAngle(facing) + 180));
		}

		@Override
		public boolean isSideActive(BlockState state, Direction direction) {
			Direction facing = state.getValue(CreativeMotorBlock.FACING);
			if (facing.getAxis() != Direction.Axis.Y && direction == Direction.DOWN)
				return false;
			return direction.getAxis() != facing.getAxis();
		}

	}

}
