package com.simibubi.create.content.fluids.tank;

import org.jspecify.annotations.Nullable;

import com.mojang.blaze3d.vertex.PoseStack;
import com.simibubi.create.foundation.lib.animation.LerpedFloat;
import com.simibubi.create.foundation.lib.render.FluidRenderer;

import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
import net.minecraft.client.renderer.blockentity.state.BlockEntityRenderState;
import net.minecraft.client.renderer.feature.ModelFeatureRenderer;
import net.minecraft.client.renderer.state.level.CameraRenderState;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.fluids.FluidStack;

/**
 * Port of Create's FluidTankRenderer on the 26.1.2 render-state pipeline: the controller draws the fluid of the whole
 * multiblock as one box inside the hull, at the animated fill level (gases fill from the top). Tanks without windows
 * draw nothing (Create's boiler gauges are not ported).
 */
public class FluidTankRenderer implements BlockEntityRenderer<FluidTankBlockEntity, FluidTankRenderer.State> {

	public FluidTankRenderer(BlockEntityRendererProvider.Context context) {}

	public static class State extends BlockEntityRenderState {
		public FluidStack fluid = FluidStack.EMPTY;
		public float level;
		public int width;
		public int height;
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
		if (!be.isController() || !be.hasWindow())
			return;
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

}
