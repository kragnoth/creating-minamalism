package com.simibubi.create.content.fluids.pipes;

import java.util.ArrayList;
import java.util.List;

import org.jspecify.annotations.Nullable;

import com.mojang.blaze3d.vertex.PoseStack;
import com.simibubi.create.content.fluids.FluidTransportBehaviour;
import com.simibubi.create.content.fluids.PipeAttachmentRenderer;
import com.simibubi.create.content.fluids.PipeConnection.Flow;
import com.simibubi.create.foundation.blockEntity.behaviour.BlockEntityBehaviour;
import com.simibubi.create.foundation.lib.render.FluidRenderer;
import com.simibubi.create.foundation.utility.Iterate;

import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.block.dispatch.BlockStateModelPart;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
import net.minecraft.client.renderer.blockentity.state.BlockEntityRenderState;
import net.minecraft.client.renderer.feature.ModelFeatureRenderer;
import net.minecraft.client.renderer.state.level.CameraRenderState;
import net.minecraft.core.Direction;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.fluids.FluidStack;

/**
 * Port of Create's TransparentStraightPipeRenderer on the 26.1.2 render-state pipeline: inside a glass pipe, each
 * side's flow is drawn as a stream of fluid growing from the side towards the middle (inbound) or from the middle
 * out (outbound) with the flow's progress. Also draws the pipe's attachments (Create bakes those into the model).
 */
public class TransparentStraightPipeRenderer
	implements BlockEntityRenderer<StraightPipeBlockEntity, TransparentStraightPipeRenderer.State> {

	public TransparentStraightPipeRenderer(BlockEntityRendererProvider.Context context) {}

	public record Stream(FluidStack fluid, Direction side, float progress, boolean inbound) {
	}

	public static class State extends BlockEntityRenderState {
		public final List<Stream> streams = new ArrayList<>();
		public final List<BlockStateModelPart> attachments = new ArrayList<>();
	}

	@Override
	public State createRenderState() {
		return new State();
	}

	@Override
	public void extractRenderState(StraightPipeBlockEntity be, State state, float partialTicks, Vec3 cameraPosition,
		ModelFeatureRenderer.@Nullable CrumblingOverlay breakProgress) {
		BlockEntityRenderer.super.extractRenderState(be, state, partialTicks, cameraPosition, breakProgress);
		state.streams.clear();
		PipeAttachmentRenderer.extract(be, state.attachments);

		FluidTransportBehaviour pipe = be.getBehaviour(FluidTransportBehaviour.TYPE);
		if (pipe == null)
			return;

		for (Direction side : Iterate.directions) {
			Flow flow = pipe.getFlow(side);
			if (flow == null)
				continue;
			FluidStack fluidStack = flow.fluid;
			if (fluidStack.isEmpty() || flow.progress == null)
				continue;

			float value = flow.progress.getValue(partialTicks);
			boolean inbound = flow.inbound;
			if (value == 1) {
				if (inbound) {
					Flow opposite = pipe.getFlow(side.getOpposite());
					if (opposite == null)
						value -= 1e-6f;
				} else {
					FluidTransportBehaviour adjacent = BlockEntityBehaviour.get(be.getLevel(), be.getBlockPos()
						.relative(side), FluidTransportBehaviour.TYPE);
					if (adjacent == null)
						value -= 1e-6f;
					else {
						Flow other = adjacent.getFlow(side.getOpposite());
						if (other == null || !other.inbound && !other.complete)
							value -= 1e-6f;
					}
				}
			}

			state.streams.add(new Stream(fluidStack.copy(), side, value, inbound));
		}
	}

	@Override
	public void submit(State state, PoseStack ms, SubmitNodeCollector collector, CameraRenderState camera) {
		for (Stream stream : state.streams)
			FluidRenderer.renderFluidStream(stream.fluid(), stream.side(), 3 / 16f, stream.progress(), stream.inbound(),
				ms, collector, state.lightCoords);
		PipeAttachmentRenderer.submit(state.attachments, ms, collector, state.lightCoords);
	}

}
