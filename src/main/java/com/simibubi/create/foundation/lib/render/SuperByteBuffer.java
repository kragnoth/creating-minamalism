package com.simibubi.create.foundation.lib.render;

import java.util.List;

import org.joml.Matrix3fc;
import org.joml.Matrix4f;
import org.joml.Matrix4fc;
import org.joml.Quaternionf;
import org.joml.Quaternionfc;
import org.joml.Vector3f;
import org.joml.Vector3fc;
import org.jspecify.annotations.Nullable;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Axis;
import com.simibubi.create.foundation.lib.math.AngleHelper;
import com.simibubi.create.foundation.lib.theme.Color;

import net.minecraft.client.model.geom.builders.UVPair;
import net.minecraft.client.renderer.LevelRenderer;
import net.minecraft.client.renderer.Sheets;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.rendertype.RenderType;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.client.resources.model.geometry.BakedQuad;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.Vec3i;
import net.minecraft.util.LightCoordsUtil;
import net.minecraft.util.Mth;
import net.minecraft.world.level.BlockAndLightGetter;
import net.minecraft.world.phys.Vec3;

/**
 * White-room replacement for Catnip's SuperByteBuffer, written for 26.1.2's submit pipeline.
 * <p>
 * Keeps Create's fluent API (Flywheel TransformStack-style {@code translate / center / rotate*Degrees / scale /
 * uncenter}, then {@code light / color / overlay / shiftUV*}, then {@code renderInto} or {@link #submit}) so ported
 * renderers read like Create's. Underneath it is lean: the buffer wraps an immutable list of baked quads (shared
 * through {@link CachedBuffers}) and a transform; nothing is copied or re-buffered. {@link #submit} folds the
 * transform into the pose and hands a small immutable draw snapshot to
 * {@code SubmitNodeCollector.submitCustomGeometry}; the snapshot writes vertices exactly like vanilla's
 * {@code VertexConsumer.putBakedQuad}, with Create's UV shift and per-vertex level light applied on the way.
 * <p>
 * Like Catnip, rendering (or submitting) resets the transform and per-draw state, so cached buffers can be reused
 * by every block entity in a frame. Render thread only.
 * <p>
 * Differences from Catnip: no async build/pooling (not needed: there is no geometry to build); {@link #disableDiffuse}
 * is recorded but has no effect, since 26.1.2 block-entity geometry is lit by the entity shader from its normals
 * rather than shaded on the CPU; quad tint indices are ignored (as Catnip does unless a colour is set).
 */
public class SuperByteBuffer {

	private static final Vector3fc CENTER = new Vector3f(.5f, .5f, .5f);

	private final List<BakedQuad> quads;
	private final PoseStack.@Nullable Pose modelTransform;

	private final PoseStack transforms = new PoseStack();
	private int color;
	private int light;
	private int overlay;
	private @Nullable UVShift uvShift;
	private @Nullable BlockAndLightGetter lightLevel;
	private @Nullable Matrix4f lightTransform;

	/**
	 * @param modelTransform applied to the model before any of this buffer's transforms (e.g. a pre-rotation for
	 *                       {@link CachedBuffers#partialFacing}); null for none
	 */
	public SuperByteBuffer(List<BakedQuad> quads, PoseStack.@Nullable Pose modelTransform) {
		this.quads = List.copyOf(quads);
		this.modelTransform = modelTransform;
		reset();
	}

	public boolean isEmpty() {
		return quads.isEmpty();
	}

	public SuperByteBuffer reset() {
		while (!transforms.isEmpty())
			transforms.popPose();
		transforms.setIdentity();
		color = -1;
		light = LightCoordsUtil.FULL_BRIGHT;
		overlay = OverlayTexture.NO_OVERLAY;
		uvShift = null;
		lightLevel = null;
		lightTransform = null;
		return this;
	}

	// Output

	/** Submits with Create's default block-entity render type (cutout block sheet). */
	public void submit(PoseStack poseStack, SubmitNodeCollector collector) {
		submit(poseStack, collector, Sheets.cutoutBlockSheet());
	}

	/** Queues this buffer for drawing with {@code renderType}, then resets it. */
	public void submit(PoseStack poseStack, SubmitNodeCollector collector, RenderType renderType) {
		if (quads.isEmpty()) {
			reset();
			return;
		}
		Draw draw = snapshot();
		poseStack.pushPose();
		applyTransforms(poseStack.last());
		collector.submitCustomGeometry(poseStack, renderType, draw::emit);
		poseStack.popPose();
		reset();
	}

	/** Writes this buffer's vertices straight into {@code consumer} (e.g. inside a custom-geometry callback). */
	public void renderInto(PoseStack.Pose pose, VertexConsumer consumer) {
		if (!quads.isEmpty()) {
			Draw draw = snapshot();
			PoseStack.Pose combined = pose.copy();
			applyTransforms(combined);
			draw.emit(combined, consumer);
		}
		reset();
	}

	public void renderInto(PoseStack poseStack, VertexConsumer consumer) {
		renderInto(poseStack.last(), consumer);
	}

	private void applyTransforms(PoseStack.Pose pose) {
		multiply(pose, transforms.last());
		if (modelTransform != null)
			multiply(pose, modelTransform);
	}

	private static void multiply(PoseStack.Pose pose, PoseStack.Pose by) {
		pose.pose()
			.mul(by.pose());
		pose.normal()
			.mul(by.normal());
	}

	private Draw snapshot() {
		int[] lights = lightLevel != null ? levelLights() : null;
		return new Draw(quads, color, light, overlay, uvShift, lights);
	}

	/** Per-vertex light from the level at each vertex's position (Catnip's useLevelLight), max'ed with {@link #light}. */
	private int[] levelLights() {
		Matrix4f toWorld = new Matrix4f();
		if (lightTransform != null)
			toWorld.set(lightTransform);
		toWorld.mul(transforms.last()
			.pose());
		if (modelTransform != null)
			toWorld.mul(modelTransform.pose());

		int[] lights = new int[quads.size() * 4];
		Vector3f pos = new Vector3f();
		BlockPos.MutableBlockPos blockPos = new BlockPos.MutableBlockPos();
		long lastPos = Long.MIN_VALUE;
		int lastLight = 0;
		for (int q = 0; q < quads.size(); q++) {
			BakedQuad quad = quads.get(q);
			for (int v = 0; v < 4; v++) {
				toWorld.transformPosition(quad.position(v), pos);
				blockPos.set(pos.x, pos.y, pos.z);
				long key = blockPos.asLong();
				if (key != lastPos) {
					lastPos = key;
					lastLight = LevelRenderer.getLightCoords(lightLevel, blockPos);
				}
				lights[q * 4 + v] = LightCoordsUtil.max(lastLight, light);
			}
		}
		return lights;
	}

	// Transforms (Flywheel TransformStack names)

	public SuperByteBuffer pushPose() {
		transforms.pushPose();
		return this;
	}

	public SuperByteBuffer popPose() {
		transforms.popPose();
		return this;
	}

	public SuperByteBuffer transform(PoseStack poseStack) {
		return transform(poseStack.last());
	}

	public SuperByteBuffer transform(PoseStack.Pose pose) {
		multiply(transforms.last(), pose);
		return this;
	}

	public SuperByteBuffer mulPose(Matrix4fc pose) {
		transforms.last()
			.pose()
			.mul(pose);
		return this;
	}

	public SuperByteBuffer mulNormal(Matrix3fc normal) {
		transforms.last()
			.normal()
			.mul(normal);
		return this;
	}

	public SuperByteBuffer translate(float x, float y, float z) {
		transforms.translate(x, y, z);
		return this;
	}

	public SuperByteBuffer translate(double x, double y, double z) {
		return translate((float) x, (float) y, (float) z);
	}

	public SuperByteBuffer translate(Vec3 vec) {
		return translate(vec.x, vec.y, vec.z);
	}

	public SuperByteBuffer translate(Vec3i vec) {
		return translate(vec.getX(), vec.getY(), vec.getZ());
	}

	public SuperByteBuffer translate(Vector3fc vec) {
		return translate(vec.x(), vec.y(), vec.z());
	}

	public SuperByteBuffer translate(float v) {
		return translate(v, v, v);
	}

	public SuperByteBuffer translateBack(float x, float y, float z) {
		return translate(-x, -y, -z);
	}

	public SuperByteBuffer translateBack(double x, double y, double z) {
		return translate(-x, -y, -z);
	}

	public SuperByteBuffer translateBack(Vec3 vec) {
		return translate(-vec.x, -vec.y, -vec.z);
	}

	public SuperByteBuffer translateBack(Vec3i vec) {
		return translate(-vec.getX(), -vec.getY(), -vec.getZ());
	}

	public SuperByteBuffer translateBack(Vector3fc vec) {
		return translate(-vec.x(), -vec.y(), -vec.z());
	}

	public SuperByteBuffer translateX(float x) {
		return translate(x, 0, 0);
	}

	public SuperByteBuffer translateY(float y) {
		return translate(0, y, 0);
	}

	public SuperByteBuffer translateZ(float z) {
		return translate(0, 0, z);
	}

	public SuperByteBuffer center() {
		return translate(CENTER);
	}

	public SuperByteBuffer uncenter() {
		return translateBack(CENTER);
	}

	/** Flywheel's nudge: a tiny deterministic offset per id, to stop coplanar parts z-fighting. */
	public SuperByteBuffer nudge(int id) {
		long randomBits = (long) id * 31L * 493286711L;
		randomBits = randomBits * randomBits * 4392167121L + randomBits * 98761L;
		float xNudge = (((float) (randomBits >> 16 & 7L) + 0.5F) / 8.0F - 0.5F) * 0.004F;
		float yNudge = (((float) (randomBits >> 20 & 7L) + 0.5F) / 8.0F - 0.5F) * 0.004F;
		float zNudge = (((float) (randomBits >> 24 & 7L) + 0.5F) / 8.0F - 0.5F) * 0.004F;
		return translate(xNudge, yNudge, zNudge);
	}

	public SuperByteBuffer scale(float factor) {
		return scale(factor, factor, factor);
	}

	public SuperByteBuffer scale(float x, float y, float z) {
		transforms.scale(x, y, z);
		return this;
	}

	public SuperByteBuffer rotate(Quaternionfc quaternion) {
		transforms.mulPose(quaternion);
		return this;
	}

	public SuperByteBuffer rotate(float radians, Direction.Axis axis) {
		if (radians == 0)
			return this;
		return rotate(switch (axis) {
			case X -> Axis.XP.rotation(radians);
			case Y -> Axis.YP.rotation(radians);
			case Z -> Axis.ZP.rotation(radians);
		});
	}

	public SuperByteBuffer rotate(float radians, Direction direction) {
		if (radians == 0)
			return this;
		return rotate(new Quaternionf().setAngleAxis(radians, direction.getStepX(), direction.getStepY(),
			direction.getStepZ()));
	}

	public SuperByteBuffer rotate(float radians, Vector3fc axis) {
		if (radians == 0)
			return this;
		return rotate(new Quaternionf().setAngleAxis(radians, axis.x(), axis.y(), axis.z()));
	}

	public SuperByteBuffer rotateDegrees(float degrees, Direction.Axis axis) {
		return rotate(degrees * Mth.DEG_TO_RAD, axis);
	}

	public SuperByteBuffer rotateDegrees(float degrees, Direction direction) {
		return rotate(degrees * Mth.DEG_TO_RAD, direction);
	}

	public SuperByteBuffer rotateX(float radians) {
		return rotate(radians, Direction.Axis.X);
	}

	public SuperByteBuffer rotateY(float radians) {
		return rotate(radians, Direction.Axis.Y);
	}

	public SuperByteBuffer rotateZ(float radians) {
		return rotate(radians, Direction.Axis.Z);
	}

	public SuperByteBuffer rotateXDegrees(float degrees) {
		return rotateDegrees(degrees, Direction.Axis.X);
	}

	public SuperByteBuffer rotateYDegrees(float degrees) {
		return rotateDegrees(degrees, Direction.Axis.Y);
	}

	public SuperByteBuffer rotateZDegrees(float degrees) {
		return rotateDegrees(degrees, Direction.Axis.Z);
	}

	public SuperByteBuffer rotateCentered(Quaternionfc quaternion) {
		return center().rotate(quaternion)
			.uncenter();
	}

	public SuperByteBuffer rotateCentered(float radians, Direction.Axis axis) {
		return center().rotate(radians, axis)
			.uncenter();
	}

	public SuperByteBuffer rotateCentered(float radians, Direction direction) {
		return center().rotate(radians, direction)
			.uncenter();
	}

	public SuperByteBuffer rotateCenteredDegrees(float degrees, Direction.Axis axis) {
		return rotateCentered(degrees * Mth.DEG_TO_RAD, axis);
	}

	public SuperByteBuffer rotateCenteredDegrees(float degrees, Direction direction) {
		return rotateCentered(degrees * Mth.DEG_TO_RAD, direction);
	}

	public SuperByteBuffer rotateXCenteredDegrees(float degrees) {
		return rotateCenteredDegrees(degrees, Direction.Axis.X);
	}

	public SuperByteBuffer rotateYCenteredDegrees(float degrees) {
		return rotateCenteredDegrees(degrees, Direction.Axis.Y);
	}

	public SuperByteBuffer rotateZCenteredDegrees(float degrees) {
		return rotateCenteredDegrees(degrees, Direction.Axis.Z);
	}

	/** Turns a model authored facing SOUTH to face {@code facing} (no centering, as Flywheel). */
	public SuperByteBuffer rotateToFace(Direction facing) {
		return rotateYDegrees(AngleHelper.horizontalAngle(facing))
			.rotateXDegrees(AngleHelper.verticalAngle(facing));
	}

	/** Rotates so that {@code from} points along {@code to}. */
	public SuperByteBuffer rotateTo(Direction from, Direction to) {
		return rotate(new Quaternionf().rotationTo(from.getStepX(), from.getStepY(), from.getStepZ(), to.getStepX(),
			to.getStepY(), to.getStepZ()));
	}

	// Per-draw state

	public SuperByteBuffer color(int argb) {
		color = argb;
		return this;
	}

	public SuperByteBuffer color(int r, int g, int b, int a) {
		return color((a & 0xFF) << 24 | (r & 0xFF) << 16 | (g & 0xFF) << 8 | b & 0xFF);
	}

	public SuperByteBuffer color(Color c) {
		return color(c.getRGB() | 0xFF000000);
	}

	public SuperByteBuffer light(int packedLight) {
		light = packedLight;
		return this;
	}

	public SuperByteBuffer overlay(int packedOverlay) {
		overlay = packedOverlay;
		return this;
	}

	/** Recorded for API parity; no effect on 26.1.2 (see class docs). */
	public SuperByteBuffer disableDiffuse() {
		return this;
	}

	/** Lights each vertex from {@code level} at its position (this buffer's transforms are block-local). */
	public SuperByteBuffer useLevelLight(BlockAndLightGetter level) {
		lightLevel = level;
		lightTransform = null;
		return this;
	}

	/** As {@link #useLevelLight(BlockAndLightGetter)}, with {@code lightTransform} taking local space to world. */
	public SuperByteBuffer useLevelLight(BlockAndLightGetter level, Matrix4f lightTransform) {
		lightLevel = level;
		this.lightTransform = new Matrix4f(lightTransform);
		return this;
	}

	/** Moves UVs from the entry's original sprite onto its target sprite, scaled to fit. */
	public SuperByteBuffer shiftUV(SpriteShiftEntry entry) {
		var original = entry.getOriginal();
		var target = entry.getTarget();
		float scaleU = (target.getU1() - target.getU0()) / (original.getU1() - original.getU0());
		float scaleV = (target.getV1() - target.getV0()) / (original.getV1() - original.getV0());
		uvShift = new UVShift(scaleU, scaleV, target.getU0() - original.getU0() * scaleU,
			target.getV0() - original.getV0() * scaleV);
		return this;
	}

	public SuperByteBuffer shiftUVScrolling(SpriteShiftEntry entry, float scrollV) {
		return shiftUVScrolling(entry, 0, scrollV);
	}

	/** Moves UVs onto the target sprite unscaled, offset by a scroll amount in atlas UV units (belts). */
	public SuperByteBuffer shiftUVScrolling(SpriteShiftEntry entry, float scrollU, float scrollV) {
		var original = entry.getOriginal();
		var target = entry.getTarget();
		uvShift = new UVShift(1, 1, scrollU - original.getU0() + target.getU0(),
			scrollV - original.getV0() + target.getV0());
		return this;
	}

	/** Moves UVs onto cell ({@code uTarget}, {@code vTarget}) (in 0-1 sheet units) of a {@code sheetSize}-wide sheet. */
	public SuperByteBuffer shiftUVtoSheet(SpriteShiftEntry entry, float uTarget, float vTarget, int sheetSize) {
		var original = entry.getOriginal();
		var target = entry.getTarget();
		float targetW = target.getU1() - target.getU0();
		float targetH = target.getV1() - target.getV0();
		float scaleU = targetW / (original.getU1() - original.getU0()) / sheetSize;
		float scaleV = targetH / (original.getV1() - original.getV0()) / sheetSize;
		uvShift = new UVShift(scaleU, scaleV, target.getU0() + uTarget * targetW - original.getU0() * scaleU,
			target.getV0() + vTarget * targetH - original.getV0() * scaleV);
		return this;
	}

	/** {@code u' = u * scaleU + offsetU}, likewise for v. */
	private record UVShift(float scaleU, float scaleV, float offsetU, float offsetV) {
	}

	/** Immutable per-draw snapshot, safe to run after the buffer was reset and reused. */
	private record Draw(List<BakedQuad> quads, int color, int light, int overlay, @Nullable UVShift uvShift,
		int @Nullable [] lights) {

		void emit(PoseStack.Pose pose, VertexConsumer consumer) {
			Matrix4f matrix = pose.pose();
			Vector3f pos = new Vector3f();
			Vector3f normal = new Vector3f();
			for (int q = 0; q < quads.size(); q++) {
				BakedQuad quad = quads.get(q);
				pose.transformNormal(quad.direction()
					.getUnitVec3f(), normal)
					.normalize();
				int emission = quad.materialInfo()
					.lightEmission();
				for (int v = 0; v < 4; v++) {
					matrix.transformPosition(quad.position(v), pos);
					long packedUv = quad.packedUV(v);
					float u = UVPair.unpackU(packedUv);
					float vv = UVPair.unpackV(packedUv);
					if (uvShift != null) {
						u = u * uvShift.scaleU + uvShift.offsetU;
						vv = vv * uvShift.scaleV + uvShift.offsetV;
					}
					int vertexLight = lights != null ? lights[q * 4 + v] : light;
					consumer.addVertex(pos.x, pos.y, pos.z, color, u, vv, overlay,
						LightCoordsUtil.lightCoordsWithEmission(vertexLight, emission), normal.x, normal.y, normal.z);
				}
			}
		}
	}

}
