package com.simibubi.create.content.kinetics.motor;

import com.simibubi.create.AllPartialModels;
import com.simibubi.create.content.kinetics.base.KineticBlockEntityRenderer;
import com.simibubi.create.content.kinetics.base.KineticRenderState;

import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;

/**
 * Port of Create's CreativeMotorRenderer: only the shaft half rotates, the motor body is
 * part of the normal chunk mesh.
 */
public class CreativeMotorRenderer extends KineticBlockEntityRenderer<CreativeMotorBlockEntity> {

	public CreativeMotorRenderer(BlockEntityRendererProvider.Context context) {
		super(context);
	}

	@Override
	protected void extractModel(CreativeMotorBlockEntity be, KineticRenderState state) {
		state.renderBlockModel = false;
		state.partial = AllPartialModels.SHAFT_HALF.get();
		state.partialFacing = be.getBlockState()
			.getValue(CreativeMotorBlock.FACING);
	}

}
