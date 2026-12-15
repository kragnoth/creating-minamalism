package com.simibubi.create.content.kinetics.deployer;

import static com.simibubi.create.content.kinetics.base.DirectionalAxisKineticBlock.AXIS_ALONG_FIRST_COORDINATE;
import static com.simibubi.create.content.kinetics.base.DirectionalKineticBlock.FACING;

import java.util.Locale;

import org.joml.Matrix4f;
import org.jspecify.annotations.Nullable;

import com.mojang.blaze3d.vertex.PoseStack;
import com.simibubi.create.AllBlocks;
import com.simibubi.create.AllPartialModels;
import com.simibubi.create.content.contraptions.behaviour.MovementContext;
import com.simibubi.create.content.contraptions.render.actor.MovementRenderBehaviour;
import com.simibubi.create.content.contraptions.render.actor.MovementRenderState;
import com.simibubi.create.content.kinetics.base.IRotate;
import com.simibubi.create.content.kinetics.deployer.DeployerBlockEntity.Mode;
import com.simibubi.create.foundation.lib.animation.AnimationTickHolder;
import com.simibubi.create.foundation.lib.math.AngleHelper;
import com.simibubi.create.foundation.lib.math.VecHelper;
import com.simibubi.create.foundation.lib.render.CachedBuffers;

import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.util.Mth;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;

/**
 * Shaft, pole and hand of a deployer on a contraption. Port of Create's {@code DeployerRenderer.renderInContraption}
 * in the shape of Create-Fly's {@code DeployerMovementRenderBehaviour}, without the Flywheel visual. Client only.
 * <p>
 * Reads the same keys as Create so C2d's {@code DeployerMovementBehaviour} needs no render change: the hand pose from
 * {@code context.blockEntityData} {@code "Mode"}, the extension from {@code context.position} / {@code motion} and
 * {@code context.data} {@code "StationaryTimer"}. Until something writes those the arm just follows the contraption's
 * motion (or bobs when stalled / without a position), and the pole and hand are drawn.
 * <p>
 * Port notes: the cached {@code SuperByteBuffer}s are shared and reset by every submit (see
 * {@link MovementRenderState}), so the state holds plain data and {@link #submit} builds the three buffers one after
 * the other, each with the full transform chain; Create-Fly's {@code copyTransform} between them is the repeated
 * prefix. The hand pose is Create's {@code getHandPose(mode)} (punch -> punching, use -> pointing: a contraption's
 * deployer holds no item), kept here so {@code DeployerRenderer} stays untouched. Light is the plain value the
 * contraption's blocks use, as in the drill's behaviour.
 */
public class DeployerMovementRenderBehaviour implements MovementRenderBehaviour {

	@Override
	public @Nullable MovementRenderState getRenderState(MovementContext context, PoseStack.Pose transform,
		Matrix4f worldMatrix, int light) {
		BlockState blockState = context.state;
		Direction facing = blockState.getValue(FACING);
		AllPartialModels.Partial handPose = getHandPose(readMode(context));

		float speed = context.getAnimationSpeed();
		if (context.contraption.stalled)
			speed = 0;

		double factor;
		if (context.contraption.stalled || context.position == null || context.data.contains("StationaryTimer")) {
			factor = Mth.sin(AnimationTickHolder.getRenderTime() * .5f) * .25f + .25f;
		} else {
			Vec3 center = VecHelper.getCenterOf(BlockPos.containing(context.position));
			double distance = context.position.distanceTo(center);
			double nextDistance = context.position.add(context.motion)
				.distanceTo(center);
			factor = .5f - Mth.clamp(Mth.lerp(AnimationTickHolder.getPartialTicks(), distance, nextDistance), 0, 1);
		}
		Vec3 offset = context.disabled ? Vec3.ZERO
			: Vec3.atLowerCornerOf(facing.getUnitVec3i())
				.scale(factor);

		Direction.Axis axis = Direction.Axis.Y;
		if (blockState.getBlock() instanceof IRotate def)
			axis = def.getRotationAxis(blockState);

		float time = AnimationTickHolder.getRenderTime(context.world) / 20;
		float angle = AngleHelper.rad((time * speed) % 360);
		float yRot = axis == Direction.Axis.Z ? AngleHelper.rad(90) : 0;
		float zRot = axis.isHorizontal() ? AngleHelper.rad(90) : 0;

		float upAngle = AngleHelper.rad(AngleHelper.horizontalAngle(facing));
		float eastAngle = AngleHelper.rad(facing == Direction.UP ? 270 : facing == Direction.DOWN ? 90 : 0);
		boolean axisAlongFirst = blockState.getValue(AXIS_ALONG_FIRST_COORDINATE);
		float southAngle = AngleHelper.rad((axisAlongFirst ^ facing.getAxis() == Direction.Axis.Z) ? 90 : 0);

		return new DeployerState(blockState, handPose, context.localPos, transform, light, offset, angle, yRot, zRot,
			upAngle, eastAngle, southAngle);
	}

	/** Create's {@code NBTHelper.readEnum(blockEntityData, "Mode", Mode.class)}: by name, the first constant if absent. */
	private static Mode readMode(MovementContext context) {
		if (context.blockEntityData == null)
			return Mode.PUNCH;
		String name = context.blockEntityData.getStringOr("Mode", "");
		try {
			return Mode.valueOf(name.toUpperCase(Locale.ROOT));
		} catch (IllegalArgumentException e) {
			return Mode.values()[0];
		}
	}

	/** Create's {@code DeployerRenderer.getHandPose(mode)}. */
	private static AllPartialModels.Partial getHandPose(Mode mode) {
		return mode == Mode.PUNCH ? AllPartialModels.DEPLOYER_HAND_PUNCHING : AllPartialModels.DEPLOYER_HAND_POINTING;
	}

	private record DeployerState(BlockState state, AllPartialModels.Partial handPose, BlockPos pos,
		PoseStack.Pose transform, int light, Vec3 offset, float angle, float yRot, float zRot, float upAngle,
		float eastAngle, float southAngle) implements MovementRenderState {

		@Override
		public void submit(PoseStack matrices, SubmitNodeCollector collector) {
			// shaft: at the block, turned onto the rotation axis, spinning about its own Y axis
			CachedBuffers.block(AllBlocks.SHAFT.get()
				.defaultBlockState())
				.transform(transform)
				.translate(pos)
				.center()
				.rotateY(yRot)
				.rotateZ(zRot)
				.uncenter()
				.rotateCentered(angle, Direction.UP)
				.light(light)
				.submit(matrices, collector);

			// pole: pushed out by the arm's extension, turned to face (then about SOUTH for the axis order)
			CachedBuffers.partial(AllPartialModels.DEPLOYER_POLE, state)
				.transform(transform)
				.translate(pos)
				.translate(offset)
				.rotateCentered(upAngle, Direction.UP)
				.rotateCentered(eastAngle, Direction.EAST)
				.rotateCentered(southAngle, Direction.SOUTH)
				.light(light)
				.submit(matrices, collector);

			// hand: same chain without the SOUTH turn
			CachedBuffers.partial(handPose, state)
				.transform(transform)
				.translate(pos)
				.translate(offset)
				.rotateCentered(upAngle, Direction.UP)
				.rotateCentered(eastAngle, Direction.EAST)
				.light(light)
				.submit(matrices, collector);
		}
	}

}
