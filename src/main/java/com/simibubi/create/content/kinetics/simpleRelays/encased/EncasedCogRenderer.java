package com.simibubi.create.content.kinetics.simpleRelays.encased;

import java.util.ArrayList;
import java.util.List;

import org.jspecify.annotations.Nullable;

import com.mojang.blaze3d.vertex.PoseStack;
import com.simibubi.create.AllPartialModels;
import com.simibubi.create.content.kinetics.base.IRotate;
import com.simibubi.create.content.kinetics.base.KineticBlockEntityRenderer;
import com.simibubi.create.content.kinetics.base.KineticRenderState;
import com.simibubi.create.content.kinetics.simpleRelays.SimpleKineticBlockEntity;
import com.simibubi.create.content.kinetics.simpleRelays.SimpleKineticBlockEntityRenderer;

import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.block.dispatch.BlockStateModelPart;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
import net.minecraft.client.renderer.feature.ModelFeatureRenderer;
import net.minecraft.client.renderer.state.level.CameraRenderState;
import net.minecraft.core.Direction;
import net.minecraft.core.Direction.AxisDirection;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;

/**
 * Port of Create's EncasedCogRenderer: the shaftless cog turning inside the casing, plus a half shaft on each
 * side that has a shaft end. Large cogs turn their shaft halves at the plain shaft angle (see
 * {@link SimpleKineticBlockEntityRenderer#getAngleForLargeCogShaft}).
 */
public class EncasedCogRenderer extends KineticBlockEntityRenderer<SimpleKineticBlockEntity> {

	private final boolean large;

	public static EncasedCogRenderer small(BlockEntityRendererProvider.Context context) {
		return new EncasedCogRenderer(context, false);
	}

	public static EncasedCogRenderer large(BlockEntityRendererProvider.Context context) {
		return new EncasedCogRenderer(context, true);
	}

	public EncasedCogRenderer(BlockEntityRendererProvider.Context context, boolean large) {
		super(context);
		this.large = large;
	}

	public static class EncasedCogRenderState extends KineticRenderState {
		public final List<Direction> shafts = new ArrayList<>();
		public float shaftAngle;
		public @Nullable BlockStateModelPart shaftHalf;
	}

	@Override
	public KineticRenderState createRenderState() {
		return new EncasedCogRenderState();
	}

	@Override
	public void extractRenderState(SimpleKineticBlockEntity be, KineticRenderState kineticState, float partialTicks,
		Vec3 cameraPosition, ModelFeatureRenderer.@Nullable CrumblingOverlay breakProgress) {
		super.extractRenderState(be, kineticState, partialTicks, cameraPosition, breakProgress);
		EncasedCogRenderState state = (EncasedCogRenderState) kineticState;
		state.shafts.clear();
		state.shaftHalf = AllPartialModels.SHAFT_HALF.get();
		state.shaftAngle = large ? SimpleKineticBlockEntityRenderer.getAngleForLargeCogShaft(be, state.axis, partialTicks)
			: state.angle;

		BlockState blockState = be.getBlockState();
		if (be.getLevel() == null || !(blockState.getBlock() instanceof IRotate def))
			return;
		for (AxisDirection axisDirection : AxisDirection.values()) {
			Direction d = Direction.fromAxisAndDirection(state.axis, axisDirection);
			if (def.hasShaftTowards(be.getLevel(), be.getBlockPos(), blockState, d))
				state.shafts.add(d);
		}
	}

	@Override
	protected void extractModel(SimpleKineticBlockEntity be, KineticRenderState state) {
		state.renderBlockModel = false;
		state.partial = null;
		state.secondaryPart = null;
		state.staticPart = null;
		state.orientedPart = (large ? AllPartialModels.SHAFTLESS_LARGE_COGWHEEL : AllPartialModels.SHAFTLESS_COGWHEEL)
			.get(state.axis);
	}

	@Override
	public void submit(KineticRenderState kineticState, PoseStack poseStack, SubmitNodeCollector collector,
		CameraRenderState camera) {
		super.submit(kineticState, poseStack, collector, camera);
		EncasedCogRenderState state = (EncasedCogRenderState) kineticState;
		if (state.shaftHalf == null)
			return;
		for (Direction d : state.shafts) {
			poseStack.pushPose();
			rotateCentered(poseStack, state.axis, state.shaftAngle);
			submitPartial(poseStack, collector, state.shaftHalf, d, state.lightCoords);
			poseStack.popPose();
		}
	}

}
