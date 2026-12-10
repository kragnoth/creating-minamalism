package com.simibubi.create.foundation.blockEntity.behaviour;

import java.util.function.Function;

import org.jspecify.annotations.Nullable;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.datafixers.util.Pair;
import com.mojang.math.Axis;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.level.LevelAccessor;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.phys.Vec3;

/**
 * Port of Create's ValueBoxTransform (API unchanged): where a behaviour's value box sits on its block, how it is
 * rotated, and the hit test for interacting with it. Catnip's AngleHelper / VecHelper / TransformStack are inlined
 * as static helpers here.
 */
public abstract class ValueBoxTransform {

	protected float scale = getScale();

	public abstract @Nullable Vec3 getLocalOffset(LevelAccessor level, BlockPos pos, BlockState state);

	public abstract void rotate(LevelAccessor level, BlockPos pos, BlockState state, PoseStack ms);

	public boolean testHit(LevelAccessor level, BlockPos pos, BlockState state, Vec3 localHit) {
		Vec3 offset = getLocalOffset(level, pos, state);
		if (offset == null)
			return false;
		return localHit.distanceTo(offset) < scale / 2;
	}

	public void transform(LevelAccessor level, BlockPos pos, BlockState state, PoseStack ms) {
		Vec3 position = getLocalOffset(level, pos, state);
		if (position == null)
			return;
		ms.translate(position.x, position.y, position.z);
		rotate(level, pos, state, ms);
		ms.scale(scale, scale, scale);
	}

	public boolean shouldRender(LevelAccessor level, BlockPos pos, BlockState state) {
		return !state.isAir() && getLocalOffset(level, pos, state) != null;
	}

	public int getOverrideColor() {
		return -1;
	}

	protected Vec3 rotateHorizontally(BlockState state, Vec3 vec) {
		float yRot = 0;
		if (state.hasProperty(BlockStateProperties.FACING))
			yRot = horizontalAngle(state.getValue(BlockStateProperties.FACING));
		if (state.hasProperty(BlockStateProperties.HORIZONTAL_FACING))
			yRot = horizontalAngle(state.getValue(BlockStateProperties.HORIZONTAL_FACING));
		return rotateCentered(vec, yRot, Direction.Axis.Y);
	}

	public float getScale() {
		return .5f;
	}

	public float getFontScale() {
		return 1 / 64f;
	}

	public static abstract class Dual extends ValueBoxTransform {

		protected boolean first;

		public Dual(boolean first) {
			this.first = first;
		}

		public boolean isFirst() {
			return first;
		}

		public static Pair<ValueBoxTransform, ValueBoxTransform> makeSlots(Function<Boolean, ? extends Dual> factory) {
			return Pair.of(factory.apply(true), factory.apply(false));
		}

		@Override
		public boolean testHit(LevelAccessor level, BlockPos pos, BlockState state, Vec3 localHit) {
			Vec3 offset = getLocalOffset(level, pos, state);
			if (offset == null)
				return false;
			return localHit.distanceTo(offset) < scale / 3.5f;
		}

	}

	public static abstract class Sided extends ValueBoxTransform {

		protected Direction direction = Direction.UP;

		public Sided fromSide(Direction direction) {
			this.direction = direction;
			return this;
		}

		@Override
		public Vec3 getLocalOffset(LevelAccessor level, BlockPos pos, BlockState state) {
			Vec3 location = getSouthLocation();
			location = rotateCentered(location, horizontalAngle(getSide()), Direction.Axis.Y);
			location = rotateCentered(location, verticalAngle(getSide()), Direction.Axis.X);
			return location;
		}

		protected abstract Vec3 getSouthLocation();

		@Override
		public void rotate(LevelAccessor level, BlockPos pos, BlockState state, PoseStack ms) {
			float yRot = horizontalAngle(getSide()) + 180;
			float xRot = getSide() == Direction.UP ? 90 : getSide() == Direction.DOWN ? 270 : 0;
			ms.mulPose(Axis.YP.rotationDegrees(yRot));
			ms.mulPose(Axis.XP.rotationDegrees(xRot));
		}

		@Override
		public boolean shouldRender(LevelAccessor level, BlockPos pos, BlockState state) {
			return super.shouldRender(level, pos, state) && isSideActive(state, getSide());
		}

		@Override
		public boolean testHit(LevelAccessor level, BlockPos pos, BlockState state, Vec3 localHit) {
			return isSideActive(state, getSide()) && super.testHit(level, pos, state, localHit);
		}

		public boolean isSideActive(BlockState state, Direction direction) {
			return true;
		}

		public Direction getSide() {
			return direction;
		}

	}

	// Catnip helpers

	/** AngleHelper.horizontalAngle: SOUTH 0, WEST 90, NORTH 180, EAST 270. */
	public static float horizontalAngle(Direction facing) {
		if (facing.getAxis()
			.isVertical())
			return 0;
		float angle = facing.toYRot();
		if (facing.getAxis() == Direction.Axis.X)
			angle = -angle;
		return angle;
	}

	/** AngleHelper.verticalAngle. */
	public static float verticalAngle(Direction facing) {
		return facing == Direction.UP ? -90 : facing == Direction.DOWN ? 90 : 0;
	}

	/** VecHelper.voxelSpace. */
	public static Vec3 voxelSpace(double x, double y, double z) {
		return new Vec3(x, y, z).scale(1 / 16f);
	}

	/** VecHelper.rotateCentered: rotates around the block centre. */
	public static Vec3 rotateCentered(Vec3 vec, double deg, Direction.Axis axis) {
		Vec3 shift = new Vec3(.5, .5, .5);
		return rotate(vec.subtract(shift), deg, axis).add(shift);
	}

	/** VecHelper.rotate. */
	public static Vec3 rotate(Vec3 vec, double deg, Direction.Axis axis) {
		if (deg == 0)
			return vec;
		if (vec == Vec3.ZERO)
			return vec;

		float angle = (float) (deg / 180f * Math.PI);
		double sin = Math.sin(angle);
		double cos = Math.cos(angle);
		double x = vec.x;
		double y = vec.y;
		double z = vec.z;

		if (axis == Direction.Axis.X)
			return new Vec3(x, y * cos - z * sin, z * cos + y * sin);
		if (axis == Direction.Axis.Y)
			return new Vec3(x * cos + z * sin, y, z * cos - x * sin);
		return new Vec3(x * cos - y * sin, y * cos + x * sin, z);
	}

}
