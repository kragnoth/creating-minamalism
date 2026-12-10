package com.simibubi.create.content.kinetics.gauge;

import java.util.ArrayList;
import java.util.List;

import org.jspecify.annotations.Nullable;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import com.simibubi.create.AllBlocks;
import com.simibubi.create.AllPartialModels;
import com.simibubi.create.content.kinetics.base.KineticBlockEntityRenderer;
import com.simibubi.create.content.kinetics.base.KineticRenderState;
import com.simibubi.create.content.kinetics.simpleRelays.ShaftBlock;

import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.block.dispatch.BlockStateModelPart;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
import net.minecraft.client.renderer.feature.ModelFeatureRenderer;
import net.minecraft.client.renderer.state.level.CameraRenderState;
import net.minecraft.core.Direction;
import net.minecraft.util.Mth;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;

/**
 * Port of Create's GaugeRenderer: the rotating shaft (ShaftRenderer), plus the gauge head and the dial on
 * every face that shows one. Head and dial are authored on the east face and turned to each face around Y;
 * the dial pivots at 5.75 px and turns 90 degrees per full dial.
 */
public class GaugeRenderer extends KineticBlockEntityRenderer<GaugeBlockEntity> {

	private static final float DIAL_PIVOT = 5.75f / 16;

	protected final GaugeBlock.Type type;

	public static GaugeRenderer speed(BlockEntityRendererProvider.Context context) {
		return new GaugeRenderer(context, GaugeBlock.Type.SPEED);
	}

	public static GaugeRenderer stress(BlockEntityRendererProvider.Context context) {
		return new GaugeRenderer(context, GaugeBlock.Type.STRESS);
	}

	protected GaugeRenderer(BlockEntityRendererProvider.Context context, GaugeBlock.Type type) {
		super(context);
		this.type = type;
	}

	public static class GaugeRenderState extends KineticRenderState {
		public final List<Direction> faces = new ArrayList<>();
		public float progress;
		public @Nullable BlockStateModelPart head;
		public @Nullable BlockStateModelPart dial;
	}

	@Override
	public KineticRenderState createRenderState() {
		return new GaugeRenderState();
	}

	@Override
	public void extractRenderState(GaugeBlockEntity be, KineticRenderState kineticState, float partialTicks,
		Vec3 cameraPosition, ModelFeatureRenderer.@Nullable CrumblingOverlay breakProgress) {
		super.extractRenderState(be, kineticState, partialTicks, cameraPosition, breakProgress);
		GaugeRenderState state = (GaugeRenderState) kineticState;
		state.faces.clear();
		state.head = (type == GaugeBlock.Type.SPEED ? AllPartialModels.GAUGE_HEAD_SPEED
			: AllPartialModels.GAUGE_HEAD_STRESS).get();
		state.dial = AllPartialModels.GAUGE_DIAL.get();
		state.progress = Mth.lerp(partialTicks, be.prevDialState, be.dialState);

		BlockState gaugeState = be.getBlockState();
		if (be.getLevel() == null || !(gaugeState.getBlock() instanceof GaugeBlock gauge))
			return;
		for (Direction facing : Direction.values())
			if (gauge.shouldRenderHeadOnFace(be.getLevel(), be.getBlockPos(), gaugeState, facing))
				state.faces.add(facing);
	}

	@Override
	protected BlockState getRenderedBlockState(GaugeBlockEntity be) {
		return AllBlocks.SHAFT.get()
			.defaultBlockState()
			.setValue(ShaftBlock.AXIS, getRotationAxisOf(be));
	}

	@Override
	public void submit(KineticRenderState kineticState, PoseStack poseStack, SubmitNodeCollector collector,
		CameraRenderState camera) {
		super.submit(kineticState, poseStack, collector, camera);
		GaugeRenderState state = (GaugeRenderState) kineticState;
		if (state.head == null || state.dial == null)
			return;

		for (Direction facing : state.faces) {
			poseStack.pushPose();
			// Catnip rotateCentered((-toYRot - 90) deg, UP)
			poseStack.translate(.5f, .5f, .5f);
			poseStack.mulPose(Axis.YP.rotationDegrees(-facing.toYRot() - 90));
			poseStack.translate(-.5f, -.5f, -.5f);

			submitPart(poseStack, collector, state.head, state.lightCoords);

			poseStack.translate(0, DIAL_PIVOT, DIAL_PIVOT);
			poseStack.mulPose(Axis.XP.rotation((float) (Math.PI / 2 * -state.progress)));
			poseStack.translate(0, -DIAL_PIVOT, -DIAL_PIVOT);
			submitPart(poseStack, collector, state.dial, state.lightCoords);
			poseStack.popPose();
		}
	}

}
