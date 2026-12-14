package com.simibubi.create.foundation.lib.outliner;

import java.util.Optional;

import org.jspecify.annotations.Nullable;

import com.simibubi.create.foundation.lib.theme.Color;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

/**
 * Placeholder for Catnip's {@code net.createmod.catnip.outliner.Outliner}, written for this port.
 * <p>
 * Same calls and fluent {@link OutlineParams} as Catnip, so ported Create code compiles by import, but <b>nothing is
 * drawn</b>: selection boxes, placement highlights and value-box outlines are invisible until the real renderer is
 * ported (Fly's version is ~1,900 lines with render types and a level-render hook; see docs/catnip-replacements.md).
 * Gameplay does not depend on it.
 */
public class Outliner {
	private static final Outliner INSTANCE = new Outliner();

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
		return new OutlineParams();
	}

	public OutlineParams showAABB(Object slot, AABB bb) {
		return new OutlineParams();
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

	public void keep(Object slot) {}

	public void remove(Object slot) {}

	public Optional<OutlineParams> edit(Object slot) {
		return Optional.empty();
	}

	public void tickOutlines() {}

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
