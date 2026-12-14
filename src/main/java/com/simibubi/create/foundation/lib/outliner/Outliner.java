package com.simibubi.create.foundation.lib.outliner;

import java.util.HashMap;
import java.util.Iterator;
import java.util.Map;
import java.util.Optional;

import org.jspecify.annotations.Nullable;

import com.mojang.blaze3d.vertex.PoseStack;

import com.simibubi.create.foundation.lib.theme.Color;

import net.minecraft.core.BlockPos;
import net.minecraft.client.renderer.ShapeRenderer;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.core.Direction;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.shapes.Shapes;
import net.neoforged.neoforge.client.event.SubmitCustomGeometryEvent;

/**
 * Replacement for Catnip's {@code net.createmod.catnip.outliner.Outliner}, written for this port.
 * <p>
 * Same calls and fluent {@link OutlineParams} as Catnip, so ported Create code compiles by import. <b>Only
 * {@link #showAABB} draws</b> (M3, the mechanical arm's selection): a box of 12 edges in vanilla's hit-outline line
 * type ({@link RenderTypes#lines()} through {@link ShapeRenderer#renderShape}) on {@code SubmitCustomGeometryEvent},
 * fixed {@link #LINE_PIXELS} wide (Catnip's width is in blocks; the {@code lineWidth} value is only kept), colour
 * from {@link OutlineParams#color} (alpha ignored), no fade / textures / highlighted face. An outline lives {@code ttl}
 * client ticks (1 by default) unless shown again, so callers re-show it every tick as with Catnip. Every other kind
 * (lines, chasing boxes, clusters, items) is still a no-op; Fly's version is ~1,900 lines (see
 * docs/catnip-replacements.md). Gameplay does not depend on it.
 * <p>
 * {@link #tickOutlines()} runs once per client tick before callers re-show their outlines, {@link #submit} is called
 * from {@code CreateClient}.
 */
public class Outliner {
	/** Pixel width every drawn outline gets (vanilla's block hit outline is about 2.5). */
	public static final float LINE_PIXELS = 3.0f;

	private static final Outliner INSTANCE = new Outliner();

	private final Map<Object, Entry> boxes = new HashMap<>();

	private static class Entry {
		AABB box;
		int ticksLeft;
		final OutlineParams params = new OutlineParams();
	}

	public static Outliner getInstance() {
		return INSTANCE;
	}

	public OutlineParams showLine(Object slot, Vec3 start, Vec3 end) {
		return new OutlineParams();
	}

	public OutlineParams endChasingLine(Object slot, Vec3 start, Vec3 end, float chasingProgress, boolean lockStart) {
		return new OutlineParams();
	}

	public OutlineParams showAABB(Object slot, AABB bb, int ttl) {
		Entry entry = boxes.computeIfAbsent(slot, k -> new Entry());
		entry.box = bb;
		entry.ticksLeft = ttl;
		return entry.params;
	}

	public OutlineParams showAABB(Object slot, AABB bb) {
		return showAABB(slot, bb, 1);
	}

	public OutlineParams chaseAABB(Object slot, AABB bb) {
		return new OutlineParams();
	}

	public OutlineParams showCluster(Object slot, Iterable<BlockPos> selection) {
		return new OutlineParams();
	}

	public OutlineParams showItem(Object slot, Vec3 pos, ItemStack stack) {
		return new OutlineParams();
	}

	public void keep(Object slot) {
		Entry entry = boxes.get(slot);
		if (entry != null)
			entry.ticksLeft = Math.max(entry.ticksLeft, 1);
	}

	public void remove(Object slot) {
		boxes.remove(slot);
	}

	public Optional<OutlineParams> edit(Object slot) {
		Entry entry = boxes.get(slot);
		return entry == null ? Optional.empty() : Optional.of(entry.params);
	}

	public void tickOutlines() {
		for (Iterator<Entry> it = boxes.values()
			.iterator(); it.hasNext();)
			if (--it.next().ticksLeft < 0)
				it.remove();
	}

	public void clear() {
		boxes.clear();
	}

	/** Draws the boxes of {@link #showAABB}; called from {@code CreateClient} on {@code SubmitCustomGeometryEvent}. */
	public void submit(SubmitCustomGeometryEvent event) {
		if (boxes.isEmpty())
			return;
		Vec3 camera = event.getLevelRenderState().cameraRenderState.pos;
		PoseStack poseStack = event.getPoseStack();
		for (Entry entry : boxes.values()) {
			AABB box = entry.box;
			int color = 0xFF000000 | entry.params.color;
			event.getSubmitNodeCollector()
				.submitCustomGeometry(poseStack, RenderTypes.lines(), (pose, buffer) -> {
					PoseStack local = new PoseStack();
					local.last()
						.set(pose);
					ShapeRenderer.renderShape(local, buffer, Shapes.create(box), -camera.x, -camera.y, -camera.z, color,
						LINE_PIXELS);
				});
		}
	}

	/** Catnip's style setters; values are kept so a real renderer can drop in behind the same API. */
	public static class OutlineParams {
		public int color = 0xFFFFFFFF;
		public float lineWidth = 1 / 32f;
		public boolean lineNormals = true;
		public boolean cull = true;
		public boolean loops;
		public int lightmap = 0xF000F0;
		@Nullable public Direction highlightedFace;
		@Nullable public Object faceTexture, highlightedFaceTexture;

		public OutlineParams colored(int color) {
			this.color = color;
			return this;
		}

		public OutlineParams colored(Color c) {
			return colored(c.getRGB());
		}

		public OutlineParams lightmap(int light) {
			lightmap = light;
			return this;
		}

		public OutlineParams lineWidth(float width) {
			lineWidth = width;
			return this;
		}

		/** Catnip takes a BindableTexture (Create passes AllSpecialTextures); Object until those exist in the port. */
		public OutlineParams withFaceTexture(@Nullable Object texture) {
			faceTexture = texture;
			return this;
		}

		public OutlineParams withFaceTextures(@Nullable Object texture, @Nullable Object highlightTexture) {
			faceTexture = texture;
			highlightedFaceTexture = highlightTexture;
			return this;
		}

		public OutlineParams clearTextures() {
			return withFaceTextures(null, null);
		}

		public OutlineParams highlightFace(@Nullable Direction face) {
			highlightedFace = face;
			return this;
		}

		public OutlineParams disableLineNormals() {
			lineNormals = false;
			return this;
		}

		public OutlineParams disableCull() {
			cull = false;
			return this;
		}

		public OutlineParams loops() {
			loops = true;
			return this;
		}

		public float getLineWidth() {
			return lineWidth;
		}

		@Nullable
		public Direction getHighlightedFace() {
			return highlightedFace;
		}
	}
}
