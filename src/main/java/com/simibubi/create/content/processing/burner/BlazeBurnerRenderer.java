package com.simibubi.create.content.processing.burner;

import org.jspecify.annotations.Nullable;

import com.mojang.blaze3d.vertex.PoseStack;
import com.simibubi.create.AllPartialModels;
import com.simibubi.create.AllPartialModels.Partial;
import com.simibubi.create.AllSpriteShifts;
import com.simibubi.create.content.processing.burner.BlazeBurnerBlock.HeatLevel;
import com.simibubi.create.foundation.lib.animation.AnimationTickHolder;
import com.simibubi.create.foundation.lib.math.AngleHelper;
import com.simibubi.create.foundation.lib.render.CachedBuffers;
import com.simibubi.create.foundation.lib.render.SpriteShiftEntry;
import com.simibubi.create.foundation.lib.render.SuperByteBuffer;

import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
import net.minecraft.client.renderer.blockentity.state.BlockEntityRenderState;
import net.minecraft.client.renderer.feature.ModelFeatureRenderer;
import net.minecraft.client.renderer.state.level.CameraRenderState;
import net.minecraft.core.Direction;
import net.minecraft.util.LightCoordsUtil;
import net.minecraft.util.Mth;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;

/**
 * Port of Create's BlazeBurnerRenderer (its non-Flywheel path): the blaze head bobbing and turning above the cage,
 * its goggles, the two rod rings and the scrolling flame. The cage is the normal block model.
 * <p>
 * 26.1.2: extract -> state -> submit through the port's SuperByteBuffer; every part is drawn fully bright and in
 * the block entity cutout sheet. Not ported: the train hat / stock keeper hat and the contraption render path.
 */
public class BlazeBurnerRenderer implements BlockEntityRenderer<BlazeBurnerBlockEntity, BlazeBurnerRenderer.BurnerRenderState> {

	public BlazeBurnerRenderer(BlockEntityRendererProvider.Context context) {}

	public static class BurnerRenderState extends BlockEntityRenderState {
		public BlockState blockState;
		public HeatLevel heatLevel = HeatLevel.NONE;
		public float animation;
		public float horizontalAngle;
		public boolean drawGoggles;
		public int hashCode;
		public float time;
	}

	@Override
	public BurnerRenderState createRenderState() {
		return new BurnerRenderState();
	}

	@Override
	public void extractRenderState(BlazeBurnerBlockEntity be, BurnerRenderState state, float partialTicks,
		Vec3 cameraPosition, ModelFeatureRenderer.@Nullable CrumblingOverlay breakProgress) {
		BlockEntityRenderer.super.extractRenderState(be, state, partialTicks, cameraPosition, breakProgress);
		state.blockState = be.getBlockState();
		state.heatLevel = be.getHeatLevelFromBlock();
		state.animation = be.headAnimation.getValue(partialTicks) * .175f;
		state.horizontalAngle = AngleHelper.rad(be.headAngle.getValue(partialTicks));
		state.drawGoggles = be.goggles;
		state.hashCode = be.hashCode();
		state.time = AnimationTickHolder.getRenderTime(be.getLevel());
	}

	@Override
	public void submit(BurnerRenderState state, PoseStack ms, SubmitNodeCollector collector, CameraRenderState camera) {
		HeatLevel heatLevel = state.heatLevel;
		if (heatLevel == HeatLevel.NONE)
			return;

		float animation = state.animation;
		boolean blockAbove = animation > 0.125f;
		boolean canDrawFlame = heatLevel.isAtLeast(HeatLevel.FADING);
		float renderTick = state.time + (state.hashCode % 13) * 16f;
		float offsetMult = heatLevel.isAtLeast(HeatLevel.FADING) ? 64 : 16;
		float offset = Mth.sin((float) ((renderTick / 16f) % (2 * Math.PI))) / offsetMult;
		float offset1 = Mth.sin((float) ((renderTick / 16f + Math.PI) % (2 * Math.PI))) / offsetMult;
		float offset2 = Mth.sin((float) ((renderTick / 16f + Math.PI / 2) % (2 * Math.PI))) / offsetMult;
		float headY = offset - (animation * .75f);

		Partial blazeModel = getBlazeModel(heatLevel, blockAbove);

		CachedBuffers.partial(blazeModel, state.blockState)
			.translate(0, headY, 0)
			.rotateCentered(state.horizontalAngle, Direction.UP)
			.light(LightCoordsUtil.FULL_BRIGHT)
			.submit(ms, collector);

		if (state.drawGoggles) {
			Partial gogglesModel =
				blazeModel == AllPartialModels.BLAZE_INERT ? AllPartialModels.BLAZE_GOGGLES_SMALL
					: AllPartialModels.BLAZE_GOGGLES;
			CachedBuffers.partial(gogglesModel, state.blockState)
				.translate(0, headY + 8 / 16f, 0)
				.rotateCentered(state.horizontalAngle, Direction.UP)
				.light(LightCoordsUtil.FULL_BRIGHT)
				.submit(ms, collector);
		}

		if (heatLevel.isAtLeast(HeatLevel.FADING)) {
			boolean seething = heatLevel == HeatLevel.SEETHING;
			Partial rodsModel = seething ? AllPartialModels.BLAZE_BURNER_SUPER_RODS : AllPartialModels.BLAZE_BURNER_RODS;
			Partial rodsModel2 =
				seething ? AllPartialModels.BLAZE_BURNER_SUPER_RODS_2 : AllPartialModels.BLAZE_BURNER_RODS_2;

			CachedBuffers.partial(rodsModel, state.blockState)
				.translate(0, offset1 + animation + .125f, 0)
				.light(LightCoordsUtil.FULL_BRIGHT)
				.submit(ms, collector);

			CachedBuffers.partial(rodsModel2, state.blockState)
				.translate(0, offset2 + animation - 3 / 16f, 0)
				.light(LightCoordsUtil.FULL_BRIGHT)
				.submit(ms, collector);
		}

		if (canDrawFlame && blockAbove) {
			SpriteShiftEntry spriteShift =
				heatLevel == HeatLevel.SEETHING ? AllSpriteShifts.SUPER_BURNER_FLAME : AllSpriteShifts.BURNER_FLAME;

			float spriteWidth = spriteShift.getTarget()
				.getU1()
				- spriteShift.getTarget()
					.getU0();
			float spriteHeight = spriteShift.getTarget()
				.getV1()
				- spriteShift.getTarget()
					.getV0();

			float speed = 1 / 32f + 1 / 64f * heatLevel.ordinal();

			double vScroll = speed * state.time;
			vScroll = vScroll - Math.floor(vScroll);
			vScroll = vScroll * spriteHeight / 2;

			double uScroll = speed * state.time / 2;
			uScroll = uScroll - Math.floor(uScroll);
			uScroll = uScroll * spriteWidth / 2;

			SuperByteBuffer flame = CachedBuffers.partial(AllPartialModels.BLAZE_BURNER_FLAME, state.blockState);
			flame.shiftUVScrolling(spriteShift, (float) uScroll, (float) vScroll)
				.rotateCentered(state.horizontalAngle, Direction.UP)
				.light(LightCoordsUtil.FULL_BRIGHT)
				.submit(ms, collector);
		}
	}

	public static Partial getBlazeModel(HeatLevel heatLevel, boolean blockAbove) {
		if (heatLevel.isAtLeast(HeatLevel.SEETHING)) {
			return blockAbove ? AllPartialModels.BLAZE_SUPER_ACTIVE : AllPartialModels.BLAZE_SUPER;
		} else if (heatLevel.isAtLeast(HeatLevel.FADING)) {
			return blockAbove && heatLevel.isAtLeast(HeatLevel.KINDLED) ? AllPartialModels.BLAZE_ACTIVE
				: AllPartialModels.BLAZE_IDLE;
		} else {
			return AllPartialModels.BLAZE_INERT;
		}
	}

}
