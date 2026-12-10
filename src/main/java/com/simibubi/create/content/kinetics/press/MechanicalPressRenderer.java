package com.simibubi.create.content.kinetics.press;

import com.simibubi.create.AllBlocks;
import com.simibubi.create.AllPartialModels;
import com.simibubi.create.content.kinetics.base.HorizontalKineticBlock;
import com.simibubi.create.content.kinetics.base.KineticBlockEntityRenderer;
import com.simibubi.create.content.kinetics.base.KineticRenderState;
import com.simibubi.create.content.kinetics.simpleRelays.ShaftBlock;

import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;

/**
 * Port of Create's MechanicalPressRenderer: a rotating shaft plus the head partial, moved
 * down by the pressing animation. The casing is the normal block model.
 */
public class MechanicalPressRenderer extends KineticBlockEntityRenderer<MechanicalPressBlockEntity> {

	public MechanicalPressRenderer(BlockEntityRendererProvider.Context context) {
		super(context);
	}

	@Override
	public AABB getRenderBoundingBox(MechanicalPressBlockEntity be) {
		return new AABB(be.getBlockPos()).expandTowards(0, -1.5, 0)
			.expandTowards(0, 1, 0);
	}

	@Override
	protected void extractModel(MechanicalPressBlockEntity be, KineticRenderState state) {
		super.extractModel(be, state);
		BlockState blockState = be.getBlockState();
		PressingBehaviour pressing = be.getPressingBehaviour();
		state.staticPart = AllPartialModels.MECHANICAL_PRESS_HEAD.get(blockState.getValue(HorizontalKineticBlock.HORIZONTAL_FACING));
		state.staticPartDrop = pressing.getRenderedHeadOffset(state.partialTicks) * pressing.mode.headOffset;
	}

	@Override
	protected BlockState getRenderedBlockState(MechanicalPressBlockEntity be) {
		return AllBlocks.SHAFT.get()
			.defaultBlockState()
			.setValue(ShaftBlock.AXIS, getRotationAxisOf(be));
	}

}
