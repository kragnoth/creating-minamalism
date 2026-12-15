package com.simibubi.create.content.kinetics.drill;

import com.simibubi.create.content.kinetics.base.KineticRenderState;
import com.simibubi.create.AllPartialModels;
import com.simibubi.create.content.kinetics.base.KineticBlockEntityRenderer;

import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;

/**
 * Port of Create's DrillRenderer: the drill head turns with the drill. 26.1.2: extract -> submit through
 * {@link KineticBlockEntityRenderer} with the head as a facing partial (Create's {@code partialFacing}).
 * On contraptions the head is drawn by {@link DrillMovementRenderBehaviour}.
 */
public class DrillRenderer extends KineticBlockEntityRenderer<DrillBlockEntity> {

	public DrillRenderer(BlockEntityRendererProvider.Context context) {
		super(context);
	}

	@Override
	protected void extractModel(DrillBlockEntity be, KineticRenderState state) {
		super.extractModel(be, state);
		state.renderBlockModel = false;
		state.partial = AllPartialModels.DRILL_HEAD.get();
		state.partialFacing = be.getBlockState()
			.getValue(DrillBlock.FACING);
	}
}
