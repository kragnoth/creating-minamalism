package com.simibubi.create.content.fluids.tank;

import org.jspecify.annotations.Nullable;

import com.mojang.blaze3d.vertex.PoseStack;
import com.simibubi.create.AllPartialModels;
import com.simibubi.create.foundation.lib.animation.LerpedFloat;
import com.simibubi.create.foundation.lib.render.CachedBuffers;
import com.simibubi.create.foundation.lib.render.FluidRenderer;
import com.simibubi.create.foundation.utility.Iterate;

import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
import net.minecraft.client.renderer.blockentity.state.BlockEntityRenderState;
import net.minecraft.client.renderer.feature.ModelFeatureRenderer;
import net.minecraft.client.renderer.state.level.CameraRenderState;
import net.minecraft.core.Direction;
import net.minecraft.util.Mth;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.fluids.FluidStack;

/**
 * Port of Create's FluidTankRenderer on the 26.1.2 render-state pipeline: the controller draws the fluid of the whole
 * multiblock as one box inside the hull, at the animated fill level (gases fill from the top). Tanks without windows
 * that are an active boiler draw Create's boiler gauge (gauge + dial at the boiler level) on every horizontal side
 * that is not occluded ({@code renderAsBoiler}; cutout sheet, as Create).
 */
public class FluidTankRenderer implements BlockEntityRenderer<FluidTankBlockEntity, FluidTankRenderer.State> {

	public FluidTankRenderer(BlockEntityRendererProvider.Context context) {}

	public static class State extends BlockEntityRenderState {
		public FluidStack fluid = FluidStack.EMPTY;
		public float level;
		public int width;
		public int height;
		public boolean boiler;
		public float gaugeProgress;
		public final boolean[] occludedDirections = new boolean[4];
		public @Nullable BlockState blockState;
	}

	@Override
	public State createRenderState() {
		return new State();
	}

	@Override
	public AABB getRenderBoundingBox(FluidTankBlockEntity be) {
		AABB box = new AABB(be.getBlockPos());
		if (be.isController())
			return box.expandTowards(be.getWidth() - 1, be.getHeight() - 1, be.getWidth() - 1);
		return box;
	}

	@Override
	public boolean shouldRenderOffScreen() {
		return true;
	}

	@Override
	public void extractRenderState(FluidTankBlockEntity be, State state, float partialTicks, Vec3 cameraPosition,
		ModelFeatureRenderer.@Nullable CrumblingOverlay breakProgress) {
		BlockEntityRenderer.super.extractRenderState(be, state, partialTicks, cameraPosition, breakProgress);
		state.fluid = FluidStack.EMPTY;
		state.boiler = false;
		if (!be.isController())
			return;
		if (!be.hasWindow()) {
			if (be.boiler.isActive()) {
				state.boiler = true;
				state.width = be.getWidth();
				state.blockState = be.getBlockState();
				state.gaugeProgress = be.boiler.gauge.getValue(partialTicks);
				System.arraycopy(be.boiler.occludedDirections, 0, state.occludedDirections, 0, 4);
			}
			return;
		}
		LerpedFloat fluidLevel = be.getFluidLevel();
		if (fluidLevel == null)
			return;
		state.fluid = be.getTankInventory()
			.getFluid()
			.copy();
		state.level = fluidLevel.getValue(partialTicks);
		state.width = be.getWidth();
		state.height = be.getHeight();
	}

	@Override
	public void submit(State state, PoseStack ms, SubmitNodeCollector collector, CameraRenderState camera) {
		if (state.boiler) {
			renderAsBoiler(state, ms, collector);
			return;
		}
		FluidStack fluidStack = state.fluid;
		if (fluidStack.isEmpty())
			return;

		float capHeight = 1 / 4f;
		float tankHullWidth = 1 / 16f + 1 / 128f;
		float minPuddleHeight = 1 / 16f;
		float totalHeight = state.height - 2 * capHeight - minPuddleHeight;

		float level = state.level;
		if (level < 1 / (512f * totalHeight))
			return;
		float clampedLevel = Mth.clamp(level * totalHeight, 0, totalHeight);

		boolean top = fluidStack.getFluid()
			.getFluidType()
			.isLighterThanAir();

		float xMin = tankHullWidth;
		float xMax = xMin + state.width - 2 * tankHullWidth;
		float yMin = totalHeight + capHeight + minPuddleHeight - clampedLevel;
		float yMax = yMin + clampedLevel;

		if (top) {
			yMin += totalHeight - clampedLevel;
			yMax += totalHeight - clampedLevel;
		}

		float zMin = tankHullWidth;
		float zMax = zMin + state.width - 2 * tankHullWidth;

		ms.pushPose();
		ms.translate(0, clampedLevel - totalHeight, 0);
		FluidRenderer.renderFluidBox(fluidStack, xMin, yMin, zMin, xMax, yMax, zMax, ms, collector, state.lightCoords,
			false, true);
		ms.popPose();
	}

	/** Create's renderAsBoiler. */
	protected void renderAsBoiler(State state, PoseStack ms, SubmitNodeCollector collector) {
		BlockState blockState = state.blockState;
		if (blockState == null)
			return;
		int light = state.lightCoords;
		ms.pushPose();
		ms.translate(state.width / 2f, 0.5, state.width / 2f);

		float dialPivotY = 6f / 16;
		float dialPivotZ = 8f / 16;
		float progress = state.gaugeProgress;

		for (Direction d : Iterate.horizontalDirections) {
			if (state.occludedDirections[d.get2DDataValue()])
				continue;
			ms.pushPose();
			float yRot = -d.toYRot() - 90;
			CachedBuffers.partial(AllPartialModels.BOILER_GAUGE, blockState)
				.rotateYDegrees(yRot)
				.uncenter()
				.translate(state.width / 2f - 6 / 16f, 0, 0)
				.light(light)
				.submit(ms, collector);
			CachedBuffers.partial(AllPartialModels.BOILER_GAUGE_DIAL, blockState)
				.rotateYDegrees(yRot)
				.uncenter()
				.translate(state.width / 2f - 6 / 16f, 0, 0)
				.translate(0, dialPivotY, dialPivotZ)
				.rotateXDegrees(-145 * progress + 90)
				.translate(0, -dialPivotY, -dialPivotZ)
				.light(light)
				.submit(ms, collector);
			ms.popPose();
		}

		ms.popPose();
	}

}
