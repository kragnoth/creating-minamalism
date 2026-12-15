package com.simibubi.create.content.kinetics.saw;

import org.joml.Matrix4f;
import org.jspecify.annotations.Nullable;

import com.mojang.blaze3d.vertex.PoseStack;
import com.simibubi.create.AllPartialModels;
import com.simibubi.create.AllPartialModels.Partial;
import com.simibubi.create.content.contraptions.behaviour.MovementContext;
import com.simibubi.create.content.contraptions.render.actor.MovementRenderBehaviour;
import com.simibubi.create.content.contraptions.render.actor.MovementRenderState;
import com.simibubi.create.content.kinetics.base.KineticBlockEntityRenderer;
import com.simibubi.create.foundation.lib.math.AngleHelper;
import com.simibubi.create.foundation.lib.math.VecHelper;
import com.simibubi.create.foundation.lib.render.CachedBuffers;
import com.simibubi.create.foundation.lib.render.SuperByteBuffer;

import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;

/**
 * Saw blade (and shaft) of a mechanical saw on a contraption. Port of Create's {@code SawRenderer.renderInContraption}
 * in the shape of Create-Fly's {@code SawMovementRenderBehaviour}, without the Flywheel visual. Client only.
 * <p>
 * The blade animates through its active / inactive partial (the active model scrolls its texture), not by turning.
 * Like Create-Fly without Flywheel, the shaft is drawn here too, static apart from the usual rotation offset: on a
 * contraption the block model carries no shaft, the block entity renderer does.
 */
public class SawMovementRenderBehaviour implements MovementRenderBehaviour {

	@Override
	public @Nullable MovementRenderState getRenderState(MovementContext context, PoseStack.Pose transform,
		Matrix4f worldMatrix, int light) {
		BlockState state = context.state;
		Direction facing = state.getValue(SawBlock.FACING);

		Vec3 facingVec = Vec3.atLowerCornerOf(facing.getUnitVec3i());
		facingVec = context.rotation.apply(facingVec);
		Direction closestToFacing = Direction.getApproximateNearest(facingVec.x, facingVec.y, facingVec.z);
		boolean horizontal = closestToFacing.getAxis()
			.isHorizontal();
		boolean backwards = VecHelper.isVecPointingTowards(context.relativeMotion, facing.getOpposite());
		boolean moving = context.getAnimationSpeed() != 0;
		boolean shouldAnimate =
			(context.contraption.stalled && horizontal) || (!context.contraption.stalled && !backwards && moving);

		Partial blade;
		float zRot = 0;
		if (SawBlock.isHorizontal(state)) {
			blade = shouldAnimate ? AllPartialModels.SAW_BLADE_HORIZONTAL_ACTIVE
				: AllPartialModels.SAW_BLADE_HORIZONTAL_INACTIVE;
		} else {
			blade = shouldAnimate ? AllPartialModels.SAW_BLADE_VERTICAL_ACTIVE
				: AllPartialModels.SAW_BLADE_VERTICAL_INACTIVE;
			if (state.getValue(SawBlock.AXIS_ALONG_FIRST_COORDINATE))
				zRot = AngleHelper.rad(90);
		}

		Direction.Axis shaftAxis = ((SawBlock) state.getBlock()).getRotationAxis(state);
		float shaftAngle = AngleHelper.rad(KineticBlockEntityRenderer.rotationOffset(state, shaftAxis, context.localPos));

		return new SawState(state, blade, facing, zRot, shaftAxis, shaftAngle, context.localPos, transform, light);
	}

	private record SawState(BlockState state, Partial blade, Direction facing, float zRot, Direction.Axis shaftAxis,
		float shaftAngle, BlockPos pos, PoseStack.Pose transform, int light) implements MovementRenderState {

		@Override
		public void submit(PoseStack matrices, SubmitNodeCollector collector) {
			float yRot = AngleHelper.rad(AngleHelper.horizontalAngle(facing));
			float xRot = AngleHelper.rad(AngleHelper.verticalAngle(facing));
			CachedBuffers.partial(blade, state)
				.transform(transform)
				.translate(pos)
				.center()
				.rotateY(yRot)
				.rotateX(xRot)
				.rotateZ(zRot)
				.uncenter()
				.light(light)
				.submit(matrices, collector);

			SuperByteBuffer shaft = facing.getAxis()
				.isHorizontal()
					? CachedBuffers.partialFacing(AllPartialModels.SHAFT_HALF, state, facing.getOpposite())
					: CachedBuffers.block(KineticBlockEntityRenderer.shaft(shaftAxis));
			shaft.transform(transform)
				.translate(pos)
				.rotateCentered(shaftAngle, shaftAxis)
				.light(light)
				.submit(matrices, collector);
		}
	}

}
