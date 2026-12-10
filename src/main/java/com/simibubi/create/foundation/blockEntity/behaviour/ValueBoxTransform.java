package com.simibubi.create.foundation.blockEntity.behaviour;

import java.util.function.Function;

import org.jspecify.annotations.Nullable;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.datafixers.util.Pair;
import com.mojang.math.Axis;
import com.simibubi.create.foundation.lib.math.AngleHelper;
import com.simibubi.create.foundation.lib.math.VecHelper;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.level.LevelAccessor;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.phys.Vec3;

/**
 * Port of Create's ValueBoxTransform (API unchanged): where a behaviour's value box sits on its block, how it is
 * rotated, and the hit test for interacting with it. The static angle/vector helpers below delegate to
 * {@code foundation.lib} (our Catnip replacement) and are kept so existing call sites stay unchanged.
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
		return AngleHelper.horizontalAngle(facing);
	}

	/** AngleHelper.verticalAngle. */
	public static float verticalAngle(Direction facing) {
		return AngleHelper.verticalAngle(facing);
	}

	/** VecHelper.voxelSpace. */
	public static Vec3 voxelSpace(double x, double y, double z) {
		return VecHelper.voxelSpace(x, y, z);
	}

	/** VecHelper.rotateCentered: rotates around the block centre. */
	public static Vec3 rotateCentered(Vec3 vec, double deg, Direction.Axis axis) {
		return VecHelper.rotateCentered(vec, deg, axis);
	}

	/** VecHelper.rotate. */
	public static Vec3 rotate(Vec3 vec, double deg, Direction.Axis axis) {
		return VecHelper.rotate(vec, deg, axis);
	}

}
