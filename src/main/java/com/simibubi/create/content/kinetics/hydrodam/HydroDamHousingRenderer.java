package com.simibubi.create.content.kinetics.hydrodam;

import com.simibubi.create.AllBlocks;
import com.simibubi.create.content.kinetics.base.KineticBlockEntityRenderer;
import com.simibubi.create.content.kinetics.simpleRelays.ShaftBlock;

import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
import net.minecraft.world.level.block.state.BlockState;

/**
 * Renders a normal Create shaft through the centre of the housing master cell, like Create's machines with a
 * shaft inside. It shows in the groove on the upstream face and through the holes in the two end faces.
 */
public class HydroDamHousingRenderer extends KineticBlockEntityRenderer<HydroDamHousingBlockEntity> {

	public HydroDamHousingRenderer(BlockEntityRendererProvider.Context context) {
		super(context);
	}

	@Override
	protected BlockState getRenderedBlockState(HydroDamHousingBlockEntity be) {
		return AllBlocks.SHAFT.get()
			.defaultBlockState()
			.setValue(ShaftBlock.AXIS, getRotationAxisOf(be));
	}

}
