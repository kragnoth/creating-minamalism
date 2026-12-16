package com.simibubi.create.content.processing.burner;

import org.joml.Matrix4f;
import org.jspecify.annotations.Nullable;

import com.mojang.blaze3d.vertex.PoseStack;
import com.simibubi.create.AllPartialModels;
import com.simibubi.create.AllPartialModels.Partial;
import com.simibubi.create.content.contraptions.behaviour.MovementContext;
import com.simibubi.create.content.contraptions.render.actor.MovementRenderBehaviour;
import com.simibubi.create.content.contraptions.render.actor.MovementRenderState;
import com.simibubi.create.content.processing.burner.BlazeBurnerBlock.HeatLevel;
import com.simibubi.create.foundation.lib.animation.AnimationTickHolder;
import com.simibubi.create.foundation.lib.math.AngleHelper;
import com.simibubi.create.foundation.lib.render.CachedBuffers;

import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.util.LightCoordsUtil;
import net.minecraft.util.Mth;
import net.minecraft.world.level.block.state.BlockState;

/**
 * Head, goggles and rods of a blaze burner on a contraption. Port of Create's
 * {@code BlazeBurnerRenderer.renderInContraption} (head at animation 0, no flame, as in Create) in the shape of the
 * drill's render behaviour, without a Flywheel visual. The head angle is the lerped value
 * {@link BlazeBurnerMovementBehaviour} keeps in {@code context.temporaryData}. The train conductor hat is not ported.
 * Client only.
 */
public class BlazeBurnerMovementRenderBehaviour implements MovementRenderBehaviour {

	@Override
	public @Nullable MovementRenderState getRenderState(MovementContext context, PoseStack.Pose transform,
		Matrix4f worldMatrix, int light) {
		BlockState state = context.state;
		HeatLevel heatLevel = BlazeBurnerBlock.getHeatLevelOf(state);
		if (heatLevel == HeatLevel.NONE)
			return null;
		if (!heatLevel.isAtLeast(HeatLevel.FADING))
			heatLevel = HeatLevel.FADING;

		float angle = AngleHelper.rad(BlazeBurnerMovementBehaviour.getHeadAngle(context)
			.getValue(AnimationTickHolder.getPartialTicks()));
		boolean goggles = context.blockEntityData != null && context.blockEntityData.contains("Goggles");
		return new BurnerState(state, heatLevel, angle, goggles, context.hashCode(), context.localPos, transform,
			AnimationTickHolder.getRenderTime());
	}

	private record BurnerState(BlockState state, HeatLevel heatLevel, float angle, boolean goggles, int hash,
		BlockPos pos, PoseStack.Pose transform, float time) implements MovementRenderState {

		@Override
		public void submit(PoseStack matrices, SubmitNodeCollector collector) {
			float renderTick = time + (hash % 13) * 16f;
			float offsetMult = 64;
			float offset = Mth.sin((float) ((renderTick / 16f) % (2 * Math.PI))) / offsetMult;
			float offset1 = Mth.sin((float) ((renderTick / 16f + Math.PI) % (2 * Math.PI))) / offsetMult;
			float offset2 = Mth.sin((float) ((renderTick / 16f + Math.PI / 2) % (2 * Math.PI))) / offsetMult;
			float headY = offset;

			Partial blazeModel = BlazeBurnerRenderer.getBlazeModel(heatLevel, false);
			CachedBuffers.partial(blazeModel, state)
				.transform(transform)
				.translate(pos)
				.translate(0, headY, 0)
				.rotateCentered(angle, Direction.UP)
				.light(LightCoordsUtil.FULL_BRIGHT)
				.submit(matrices, collector);

			if (goggles) {
				Partial gogglesModel = blazeModel == AllPartialModels.BLAZE_INERT ? AllPartialModels.BLAZE_GOGGLES_SMALL
					: AllPartialModels.BLAZE_GOGGLES;
				CachedBuffers.partial(gogglesModel, state)
					.transform(transform)
					.translate(pos)
					.translate(0, headY + 8 / 16f, 0)
					.rotateCentered(angle, Direction.UP)
					.light(LightCoordsUtil.FULL_BRIGHT)
					.submit(matrices, collector);
			}

			boolean seething = heatLevel == HeatLevel.SEETHING;
			Partial rods = seething ? AllPartialModels.BLAZE_BURNER_SUPER_RODS : AllPartialModels.BLAZE_BURNER_RODS;
			Partial rods2 =
				seething ? AllPartialModels.BLAZE_BURNER_SUPER_RODS_2 : AllPartialModels.BLAZE_BURNER_RODS_2;
			CachedBuffers.partial(rods, state)
				.transform(transform)
				.translate(pos)
				.translate(0, offset1 + .125f, 0)
				.light(LightCoordsUtil.FULL_BRIGHT)
				.submit(matrices, collector);
			CachedBuffers.partial(rods2, state)
				.transform(transform)
				.translate(pos)
				.translate(0, offset2 - 3 / 16f, 0)
				.light(LightCoordsUtil.FULL_BRIGHT)
				.submit(matrices, collector);
		}
	}

}
