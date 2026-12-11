package com.simibubi.create.content.kinetics.mixer;

import org.jspecify.annotations.Nullable;

import com.mojang.blaze3d.vertex.PoseStack;
import com.simibubi.create.AllPartialModels;
import com.simibubi.create.content.kinetics.base.KineticBlockEntityRenderer;
import com.simibubi.create.foundation.lib.render.CachedBuffers;

import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
import net.minecraft.client.renderer.blockentity.state.BlockEntityRenderState;
import net.minecraft.client.renderer.feature.ModelFeatureRenderer;
import net.minecraft.client.renderer.state.level.CameraRenderState;
import net.minecraft.core.Direction;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

/**
 * Port of Create's MechanicalMixerRenderer (its non-Flywheel path): the rotating cogwheel, the pole lowered by the
 * head offset, and the whisk head spinning at the rendered head speed. The casing is the normal block model.
 * <p>
 * 26.1.2: extract -> state -> submit through the port's SuperByteBuffer; head spin and cog angle use the kinetic
 * render time (game time), as the port's other renderers do.
 */
public class MechanicalMixerRenderer
	implements BlockEntityRenderer<MechanicalMixerBlockEntity, MechanicalMixerRenderer.MixerRenderState> {

	public MechanicalMixerRenderer(BlockEntityRendererProvider.Context context) {
	}

	public static class MixerRenderState extends BlockEntityRenderState {
		public BlockState blockState;
		public float cogAngle;
		public float headOffset;
		public float headAngle;
	}

	@Override
	public MixerRenderState createRenderState() {
		return new MixerRenderState();
	}

	/** The head reaches down into the basin. */
	@Override
	public AABB getRenderBoundingBox(MechanicalMixerBlockEntity be) {
		return new AABB(be.getBlockPos()).expandTowards(0, -1.5, 0);
	}

	@Override
	public void extractRenderState(MechanicalMixerBlockEntity be, MixerRenderState state, float partialTicks,
		Vec3 cameraPosition, ModelFeatureRenderer.@Nullable CrumblingOverlay breakProgress) {
		BlockEntityRenderer.super.extractRenderState(be, state, partialTicks, cameraPosition, breakProgress);
		state.blockState = be.getBlockState();
		state.cogAngle = KineticBlockEntityRenderer.getAngleForBe(be, be.getBlockPos(), Direction.Axis.Y, partialTicks);
		state.headOffset = be.getRenderedHeadOffset(partialTicks);
		float speed = be.getRenderedHeadRotationSpeed(partialTicks);
		float time = KineticBlockEntityRenderer.getRenderTime(be.getLevel(), partialTicks);
		state.headAngle = ((time * speed * 6 / 10f) % 360) / 180 * (float) Math.PI;
	}

	@Override
	public void submit(MixerRenderState state, PoseStack ms, SubmitNodeCollector collector, CameraRenderState camera) {
		int light = state.lightCoords;

		CachedBuffers.partial(AllPartialModels.SHAFTLESS_COGWHEEL, Direction.UP)
			.rotateCentered(state.cogAngle, Direction.Axis.Y)
			.light(light)
			.submit(ms, collector);

		CachedBuffers.partial(AllPartialModels.MECHANICAL_MIXER_POLE, state.blockState)
			.translate(0, -state.headOffset, 0)
			.light(light)
			.submit(ms, collector);

		CachedBuffers.partial(AllPartialModels.MECHANICAL_MIXER_HEAD, state.blockState)
			.rotateCentered(state.headAngle, Direction.UP)
			.translate(0, -state.headOffset, 0)
			.light(light)
			.submit(ms, collector);
	}

}
