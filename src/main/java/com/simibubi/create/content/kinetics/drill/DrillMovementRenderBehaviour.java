package com.simibubi.create.content.kinetics.drill;

import org.joml.Matrix4f;
import org.jspecify.annotations.Nullable;

import com.mojang.blaze3d.vertex.PoseStack;
import com.simibubi.create.AllPartialModels;
import com.simibubi.create.content.contraptions.behaviour.MovementContext;
import com.simibubi.create.content.contraptions.render.actor.MovementRenderBehaviour;
import com.simibubi.create.content.contraptions.render.actor.MovementRenderState;
import com.simibubi.create.foundation.lib.animation.AnimationTickHolder;
import com.simibubi.create.foundation.lib.math.AngleHelper;
import com.simibubi.create.foundation.lib.math.VecHelper;
import com.simibubi.create.foundation.lib.render.CachedBuffers;

import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.level.block.state.BlockState;

/**
 * Spinning head of a mechanical drill on a contraption. Port of Create's {@code DrillRenderer.renderInContraption}
 * in the shape of Create-Fly's {@code DrillMovementRenderBehaviour}, without the Flywheel visual. Client only.
 * <p>
 * The head turns while the contraption moves with the drill's face leading, or is stalled (the same speed rule as
 * Create); the angle follows the frame's render time, so it is smooth and needs no per-drill state.
 */
public class DrillMovementRenderBehaviour implements MovementRenderBehaviour {

	@Override
	public @Nullable MovementRenderState getRenderState(MovementContext context, PoseStack.Pose transform,
		Matrix4f worldMatrix, int light) {
		BlockState state = context.state;
		Direction facing = state.getValue(DrillBlock.FACING);
		float speed =
			context.contraption.stalled || !VecHelper.isVecPointingTowards(context.relativeMotion, facing.getOpposite())
				? context.getAnimationSpeed()
				: 0;
		float time = AnimationTickHolder.getRenderTime() / 20;
		float angle = AngleHelper.rad((time * speed) % 360);
		return new DrillState(state, facing, angle, context.localPos, transform, light);
	}

	private record DrillState(BlockState state, Direction facing, float angle, BlockPos pos, PoseStack.Pose transform,
		int light) implements MovementRenderState {

		@Override
		public void submit(PoseStack matrices, SubmitNodeCollector collector) {
			CachedBuffers.partial(AllPartialModels.DRILL_HEAD, state)
				.transform(transform)
				.translate(pos)
				.center()
				.rotateY(AngleHelper.rad(AngleHelper.horizontalAngle(facing)))
				.rotateX(AngleHelper.rad(AngleHelper.verticalAngle(facing)))
				.rotateZ(angle)
				.uncenter()
				.light(light)
				.submit(matrices, collector);
		}
	}

}
