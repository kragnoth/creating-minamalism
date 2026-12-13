package com.simibubi.create.content.kinetics.steamEngine;

import com.mojang.blaze3d.vertex.PoseStack;
import com.simibubi.create.foundation.blockEntity.behaviour.ValueBoxTransform;

import com.mojang.math.Axis;
import com.simibubi.create.foundation.lib.math.Pointing;
import com.simibubi.create.foundation.lib.math.VecHelper;
import com.simibubi.create.foundation.lib.math.AngleHelper;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.level.LevelAccessor;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;

/**
 * Port of Create's SteamEngineValueBox. 26.1.2 / port changes: Flywheel's {@code TransformStack} turns are plain
 * {@code PoseStack.mulPose} calls; {@code Pointing} is the port's Catnip replacement.
 */
public class SteamEngineValueBox extends ValueBoxTransform.Sided {

	@Override
	public boolean isSideActive(BlockState state, Direction side) {
		Direction engineFacing = SteamEngineBlock.getFacing(state);
		if (engineFacing.getAxis() == side.getAxis())
			return false;

		float roll = 0;
		for (Pointing p : Pointing.values())
			if (p.getCombinedDirection(engineFacing) == side)
				roll = p.getXRotation();
		if (engineFacing == Direction.UP)
			roll += 180;

		boolean recessed = roll % 180 == 0;
		if (engineFacing.getAxis() == Direction.Axis.Y)
			recessed ^= state.getValue(SteamEngineBlock.FACING)
				.getAxis() == Direction.Axis.X;

		return !recessed;
	}

	@Override
	public Vec3 getLocalOffset(LevelAccessor level, BlockPos pos, BlockState state) {
		Direction side = getSide();
		Direction engineFacing = SteamEngineBlock.getFacing(state);

		float roll = 0;
		for (Pointing p : Pointing.values())
			if (p.getCombinedDirection(engineFacing) == side)
				roll = p.getXRotation();
		if (engineFacing == Direction.UP)
			roll += 180;

		float horizontalAngle = AngleHelper.horizontalAngle(engineFacing);
		float verticalAngle = AngleHelper.verticalAngle(engineFacing);
		Vec3 local = VecHelper.voxelSpace(8, 14.5, 9);

		local = VecHelper.rotateCentered(local, roll, Direction.Axis.Z);
		local = VecHelper.rotateCentered(local, horizontalAngle, Direction.Axis.Y);
		local = VecHelper.rotateCentered(local, verticalAngle, Direction.Axis.X);

		return local;
	}

	@Override
	public void rotate(LevelAccessor level, BlockPos pos, BlockState state, PoseStack ms) {
		Direction facing = SteamEngineBlock.getFacing(state);

		if (facing.getAxis() == Direction.Axis.Y) {
			super.rotate(level, pos, state, ms);
			return;
		}

		float roll = 0;
		for (Pointing p : Pointing.values())
			if (p.getCombinedDirection(facing) == getSide())
				roll = p.getXRotation();

		float yRot = AngleHelper.horizontalAngle(facing) + (facing == Direction.DOWN ? 180 : 0);
		ms.mulPose(Axis.YP.rotationDegrees(yRot));
		ms.mulPose(Axis.XP.rotationDegrees(facing == Direction.DOWN ? -90 : 90));
		ms.mulPose(Axis.YP.rotationDegrees(roll));
	}

	@Override
	protected Vec3 getSouthLocation() {
		return Vec3.ZERO;
	}

}
