package com.simibubi.create.content.fluids.hosePulley;

import com.simibubi.create.AllPartialModels;
import com.simibubi.create.AllPartialModels.Partial;
import com.simibubi.create.AllSpriteShifts;
import com.simibubi.create.content.contraptions.pulley.AbstractPulleyRenderer;
import com.simibubi.create.foundation.lib.render.CachedBuffers;
import com.simibubi.create.foundation.lib.render.SpriteShiftEntry;
import com.simibubi.create.foundation.lib.render.SuperByteBuffer;

import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
import net.minecraft.core.Direction.Axis;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;

/** Port of Create's HosePulleyRenderer (F1); see {@link AbstractPulleyRenderer} for the 26.1.2 changes. */
public class HosePulleyRenderer extends AbstractPulleyRenderer<HosePulleyBlockEntity> {

	public HosePulleyRenderer(BlockEntityRendererProvider.Context context) {
		super(context, AllPartialModels.HOSE_HALF, AllPartialModels.HOSE_HALF_MAGNET);
	}

	@Override
	protected Axis getShaftAxis(HosePulleyBlockEntity be) {
		return be.getBlockState()
			.getValue(HosePulleyBlock.HORIZONTAL_FACING)
			.getClockWise()
			.getAxis();
	}

	@Override
	protected Partial getCoil() {
		return AllPartialModels.HOSE_COIL;
	}

	@Override
	protected SuperByteBuffer renderRope(BlockState pulleyState) {
		return CachedBuffers.partial(AllPartialModels.HOSE, pulleyState);
	}

	@Override
	protected SuperByteBuffer renderMagnet(BlockState pulleyState) {
		return CachedBuffers.partial(AllPartialModels.HOSE_MAGNET, pulleyState);
	}

	@Override
	protected float getOffset(HosePulleyBlockEntity be, float partialTicks) {
		return be.getInterpolatedOffset(partialTicks);
	}

	@Override
	protected SpriteShiftEntry getCoilShift() {
		return AllSpriteShifts.HOSE_PULLEY_COIL;
	}

	@Override
	protected boolean isRunning(HosePulleyBlockEntity be) {
		return true;
	}

	@Override
	public AABB getRenderBoundingBox(HosePulleyBlockEntity be) {
		return be.getRenderBoundingBox();
	}
}
