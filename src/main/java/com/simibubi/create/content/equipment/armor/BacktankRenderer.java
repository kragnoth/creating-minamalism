package com.simibubi.create.content.equipment.armor;

import org.jspecify.annotations.Nullable;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import com.simibubi.create.AllBlocks;
import com.simibubi.create.AllPartialModels;
import com.simibubi.create.content.kinetics.base.KineticBlockEntityRenderer;
import com.simibubi.create.content.kinetics.base.KineticRenderState;
import com.simibubi.create.foundation.lib.math.AngleHelper;

import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
import net.minecraft.client.renderer.feature.ModelFeatureRenderer;
import net.minecraft.client.renderer.state.level.CameraRenderState;
import net.minecraft.client.renderer.block.dispatch.BlockStateModelPart;
import net.minecraft.core.Direction;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;

/**
 * Port of Create's BacktankRenderer (E1): the shaft input on top turns with the kinetic network, and the cogs on the
 * back spin at a quarter of the speed around their own pivot. The tank body is the block's own (chunk) model.
 * 26.1.2 extract / submit split, written like the port's BearingRenderer.
 */
public class BacktankRenderer extends KineticBlockEntityRenderer<BacktankBlockEntity> {

	public static class State extends KineticRenderState {
		public @Nullable BlockStateModelPart cogs;
		public Direction facing = Direction.NORTH;
		/** Cog angle in degrees. */
		public float cogAngle;
	}

	public BacktankRenderer(BlockEntityRendererProvider.Context context) {
		super(context);
	}

	@Override
	public KineticRenderState createRenderState() {
		return new State();
	}

	@Override
	public void extractRenderState(BacktankBlockEntity be, KineticRenderState renderState, float partialTicks,
		Vec3 cameraPosition, ModelFeatureRenderer.@Nullable CrumblingOverlay breakProgress) {
		super.extractRenderState(be, renderState, partialTicks, cameraPosition, breakProgress);
		State state = (State) renderState;
		BlockState blockState = be.getBlockState();
		state.facing = blockState.getValue(BacktankBlock.HORIZONTAL_FACING);
		state.cogs = getCogsModel(blockState).get();
		// Create: be.getSpeed() / 4f * AnimationTickHolder.getRenderTime(level) % 360
		state.cogAngle = be.getSpeed() / 4f * getRenderTime(be.getLevel(), partialTicks) % 360;
	}

	@Override
	protected void extractModel(BacktankBlockEntity be, KineticRenderState state) {
		super.extractModel(be, state);
		// the body is the chunk model; only the shaft input turns with the network (around Y)
		state.renderBlockModel = false;
		state.orientedPart = getShaftModel(be.getBlockState()).get();
	}

	@Override
	public void submit(KineticRenderState kineticState, PoseStack poseStack, SubmitNodeCollector collector,
		CameraRenderState camera) {
		super.submit(kineticState, poseStack, collector, camera);
		State state = (State) kineticState;
		if (state.cogs == null)
			return;

		// Create: center().rotateYDegrees(180 + horizontalAngle(facing)).uncenter()
		//   .translate(0, 6.5 / 16, 11 / 16).rotate(rad(cogAngle), EAST).translate(0, -6.5 / 16, -11 / 16)
		poseStack.pushPose();
		poseStack.translate(.5f, .5f, .5f);
		poseStack.mulPose(Axis.YP.rotationDegrees(180 + AngleHelper.horizontalAngle(state.facing)));
		poseStack.translate(-.5f, -.5f, -.5f);
		poseStack.translate(0, 6.5f / 16, 11f / 16);
		poseStack.mulPose(Axis.XP.rotationDegrees(state.cogAngle));
		poseStack.translate(0, -6.5f / 16, -11f / 16);
		submitPart(poseStack, collector, state.cogs, state.lightCoords);
		poseStack.popPose();
	}

	public static AllPartialModels.Partial getCogsModel(BlockState state) {
		if (state.is(AllBlocks.NETHERITE_BACKTANK.get()))
			return AllPartialModels.NETHERITE_BACKTANK_COGS;
		return AllPartialModels.COPPER_BACKTANK_COGS;
	}

	public static AllPartialModels.Partial getShaftModel(BlockState state) {
		if (state.is(AllBlocks.NETHERITE_BACKTANK.get()))
			return AllPartialModels.NETHERITE_BACKTANK_SHAFT;
		return AllPartialModels.COPPER_BACKTANK_SHAFT;
	}
}
