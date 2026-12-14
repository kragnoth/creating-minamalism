package com.simibubi.create.content.kinetics.speedController;

import org.jspecify.annotations.Nullable;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import com.simibubi.create.AllPartialModels;
import com.simibubi.create.content.kinetics.base.KineticBlockEntityRenderer;
import com.simibubi.create.content.kinetics.base.KineticRenderState;

import net.minecraft.client.renderer.LevelRenderer;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.block.dispatch.BlockStateModelPart;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
import net.minecraft.client.renderer.state.level.CameraRenderState;
import net.minecraft.core.Direction;
import net.minecraft.world.level.block.state.BlockState;

/**
 * Port of Create's SpeedControllerRenderer: the shaft through the controller turns with the network; while a large
 * cogwheel sits on top, the bracket is drawn above (lit by the block above). 26.1.2: extract / render state /
 * submit, no Flywheel; the value box is drawn by the shared {@code ScrollValueRenderer} (Create's
 * SmartBlockEntityRenderer part).
 */
public class SpeedControllerRenderer extends KineticBlockEntityRenderer<SpeedControllerBlockEntity> {

	public static class State extends KineticRenderState {
		public @Nullable BlockStateModelPart bracket;
		public boolean alongX;
		public int bracketLight;
	}

	public SpeedControllerRenderer(BlockEntityRendererProvider.Context context) {
		super(context);
	}

	@Override
	public KineticRenderState createRenderState() {
		return new State();
	}

	@Override
	protected BlockState getRenderedBlockState(SpeedControllerBlockEntity be) {
		return shaft(getRotationAxisOf(be));
	}

	@Override
	protected void extractModel(SpeedControllerBlockEntity be, KineticRenderState kineticState) {
		super.extractModel(be, kineticState);
		State state = (State) kineticState;
		state.bracket = null;
		if (!be.hasBracket || be.getLevel() == null)
			return;
		state.bracket = AllPartialModels.SPEED_CONTROLLER_BRACKET.get();
		state.alongX = be.getBlockState()
			.getValue(SpeedControllerBlock.HORIZONTAL_AXIS) == Direction.Axis.X;
		state.bracketLight = LevelRenderer.getLightCoords(be.getLevel(), be.getBlockPos()
			.above());
	}

	@Override
	public void submit(KineticRenderState kineticState, PoseStack ms, SubmitNodeCollector collector,
		CameraRenderState camera) {
		super.submit(kineticState, ms, collector, camera);
		State state = (State) kineticState;
		if (state.bracket == null)
			return;

		ms.pushPose();
		ms.translate(0, 1, 0);
		ms.translate(.5f, .5f, .5f);
		ms.mulPose(Axis.YP.rotation((float) (state.alongX ? Math.PI : Math.PI / 2)));
		ms.translate(-.5f, -.5f, -.5f);
		submitPart(ms, collector, state.bracket, state.bracketLight);
		ms.popPose();
	}

}
