package com.simibubi.create.content.contraptions.bearing;

import org.jspecify.annotations.Nullable;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import com.simibubi.create.AllPartialModels;
import com.simibubi.create.content.kinetics.base.KineticBlockEntity;
import com.simibubi.create.content.kinetics.base.KineticBlockEntityRenderer;
import com.simibubi.create.content.kinetics.base.KineticRenderState;
import com.simibubi.create.foundation.lib.math.AngleHelper;

import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.block.dispatch.BlockStateModelPart;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
import net.minecraft.client.renderer.feature.ModelFeatureRenderer;
import net.minecraft.client.renderer.state.level.CameraRenderState;
import net.minecraft.core.Direction;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.phys.Vec3;

/**
 * Port of Create's BearingRenderer (C1a): the back shaft half turns with the kinetic network, the top plate turns
 * with the bearing's (interpolated) angle around its facing axis. 26.1.2 extract / submit split; the plate is Create's
 * {@code bearing/top} (or {@code top_wooden} for the windmill bearing) partial, oriented as Create's
 * {@code rotateCentered} calls do.
 */
public class BearingRenderer<T extends KineticBlockEntity & IBearingBlockEntity> extends KineticBlockEntityRenderer<T> {

	public static class State extends KineticRenderState {
		public @Nullable BlockStateModelPart top;
		public Direction facing = Direction.UP;
		/** Bearing angle in radians. */
		public float topAngle;
	}

	public BearingRenderer(BlockEntityRendererProvider.Context context) {
		super(context);
	}

	@Override
	public KineticRenderState createRenderState() {
		return new State();
	}

	@Override
	public void extractRenderState(T be, KineticRenderState renderState, float partialTicks, Vec3 cameraPosition,
		ModelFeatureRenderer.@Nullable CrumblingOverlay breakProgress) {
		super.extractRenderState(be, renderState, partialTicks, cameraPosition, breakProgress);
		State state = (State) renderState;
		state.facing = be.getBlockState()
			.getValue(BlockStateProperties.FACING);
		state.top = (be.isWoodenTop() ? AllPartialModels.BEARING_TOP_WOODEN : AllPartialModels.BEARING_TOP).get();
		// Create: be.getInterpolatedAngle(partialTicks - 1), in degrees
		state.topAngle = (float) (be.getInterpolatedAngle(partialTicks - 1) / 180 * Math.PI);
	}

	@Override
	protected void extractModel(T be, KineticRenderState state) {
		super.extractModel(be, state);
		// Create's getRotatedModel: the shaft half pointing out of the back
		state.renderBlockModel = false;
		state.partial = AllPartialModels.SHAFT_HALF.get();
		state.partialFacing = be.getBlockState()
			.getValue(BlockStateProperties.FACING)
			.getOpposite();
	}

	@Override
	public void submit(KineticRenderState kineticState, PoseStack poseStack, SubmitNodeCollector collector,
		CameraRenderState camera) {
		super.submit(kineticState, poseStack, collector, camera);
		State state = (State) kineticState;
		if (state.top == null)
			return;

		Direction facing = state.facing;
		poseStack.pushPose();
		// Create: kineticRotationTransform(top, be, facing axis, angle), then the two orienting rotations
		rotateCentered(poseStack, facing.getAxis(), state.topAngle);
		poseStack.translate(.5f, .5f, .5f);
		if (facing.getAxis()
			.isHorizontal())
			poseStack.mulPose(Axis.YP.rotation(AngleHelper.rad(AngleHelper.horizontalAngle(facing.getOpposite()))));
		poseStack.mulPose(Axis.XP.rotation(AngleHelper.rad(-90 - AngleHelper.verticalAngle(facing))));
		poseStack.translate(-.5f, -.5f, -.5f);
		submitPart(poseStack, collector, state.top, state.lightCoords);
		poseStack.popPose();
	}

}
