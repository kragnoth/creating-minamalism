package com.simibubi.create.content.logistics.funnel;

import org.jspecify.annotations.Nullable;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import com.simibubi.create.AllPartialModels;
import com.simibubi.create.foundation.lib.math.AngleHelper;
import com.simibubi.create.foundation.lib.math.VecHelper;
import com.simibubi.create.foundation.lib.render.CachedBuffers;

import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
import net.minecraft.client.renderer.blockentity.state.BlockEntityRenderState;
import net.minecraft.client.renderer.feature.ModelFeatureRenderer;
import net.minecraft.client.renderer.state.level.CameraRenderState;
import net.minecraft.core.Direction;
import net.minecraft.util.Mth;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;

/**
 * Port of Create's FunnelRenderer (with Create's FlapStuffs): the four flap segments of a sideways funnel, swinging
 * when items pass. The filter slot is drawn by the shared FilteringRenderer.
 */
public class FunnelRenderer implements BlockEntityRenderer<FunnelBlockEntity, FunnelRenderer.State> {

	public static final int FLAP_COUNT = 4;
	public static final float X_OFFSET = 0.075f / 16f;
	public static final float SEGMENT_STEP = -3.05f / 16f;
	public static final Vec3 FUNNEL_PIVOT = VecHelper.voxelSpace(0, 10, 9.5f);

	public FunnelRenderer(BlockEntityRendererProvider.Context context) {}

	public static class State extends BlockEntityRenderState {
		public boolean hasFlap;
		public boolean funnelBlock;
		public @Nullable BlockState state;
		public Direction facing = Direction.NORTH;
		public float flap;
		public float flapOffset;
	}

	@Override
	public State createRenderState() {
		return new State();
	}

	@Override
	public void extractRenderState(FunnelBlockEntity be, State state, float partialTicks, Vec3 cameraPosition,
		ModelFeatureRenderer.@Nullable CrumblingOverlay breakProgress) {
		BlockEntityRenderer.super.extractRenderState(be, state, partialTicks, cameraPosition, breakProgress);
		state.hasFlap = be.hasFlap();
		if (!state.hasFlap)
			return;
		BlockState blockState = be.getBlockState();
		state.state = blockState;
		state.funnelBlock = blockState.getBlock() instanceof FunnelBlock;
		state.facing = AbstractFunnelBlock.getFunnelFacing(blockState);
		state.flap = be.flap.getValue(partialTicks);
		state.flapOffset = -be.getFlapOffset();
	}

	@Override
	public void submit(State state, PoseStack ms, SubmitNodeCollector collector, CameraRenderState camera) {
		if (!state.hasFlap || state.state == null)
			return;
		AllPartialModels.Partial partial = state.funnelBlock ? AllPartialModels.FUNNEL_FLAP
			: AllPartialModels.BELT_FUNNEL_FLAP;

		float horizontalAngle = AngleHelper.horizontalAngle(state.facing.getOpposite());
		ms.pushPose();
		ms.translate(.5f, .5f, .5f);
		ms.mulPose(Axis.YP.rotationDegrees(horizontalAngle));
		ms.translate(-.5f, -.5f, -.5f);
		ms.translate(X_OFFSET, 0, state.flapOffset);

		for (int segment = 0; segment < FLAP_COUNT; segment++) {
			ms.pushPose();
			ms.translate(FUNNEL_PIVOT.x, FUNNEL_PIVOT.y, FUNNEL_PIVOT.z);
			ms.mulPose(Axis.XP.rotationDegrees(flapAngle(state.flap, segment)));
			ms.translate(-FUNNEL_PIVOT.x, -FUNNEL_PIVOT.y, -FUNNEL_PIVOT.z);
			CachedBuffers.partial(partial, state.state)
				.light(state.lightCoords)
				.submit(ms, collector);
			ms.popPose();
			ms.translate(SEGMENT_STEP, 0, 0);
		}
		ms.popPose();
	}

	public static float flapAngle(float flapness, int segment) {
		float intensity = segment == 3 ? 1.5f : segment + 1;
		float abs = Math.abs(flapness);
		float flapAngle = Mth.sin((float) ((1 - abs) * Math.PI * intensity)) * 30 * flapness;
		if (flapness < 0)
			flapAngle *= .5f;
		return flapAngle;
	}

}
