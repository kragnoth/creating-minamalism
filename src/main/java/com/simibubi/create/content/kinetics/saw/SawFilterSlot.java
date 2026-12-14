package com.simibubi.create.content.kinetics.saw;

import org.jspecify.annotations.Nullable;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import com.simibubi.create.foundation.blockEntity.behaviour.ValueBoxTransform;
import com.simibubi.create.foundation.lib.math.VecHelper;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.level.LevelAccessor;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;

/** Port of Create's SawFilterSlot. Port change: Flywheel's TransformStack rotations are plain PoseStack rotations. */
public class SawFilterSlot extends ValueBoxTransform {

	@Override
	public @Nullable Vec3 getLocalOffset(LevelAccessor level, BlockPos pos, BlockState state) {
		if (state.getValue(SawBlock.FACING) != Direction.UP)
			return null;
		int offset = state.getValue(SawBlock.FLIPPED) ? -3 : 3;
		Vec3 x = VecHelper.voxelSpace(8, 12.5f, 8 + offset);
		Vec3 z = VecHelper.voxelSpace(8 + offset, 12.5f, 8);
		return state.getValue(SawBlock.AXIS_ALONG_FIRST_COORDINATE) ? z : x;
	}

	@Override
	public void rotate(LevelAccessor level, BlockPos pos, BlockState state, PoseStack ms) {
		int yRot = (state.getValue(SawBlock.AXIS_ALONG_FIRST_COORDINATE) ? 90 : 0)
			+ (state.getValue(SawBlock.FLIPPED) ? 0 : 180);
		ms.mulPose(Axis.YP.rotationDegrees(yRot));
		ms.mulPose(Axis.XP.rotationDegrees(90));
	}

}
