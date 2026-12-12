package com.simibubi.create.content.fluids.spout;

import com.mojang.blaze3d.vertex.PoseStack;
import com.simibubi.create.AllPartialModels;
import com.simibubi.create.foundation.blockEntity.behaviour.fluid.SmartFluidTankBehaviour;
import com.simibubi.create.foundation.blockEntity.behaviour.fluid.SmartFluidTankBehaviour.TankSegment;
import com.simibubi.create.foundation.lib.render.CachedBuffers;
import com.simibubi.create.foundation.lib.render.FluidRenderer;

import org.jspecify.annotations.Nullable;

import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
import net.minecraft.client.renderer.blockentity.state.BlockEntityRenderState;
import net.minecraft.client.renderer.feature.ModelFeatureRenderer;
import net.minecraft.client.renderer.state.level.CameraRenderState;
import net.minecraft.util.Mth;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.fluids.FluidStack;

/**
 * Port of Create's SpoutRenderer on the 26.1.2 render-state pipeline: the tank's fluid inside the casing, the fluid
 * stream down to the item while filling, and the three nozzle parts squeezing as it spurts.
 */
public class SpoutRenderer implements BlockEntityRenderer<SpoutBlockEntity, SpoutRenderer.State> {

	static final AllPartialModels.Partial[] BITS =
		{ AllPartialModels.SPOUT_TOP, AllPartialModels.SPOUT_MIDDLE, AllPartialModels.SPOUT_BOTTOM };

	public SpoutRenderer(BlockEntityRendererProvider.Context context) {
	}

	public static class State extends BlockEntityRenderState {
		public BlockState blockState;
		public FluidStack fluid = FluidStack.EMPTY;
		public float level;
		public int processingTicks;
		public float processingPT;
	}

	@Override
	public State createRenderState() {
		return new State();
	}

	/** The stream reaches down to the item two blocks below. */
	@Override
	public AABB getRenderBoundingBox(SpoutBlockEntity be) {
		return new AABB(be.getBlockPos()).expandTowards(0, -2, 0);
	}

	@Override
	public void extractRenderState(SpoutBlockEntity be, State state, float partialTicks, Vec3 cameraPosition,
		ModelFeatureRenderer.@Nullable CrumblingOverlay breakProgress) {
		BlockEntityRenderer.super.extractRenderState(be, state, partialTicks, cameraPosition, breakProgress);
		state.blockState = be.getBlockState();
		state.fluid = FluidStack.EMPTY;
		state.level = 0;
		SmartFluidTankBehaviour tank = be.getTank();
		if (tank != null) {
			TankSegment primaryTank = tank.getPrimaryTank();
			state.fluid = primaryTank.getRenderedFluid()
				.copy();
			state.level = primaryTank.getFluidLevel()
				.getValue(partialTicks);
		}
		state.processingTicks = be.processingTicks;
		state.processingPT = be.processingTicks - partialTicks;
	}

	@Override
	public void submit(State state, PoseStack ms, SubmitNodeCollector collector, CameraRenderState camera) {
		int light = state.lightCoords;
		FluidStack fluidStack = state.fluid;
		float level = state.level;

		if (!fluidStack.isEmpty() && level != 0) {
			boolean top = fluidStack.getFluid()
				.getFluidType()
				.isLighterThanAir();

			level = Math.max(level, 0.175f);
			float min = 2.5f / 16f;
			float max = min + (11 / 16f);
			float yOffset = (11 / 16f) * level;

			ms.pushPose();
			if (!top)
				ms.translate(0, yOffset, 0);
			else
				ms.translate(0, max - min, 0);
			FluidRenderer.renderFluidBox(fluidStack, min, min - yOffset, min, max, min, max, ms, collector, light,
				false, true);
			ms.popPose();
		}

		int processingTicks = state.processingTicks;
		float processingPT = state.processingPT;
		float processingProgress = 1 - (processingPT - 5) / 10;
		processingProgress = Mth.clamp(processingProgress, 0, 1);
		float radius = 0;

		if (!fluidStack.isEmpty() && processingTicks != -1) {
			radius = (float) (Math.pow(((2 * processingProgress) - 1), 2) - 1);
			AABB bb = new AABB(0.5, 0.0, 0.5, 0.5, -1.2, 0.5).inflate(radius / 32f);
			FluidRenderer.renderFluidBox(fluidStack, (float) bb.minX, (float) bb.minY, (float) bb.minZ,
				(float) bb.maxX, (float) bb.maxY, (float) bb.maxZ, ms, collector, light, true, true);
		}

		float squeeze = radius;
		if (processingPT < 0)
			squeeze = 0;
		else if (processingPT < 2)
			squeeze = Mth.lerp(processingPT / 2f, 0, -1);
		else if (processingPT < 10)
			squeeze = -1;

		ms.pushPose();
		for (AllPartialModels.Partial bit : BITS) {
			CachedBuffers.partial(bit, state.blockState)
				.light(light)
				.submit(ms, collector);
			ms.translate(0, -3 * squeeze / 32f, 0);
		}
		ms.popPose();
	}

}
