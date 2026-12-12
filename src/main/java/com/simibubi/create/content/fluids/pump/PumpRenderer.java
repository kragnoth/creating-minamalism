package com.simibubi.create.content.fluids.pump;

import java.util.ArrayList;
import java.util.List;

import org.jspecify.annotations.Nullable;

import com.mojang.blaze3d.vertex.PoseStack;
import com.simibubi.create.AllPartialModels;
import com.simibubi.create.content.fluids.PipeAttachmentRenderer;
import com.simibubi.create.content.kinetics.base.KineticBlockEntityRenderer;
import com.simibubi.create.content.kinetics.base.KineticRenderState;

import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.block.dispatch.BlockStateModelPart;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
import net.minecraft.client.renderer.feature.ModelFeatureRenderer;
import net.minecraft.client.renderer.state.level.CameraRenderState;
import net.minecraft.world.phys.Vec3;

/**
 * Port of Create's PumpRenderer: the cog turns with the pump's speed, facing the pump's front. Also draws the drain
 * attachments of its ends (Create bakes those into the model).
 */
public class PumpRenderer extends KineticBlockEntityRenderer<PumpBlockEntity> {

	public PumpRenderer(BlockEntityRendererProvider.Context context) {
		super(context);
	}

	public static class PumpRenderState extends KineticRenderState {
		public final List<BlockStateModelPart> attachments = new ArrayList<>();
	}

	@Override
	public KineticRenderState createRenderState() {
		return new PumpRenderState();
	}

	@Override
	protected void extractModel(PumpBlockEntity be, KineticRenderState state) {
		super.extractModel(be, state);
		state.renderBlockModel = false;
		state.partial = AllPartialModels.MECHANICAL_PUMP_COG.get();
		state.partialFacing = be.getBlockState()
			.getValue(PumpBlock.FACING);
	}

	@Override
	public void extractRenderState(PumpBlockEntity be, KineticRenderState state, float partialTicks,
		Vec3 cameraPosition, ModelFeatureRenderer.@Nullable CrumblingOverlay breakProgress) {
		super.extractRenderState(be, state, partialTicks, cameraPosition, breakProgress);
		if (state instanceof PumpRenderState pumpState)
			PipeAttachmentRenderer.extract(be, pumpState.attachments);
	}

	@Override
	public void submit(KineticRenderState state, PoseStack poseStack, SubmitNodeCollector collector,
		CameraRenderState camera) {
		super.submit(state, poseStack, collector, camera);
		if (state instanceof PumpRenderState pumpState)
			PipeAttachmentRenderer.submit(pumpState.attachments, poseStack, collector, state.lightCoords);
	}

}
