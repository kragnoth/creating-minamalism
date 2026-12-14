package com.simibubi.create.content.kinetics.crank;

import static net.minecraft.world.level.block.state.properties.BlockStateProperties.FACING;

import org.jspecify.annotations.Nullable;

import com.mojang.blaze3d.vertex.PoseStack;
import com.simibubi.create.AllPartialModels;
import com.simibubi.create.content.kinetics.base.KineticBlockEntityRenderer;
import com.simibubi.create.content.kinetics.base.KineticRenderState;
import com.simibubi.create.foundation.lib.math.AngleHelper;

import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.block.dispatch.BlockStateModelPart;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
import net.minecraft.client.renderer.state.level.CameraRenderState;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.core.Direction;

/**
 * Port of Create's HandCrankRenderer (also renders valve handles). 26.1.2: extract / render state / submit, no
 * Flywheel visual. The rotating shaft is the block's own model on the kinetic angle ({@code shouldRenderShaft});
 * the handle turns at the block entity's independent angle: the crank's {@code hand_crank/handle} partial facing
 * away from the crank, or for a valve handle its whole block model (Create's {@code getRenderedHandle}).
 */
public class HandCrankRenderer extends KineticBlockEntityRenderer<HandCrankBlockEntity> {

	public static class State extends KineticRenderState {
		public float handleAngle;
		public Direction facing = Direction.UP;
		public boolean valve;
		public @Nullable BlockStateModelPart handle;
	}

	public HandCrankRenderer(BlockEntityRendererProvider.Context context) {
		super(context);
	}

	@Override
	public KineticRenderState createRenderState() {
		return new State();
	}

	@Override
	protected void extractModel(HandCrankBlockEntity be, KineticRenderState kineticState) {
		super.extractModel(be, kineticState);
		State state = (State) kineticState;
		state.facing = be.getBlockState()
			.getValue(FACING);
		state.handleAngle = AngleHelper.rad(be.getIndependentAngle(state.partialTicks));
		state.valve = be instanceof ValveHandleBlockEntity;
		state.handle = state.valve ? null : AllPartialModels.HAND_CRANK_HANDLE.get();
		// The block model is the shaft (crank) or the handle itself (valve): drawn on the kinetic angle only when
		// the shaft shows, otherwise on the handle angle in submit.
		state.renderBlockModel = be.shouldRenderShaft();
	}

	@Override
	public void submit(KineticRenderState kineticState, PoseStack ms, SubmitNodeCollector collector,
		CameraRenderState camera) {
		super.submit(kineticState, ms, collector, camera);
		State state = (State) kineticState;

		ms.pushPose();
		rotateCentered(ms, state.facing.getAxis(), state.handleAngle);
		if (state.valve)
			state.model.submit(ms, collector, state.lightCoords, OverlayTexture.NO_OVERLAY, 0);
		else if (state.handle != null)
			submitPartial(ms, collector, state.handle, state.facing.getOpposite(), state.lightCoords);
		ms.popPose();
	}

}
