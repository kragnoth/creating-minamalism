package com.simibubi.create.foundation.lib.render;

import java.util.ArrayList;
import java.util.EnumMap;
import java.util.IdentityHashMap;
import java.util.List;
import java.util.Map;

import org.jspecify.annotations.Nullable;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import com.simibubi.create.AllPartialModels.DirectionalPartial;
import com.simibubi.create.AllPartialModels.Partial;
import com.simibubi.create.foundation.lib.math.AngleHelper;

import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.block.dispatch.BlockStateModel;
import net.minecraft.client.renderer.block.dispatch.BlockStateModelPart;
import net.minecraft.client.resources.model.geometry.BakedQuad;
import net.minecraft.core.Direction;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.block.state.BlockState;

/**
 * White-room replacement for Catnip's CachedBuffers: one shared {@link SuperByteBuffer} per model (and per facing for
 * {@link #partialFacing}), so block entity renderers can grab, transform and submit them every frame without
 * allocating geometry. Same method names as Catnip, taking the port's {@link Partial} / {@link DirectionalPartial}
 * instead of Flywheel's PartialModel ({@code DirectionalPartial} models are already rotated at bake time, so
 * {@link #partial(DirectionalPartial, Direction)} needs no transform).
 * <p>
 * Cached against the baked model objects; {@link #invalidate} (on model reload) drops everything. Render thread only.
 */
public class CachedBuffers {

	private static final SuperByteBuffer EMPTY = new SuperByteBuffer(List.of(), null);
	private static final Map<Object, SuperByteBuffer> CACHE = new IdentityHashMap<>();
	private static final Map<BlockStateModelPart, Map<Direction, SuperByteBuffer>> FACING = new IdentityHashMap<>();

	/** The whole block model for {@code state} (Catnip's {@code CachedBuffers.block}). */
	public static SuperByteBuffer block(BlockState state) {
		BlockStateModel model = Minecraft.getInstance()
			.getModelManager()
			.getBlockStateModelSet()
			.get(state);
		return CACHE.computeIfAbsent(model, m -> {
			List<BlockStateModelPart> parts = new ArrayList<>();
			model.collectParts(RandomSource.create(42L), parts);
			return new SuperByteBuffer(quadsOf(parts), null);
		});
	}

	/** A partial model as authored. {@code referenceState} is kept for Catnip parity (unused). */
	public static SuperByteBuffer partial(Partial partial, BlockState referenceState) {
		return part(partial.get());
	}

	/** A directional partial in its baked orientation for {@code facing}. */
	public static SuperByteBuffer partial(DirectionalPartial partial, Direction facing) {
		return part(partial.get(facing));
	}

	/** A partial authored facing SOUTH, turned (around the block centre) to face {@code facing}. */
	public static SuperByteBuffer partialFacing(Partial partial, BlockState referenceState, Direction facing) {
		BlockStateModelPart part = partial.get();
		if (part == null)
			return EMPTY;
		return FACING.computeIfAbsent(part, p -> new EnumMap<>(Direction.class))
			.computeIfAbsent(facing, f -> new SuperByteBuffer(quadsOf(List.of(part)), rotateToFace(f)));
	}

	/** Centred rotation from SOUTH to {@code facing} (Catnip's {@code CachedBuffers.rotateToFace}). */
	public static PoseStack.Pose rotateToFace(Direction facing) {
		PoseStack poseStack = new PoseStack();
		poseStack.translate(.5f, .5f, .5f);
		poseStack.mulPose(Axis.YP.rotationDegrees(AngleHelper.horizontalAngle(facing)));
		poseStack.mulPose(Axis.XP.rotationDegrees(AngleHelper.verticalAngle(facing)));
		poseStack.translate(-.5f, -.5f, -.5f);
		return poseStack.last();
	}

	/** Drops all cached buffers (models were rebaked). */
	public static void invalidate() {
		CACHE.clear();
		FACING.clear();
	}

	private static SuperByteBuffer part(@Nullable BlockStateModelPart part) {
		if (part == null)
			return EMPTY;
		return CACHE.computeIfAbsent(part, p -> new SuperByteBuffer(quadsOf(List.of(part)), null));
	}

	private static List<BakedQuad> quadsOf(List<BlockStateModelPart> parts) {
		List<BakedQuad> quads = new ArrayList<>();
		for (BlockStateModelPart part : parts) {
			for (Direction direction : Direction.values())
				quads.addAll(part.getQuads(direction));
			quads.addAll(part.getQuads(null));
		}
		return quads;
	}

}
