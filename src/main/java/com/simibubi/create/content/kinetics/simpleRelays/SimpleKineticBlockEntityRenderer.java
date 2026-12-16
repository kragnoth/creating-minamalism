package com.simibubi.create.content.kinetics.simpleRelays;

import com.simibubi.create.AllPartialModels;
import com.simibubi.create.content.kinetics.base.KineticBlockEntityRenderer;
import com.simibubi.create.content.kinetics.base.KineticRenderState;

import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction.Axis;

import com.simibubi.create.content.decoration.bracket.BracketRenderer;
import java.util.ArrayList;
import java.util.List;
import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.block.dispatch.BlockStateModelPart;
import net.minecraft.client.renderer.state.level.CameraRenderState;
/**
 * Port of Create's BracketedKineticBlockEntityRenderer (minus brackets).
 * <p>
 * Large cogs offset their teeth by 11.25 degrees so they mesh, but their shaft must
 * stay in step with neighbouring shafts. So a large cog is drawn as two parts: the
 * shaftless cog with the cog angle, and the cog's shaft with the plain shaft angle.
 */
public class SimpleKineticBlockEntityRenderer extends KineticBlockEntityRenderer<SimpleKineticBlockEntity> {

	public SimpleKineticBlockEntityRenderer(BlockEntityRendererProvider.Context context) {
		super(context);
	}

	/** D7: the shaft's render state also carries its bracket's model parts. */
	public static class BracketedRenderState extends KineticRenderState {
		public final List<BlockStateModelPart> brackets = new ArrayList<>();
	}

	@Override
	public KineticRenderState createRenderState() {
		return new BracketedRenderState();
	}

	@Override
	public void submit(KineticRenderState state, PoseStack poseStack, SubmitNodeCollector collector,
		CameraRenderState camera) {
		super.submit(state, poseStack, collector, camera);
		if (state instanceof BracketedRenderState b)
			for (BlockStateModelPart part : b.brackets)
				submitPart(poseStack, collector, part, state.lightCoords);
	}

	@Override
	protected void extractModel(SimpleKineticBlockEntity be, KineticRenderState state) {
		if (state instanceof BracketedRenderState b) {
			b.brackets.clear();
			BracketRenderer.addParts(be, b.brackets);
		}
		if (!ICogWheel.isLargeCog(be.getBlockState())) {
			super.extractModel(be, state);
			return;
		}

		state.renderBlockModel = false;
		state.partial = null;
		state.orientedPart = AllPartialModels.SHAFTLESS_LARGE_COGWHEEL.get(state.axis);
		state.secondaryPart = AllPartialModels.COGWHEEL_SHAFT.get(state.axis);
		state.secondaryAngle = getAngleForLargeCogShaft(be, state.axis, state.partialTicks);
	}

	public static float getAngleForLargeCogShaft(SimpleKineticBlockEntity be, Axis axis, float partialTicks) {
		BlockPos pos = be.getBlockPos();
		float offset = getShaftAngleOffset(axis, pos);
		float time = getRenderTime(be.getLevel(), partialTicks);
		return ((time * be.getSpeed() * 3f / 10 + offset) % 360) / 180 * (float) Math.PI;
	}

	public static float getShaftAngleOffset(Axis axis, BlockPos pos) {
		return shouldOffset(axis, pos) ? 22.5f : 0;
	}

}
