package com.simibubi.create.content.kinetics.fan;

import org.jspecify.annotations.Nullable;

import com.mojang.blaze3d.vertex.PoseStack;
import com.simibubi.create.AllPartialModels;
import com.simibubi.create.content.kinetics.base.KineticBlockEntityRenderer;
import com.simibubi.create.content.kinetics.base.KineticRenderState;

import net.minecraft.client.renderer.LevelRenderer;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.block.dispatch.BlockStateModelPart;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
import net.minecraft.client.renderer.feature.ModelFeatureRenderer;
import net.minecraft.client.renderer.state.level.CameraRenderState;
import net.minecraft.core.Direction;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.Vec3;

/**
 * Port of Create's EncasedFanRenderer: a half shaft at the back turning with the network and the propeller
 * turning 5x faster (clamped to 80..1280 RPM-equivalent), each lit from the block on its side (the fan itself
 * is a full block with no light inside).
 */
public class EncasedFanRenderer extends KineticBlockEntityRenderer<EncasedFanBlockEntity> {

	public EncasedFanRenderer(BlockEntityRendererProvider.Context context) {
		super(context);
	}

	public static class FanRenderState extends KineticRenderState {
		public Direction facing = Direction.NORTH;
		public float fanAngle;
		public int lightBehind;
		public int lightInFront;
		public @Nullable BlockStateModelPart shaftHalf;
		public @Nullable BlockStateModelPart propeller;
	}

	@Override
	public KineticRenderState createRenderState() {
		return new FanRenderState();
	}

	@Override
	public void extractRenderState(EncasedFanBlockEntity be, KineticRenderState kineticState, float partialTicks,
		Vec3 cameraPosition, ModelFeatureRenderer.@Nullable CrumblingOverlay breakProgress) {
		super.extractRenderState(be, kineticState, partialTicks, cameraPosition, breakProgress);
		FanRenderState state = (FanRenderState) kineticState;
		state.facing = be.getBlockState()
			.getValue(EncasedFanBlock.FACING);
		state.shaftHalf = AllPartialModels.SHAFT_HALF.get();
		state.propeller = AllPartialModels.ENCASED_FAN_INNER.get();

		if (be.getLevel() != null) {
			state.lightBehind = LevelRenderer.getLightCoords(be.getLevel(), be.getBlockPos()
				.relative(state.facing.getOpposite()));
			state.lightInFront = LevelRenderer.getLightCoords(be.getLevel(), be.getBlockPos()
				.relative(state.facing));
		}

		float time = getRenderTime(be.getLevel(), partialTicks);
		float speed = be.getSpeed() * 5;
		if (speed > 0)
			speed = Mth.clamp(speed, 80, 64 * 20);
		if (speed < 0)
			speed = Mth.clamp(speed, -64 * 20, -80);
		float angle = (time * speed * 3 / 10f) % 360;
		state.fanAngle = angle / 180f * (float) Math.PI;
	}

	@Override
	protected void extractModel(EncasedFanBlockEntity be, KineticRenderState state) {
		state.renderBlockModel = false;
		state.partial = null;
		state.orientedPart = null;
		state.secondaryPart = null;
		state.staticPart = null;
	}

	@Override
	public void submit(KineticRenderState kineticState, PoseStack poseStack, SubmitNodeCollector collector,
		CameraRenderState camera) {
		FanRenderState state = (FanRenderState) kineticState;
		Direction back = state.facing.getOpposite();
		if (state.shaftHalf != null) {
			poseStack.pushPose();
			rotateCentered(poseStack, state.axis, state.angle);
			submitPartial(poseStack, collector, state.shaftHalf, back, state.lightBehind);
			poseStack.popPose();
		}
		if (state.propeller != null) {
			poseStack.pushPose();
			rotateCentered(poseStack, state.axis, state.fanAngle);
			submitPartial(poseStack, collector, state.propeller, back, state.lightInFront);
			poseStack.popPose();
		}
	}

}
