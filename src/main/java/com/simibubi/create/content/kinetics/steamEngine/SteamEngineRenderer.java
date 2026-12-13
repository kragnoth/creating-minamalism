package com.simibubi.create.content.kinetics.steamEngine;

import org.jspecify.annotations.Nullable;

import com.mojang.blaze3d.vertex.PoseStack;
import com.simibubi.create.AllPartialModels;
import com.simibubi.create.AllPartialModels.Partial;
import com.simibubi.create.content.kinetics.base.KineticBlockEntityRenderer;
import com.simibubi.create.foundation.lib.math.AngleHelper;
import com.simibubi.create.foundation.lib.render.CachedBuffers;
import com.simibubi.create.foundation.lib.render.SuperByteBuffer;

import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
import net.minecraft.client.renderer.blockentity.state.BlockEntityRenderState;
import net.minecraft.client.renderer.feature.ModelFeatureRenderer;
import net.minecraft.client.renderer.state.level.CameraRenderState;
import net.minecraft.core.Direction;
import net.minecraft.core.Direction.Axis;
import net.minecraft.util.Mth;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

/**
 * Port of Create's SteamEngineRenderer: piston, linkage and shaft connector driven by the powered shaft's angle.
 * <p>
 * 26.1.2 / port changes: extract -> render state -> submit; no Flywheel ({@code SteamEngineVisual}) and no
 * {@code SafeBlockEntityRenderer}; parts are submitted through the port's {@code SuperByteBuffer} (block cutout
 * sheet; Create: solid). The block entity's {@code createRenderBoundingBox().inflate(2)} is
 * {@link #getRenderBoundingBox}.
 */
public class SteamEngineRenderer implements BlockEntityRenderer<SteamEngineBlockEntity, SteamEngineRenderer.State> {

	public SteamEngineRenderer(BlockEntityRendererProvider.Context context) {}

	public static class State extends BlockEntityRenderState {
		public @Nullable BlockState blockState;
		public @Nullable Float angle;
		public Direction facing = Direction.NORTH;
		public Axis axis = Axis.Y;
	}

	@Override
	public State createRenderState() {
		return new State();
	}

	@Override
	public AABB getRenderBoundingBox(SteamEngineBlockEntity be) {
		return new AABB(be.getBlockPos()).inflate(2);
	}

	@Override
	public int getViewDistance() {
		return 128;
	}

	@Override
	public void extractRenderState(SteamEngineBlockEntity be, State state, float partialTicks, Vec3 cameraPosition,
		ModelFeatureRenderer.@Nullable CrumblingOverlay breakProgress) {
		BlockEntityRenderer.super.extractRenderState(be, state, partialTicks, cameraPosition, breakProgress);
		state.angle = be.getTargetAngle(partialTicks);
		if (state.angle == null)
			return;
		BlockState blockState = be.getBlockState();
		state.blockState = blockState;
		state.facing = SteamEngineBlock.getFacing(blockState);
		state.axis = Axis.Y;
		PoweredShaftBlockEntity shaft = be.getShaft();
		if (shaft != null)
			state.axis = KineticBlockEntityRenderer.getRotationAxisOf(shaft);
	}

	@Override
	public void submit(State state, PoseStack ms, SubmitNodeCollector collector, CameraRenderState camera) {
		Float boxedAngle = state.angle;
		BlockState blockState = state.blockState;
		if (boxedAngle == null || blockState == null)
			return;
		float angle = boxedAngle;

		Direction facing = state.facing;
		Axis facingAxis = facing.getAxis();
		Axis axis = state.axis;
		int light = state.lightCoords;

		boolean roll90 = facingAxis.isHorizontal() && axis == Axis.Y || facingAxis.isVertical() && axis == Axis.Z;
		float piston = ((6 / 16f) * Mth.sin(angle) - Mth.sqrt(Mth.square(14 / 16f) - Mth.square(6 / 16f) * Mth.square(Mth.cos(angle))));
		float distance = Mth.sqrt(Mth.square(piston - 6 / 16f * Mth.sin(angle)));
		float angle2 = (float) Math.acos(distance / (14 / 16f)) * (Mth.cos(angle) >= 0 ? 1f : -1f);

		transformed(AllPartialModels.ENGINE_PISTON, blockState, facing, roll90)
			.translate(0, piston + 20 / 16f, 0)
			.light(light)
			.submit(ms, collector);

		transformed(AllPartialModels.ENGINE_LINKAGE, blockState, facing, roll90)
			.center()
			.translate(0, 1, 0)
			.uncenter()
			.translate(0, piston + 20 / 16f, 0)
			.translate(0, 4 / 16f, 8 / 16f)
			.rotateX(angle2)
			.translate(0, -4 / 16f, -8 / 16f)
			.light(light)
			.submit(ms, collector);

		transformed(AllPartialModels.ENGINE_CONNECTOR, blockState, facing, roll90)
			.translate(0, 2, 0)
			.center()
			.rotateX(-(angle + Mth.HALF_PI))
			.uncenter()
			.light(light)
			.submit(ms, collector);
	}

	private SuperByteBuffer transformed(Partial model, BlockState blockState, Direction facing, boolean roll90) {
		return CachedBuffers.partial(model, blockState)
			.center()
			.rotateYDegrees(AngleHelper.horizontalAngle(facing))
			.rotateXDegrees(AngleHelper.verticalAngle(facing) + 90)
			.rotateYDegrees(roll90 ? -90 : 0)
			.uncenter();
	}

}
