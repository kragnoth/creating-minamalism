package com.simibubi.create.content.kinetics.millstone;

import com.simibubi.create.AllPartialModels;
import com.simibubi.create.content.kinetics.base.KineticBlockEntityRenderer;
import com.simibubi.create.content.kinetics.base.KineticRenderState;

import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
import net.minecraft.core.Direction;

/** Port of Create's MillstoneRenderer: only the inner cog (partial {@code millstone/inner}) turns. */
public class MillstoneRenderer extends KineticBlockEntityRenderer<MillstoneBlockEntity> {

	public MillstoneRenderer(BlockEntityRendererProvider.Context context) {
		super(context);
	}

	@Override
	protected void extractModel(MillstoneBlockEntity be, KineticRenderState state) {
		state.orientedPart = null;
		state.secondaryPart = null;
		state.staticPart = null;
		state.renderBlockModel = false;
		state.partial = AllPartialModels.MILLSTONE_COG.get();
		state.partialFacing = Direction.SOUTH; // unrotated
	}

}
