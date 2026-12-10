package com.simibubi.create.content.kinetics.belt;

import org.jspecify.annotations.Nullable;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import com.simibubi.create.AllPartialModels;
import com.simibubi.create.AllPartialModels.Partial;
import com.simibubi.create.AllSpriteShifts;
import com.simibubi.create.content.kinetics.base.KineticBlockEntityRenderer;
import com.simibubi.create.foundation.lib.math.AngleHelper;
import com.simibubi.create.foundation.lib.render.CachedBuffers;
import com.simibubi.create.foundation.lib.render.SpriteShiftEntry;
import com.simibubi.create.foundation.lib.render.SuperByteBuffer;
import com.simibubi.create.foundation.utility.Iterate;

import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
import net.minecraft.client.renderer.blockentity.state.BlockEntityRenderState;
import net.minecraft.client.renderer.feature.ModelFeatureRenderer;
import net.minecraft.client.renderer.state.CameraRenderState;
import net.minecraft.core.Direction;
import net.minecraft.core.Direction.AxisDirection;
import net.minecraft.world.item.DyeColor;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;

/**
 * Port of Create's BeltRenderer (its non-Flywheel path): each segment draws its top and bottom belt partials with
 * the scrolling belt texture (plain or dyed, via {@link SuperByteBuffer#shiftUVScrolling}), and pulley segments
 * draw the rotating pulley. Same transforms and scroll maths as Create.
 * <p>
 * 26.1.2 / port changes: extract -> {@link BeltRenderState} -> submit; scroll and pulley angle use the port's
 * kinetic render time (game time) so they stay in step with the shafts. Items on the belt are drawn in K2.
 */
public class BeltRenderer implements BlockEntityRenderer<BeltBlockEntity, BeltRenderer.BeltRenderState> {

	public BeltRenderer(BlockEntityRendererProvider.Context context) {
	}

	public static class BeltRenderState extends BlockEntityRenderState {
		public boolean valid;
		public BlockState belt;
		public float speed;
		public float renderTime;
		public @Nullable DyeColor color;
		public boolean hasPulley;
		public Direction.Axis axis = Direction.Axis.Y;
		public float pulleyAngle;
	}

	@Override
	public BeltRenderState createRenderState() {
		return new BeltRenderState();
	}

	@Override
	public void extractRenderState(BeltBlockEntity be, BeltRenderState state, float partialTicks, Vec3 cameraPosition,
		ModelFeatureRenderer.@Nullable CrumblingOverlay breakProgress) {
		BlockEntityRenderer.super.extractRenderState(be, state, partialTicks, cameraPosition, breakProgress);
		BlockState blockState = be.getBlockState();
		state.valid = blockState.getBlock() instanceof BeltBlock;
		if (!state.valid)
			return;
		state.belt = blockState;
		state.speed = be.getSpeed();
		state.renderTime = KineticBlockEntityRenderer.getRenderTime(be.getLevel(), partialTicks);
		state.color = be.color.orElse(null);
		state.hasPulley = be.hasPulley();
		state.axis = KineticBlockEntityRenderer.getRotationAxisOf(be);
		state.pulleyAngle = KineticBlockEntityRenderer.getAngleForBe(be, be.getBlockPos(), state.axis, partialTicks);
	}

	@Override
	public void submit(BeltRenderState state, PoseStack ms, SubmitNodeCollector collector, CameraRenderState camera) {
		if (!state.valid)
			return;

		BlockState blockState = state.belt;
		BeltSlope beltSlope = blockState.getValue(BeltBlock.SLOPE);
		BeltPart part = blockState.getValue(BeltBlock.PART);
		Direction facing = blockState.getValue(BeltBlock.HORIZONTAL_FACING);
		AxisDirection axisDirection = facing.getAxisDirection();
		int light = state.lightCoords;

		boolean downward = beltSlope == BeltSlope.DOWNWARD;
		boolean upward = beltSlope == BeltSlope.UPWARD;
		boolean diagonal = downward || upward;
		boolean start = part == BeltPart.START;
		boolean end = part == BeltPart.END;
		boolean sideways = beltSlope == BeltSlope.SIDEWAYS;
		boolean alongX = facing.getAxis() == Direction.Axis.X;

		PoseStack localTransforms = new PoseStack();
		localTransforms.translate(.5f, .5f, .5f);
		localTransforms.mulPose(Axis.YP.rotationDegrees(
			AngleHelper.horizontalAngle(facing) + (upward ? 180 : 0) + (sideways ? 270 : 0)));
		localTransforms.mulPose(Axis.ZP.rotationDegrees(sideways ? 90 : 0));
		localTransforms.mulPose(Axis.XP.rotationDegrees(
			!diagonal && beltSlope != BeltSlope.HORIZONTAL ? 90 : 0));
		localTransforms.translate(-.5f, -.5f, -.5f);

		if (downward || beltSlope == BeltSlope.VERTICAL && axisDirection == AxisDirection.POSITIVE) {
			boolean b = start;
			start = end;
			end = b;
		}

		for (boolean bottom : Iterate.trueAndFalse) {
			Partial beltPartial = getBeltPartial(diagonal, start, end, bottom);
			SuperByteBuffer beltBuffer = CachedBuffers.partial(beltPartial, blockState)
				.light(light);

			SpriteShiftEntry spriteShift = getSpriteShiftEntry(state.color, diagonal, bottom);

			// UV shift
			float speed = state.speed;
			if (speed != 0 || state.color != null) {
				float time = state.renderTime * axisDirection.getStep();
				if (diagonal && (downward ^ alongX) || !sideways && !diagonal && alongX
					|| sideways && axisDirection == AxisDirection.NEGATIVE)
					speed = -speed;

				float scrollMult = diagonal ? 3f / 8f : 0.5f;
				float spriteSize = spriteShift.getTarget()
					.getV1()
					- spriteShift.getTarget()
						.getV0();

				double scroll = speed * time / (31.5 * 16) + (bottom ? 0.5 : 0.0);
				scroll = scroll - Math.floor(scroll);
				scroll = scroll * spriteSize * scrollMult;

				beltBuffer.shiftUVScrolling(spriteShift, (float) scroll);
			}

			beltBuffer.transform(localTransforms)
				.submit(ms, collector);

			// Diagonal belts do not have a separate bottom model
			if (diagonal)
				break;
		}

		if (state.hasPulley) {
			Direction dir = sideways ? Direction.UP : facing.getClockWise();
			SuperByteBuffer pulley = CachedBuffers.partial(AllPartialModels.BELT_PULLEY, blockState)
				.rotateCentered(state.pulleyAngle, state.axis)
				.center();
			if (dir.getAxis() == Direction.Axis.X)
				pulley.rotateYDegrees(90);
			if (dir.getAxis() == Direction.Axis.Y)
				pulley.rotateXDegrees(90);
			pulley.rotateXDegrees(90)
				.uncenter()
				.light(light)
				.submit(ms, collector);
		}
	}

	public static SpriteShiftEntry getSpriteShiftEntry(@Nullable DyeColor color, boolean diagonal, boolean bottom) {
		if (color != null) {
			return (diagonal ? AllSpriteShifts.DYED_DIAGONAL_BELTS
				: bottom ? AllSpriteShifts.DYED_OFFSET_BELTS : AllSpriteShifts.DYED_BELTS).get(color);
		} else
			return diagonal ? AllSpriteShifts.BELT_DIAGONAL
				: bottom ? AllSpriteShifts.BELT_OFFSET : AllSpriteShifts.BELT;
	}

	public static Partial getBeltPartial(boolean diagonal, boolean start, boolean end, boolean bottom) {
		if (diagonal) {
			if (start)
				return AllPartialModels.BELT_DIAGONAL_START;
			if (end)
				return AllPartialModels.BELT_DIAGONAL_END;
			return AllPartialModels.BELT_DIAGONAL_MIDDLE;
		} else if (bottom) {
			if (start)
				return AllPartialModels.BELT_START_BOTTOM;
			if (end)
				return AllPartialModels.BELT_END_BOTTOM;
			return AllPartialModels.BELT_MIDDLE_BOTTOM;
		} else {
			if (start)
				return AllPartialModels.BELT_START;
			if (end)
				return AllPartialModels.BELT_END;
			return AllPartialModels.BELT_MIDDLE;
		}
	}

}
