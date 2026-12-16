package com.simibubi.create.content.fluids;

import java.util.List;

import com.mojang.blaze3d.vertex.PoseStack;
import com.simibubi.create.AllPartialModels;
import com.simibubi.create.content.fluids.FluidTransportBehaviour.AttachmentTypes;
import com.simibubi.create.content.fluids.FluidTransportBehaviour.AttachmentTypes.ComponentPartials;
import com.simibubi.create.content.fluids.pipes.FluidPipeBlock;
import com.simibubi.create.content.kinetics.base.KineticBlockEntityRenderer;
import com.simibubi.create.foundation.blockEntity.SmartBlockEntity;
import com.simibubi.create.foundation.utility.Iterate;

import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.block.dispatch.BlockStateModelPart;
import net.minecraft.core.Direction;

import com.simibubi.create.content.decoration.bracket.BracketRenderer;
/**
 * Port replacement for Create's PipeAttachmentModel: instead of adding the rim / connection / drain parts (and the
 * casing of pipe junctions) to the baked block model through model data, the pipe, glass pipe and pump renderers
 * collect them here and submit them as block model parts. Same parts, same choice of parts
 * ({@link FluidTransportBehaviour#getRenderedRimAttachment}). Not ported: brackets.
 */
public class PipeAttachmentRenderer {

	/** Adds the attachment parts of {@code be} (and the junction casing for pipes that need it) to {@code parts}. */
	public static void extract(SmartBlockEntity be, List<BlockStateModelPart> parts) {
		parts.clear();
		FluidTransportBehaviour transport = be.getBehaviour(FluidTransportBehaviour.TYPE);
		if (transport == null || be.getLevel() == null)
			return;
		AttachmentTypes[] attachments = transport.getCachedRimAttachments();
		for (Direction d : Iterate.directions) {
			AttachmentTypes type = attachments[d.get3DDataValue()];
			for (ComponentPartials partial : type.partials) {
				BlockStateModelPart part = AllPartialModels.PIPE_ATTACHMENTS.get(partial)
					.get(d)
					.get();
				if (part != null)
					parts.add(part);
			}
		}
		BracketRenderer.addParts(be, parts); // D7: Create's PipeAttachmentModel bracket
		if (FluidPipeBlock.shouldDrawCasing(be.getLevel(), be.getBlockPos(), be.getBlockState())) {
			BlockStateModelPart casing = AllPartialModels.FLUID_PIPE_CASING.get();
			if (casing != null)
				parts.add(casing);
		}
	}

	public static void submit(List<BlockStateModelPart> parts, PoseStack ms, SubmitNodeCollector collector, int light) {
		for (BlockStateModelPart part : parts)
			KineticBlockEntityRenderer.submitPart(ms, collector, part, light);
	}

}
