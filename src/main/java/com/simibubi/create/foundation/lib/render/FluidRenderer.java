package com.simibubi.create.foundation.lib.render;

import org.joml.Matrix4f;
import org.joml.Vector3f;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;

import net.minecraft.client.Minecraft;
import net.minecraft.client.color.block.BlockTintSource;
import net.minecraft.client.renderer.Sheets;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.block.FluidModel;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.client.renderer.texture.TextureAtlasSprite;
import net.minecraft.core.Direction;
import net.minecraft.util.LightCoordsUtil;
import net.neoforged.neoforge.client.fluid.FluidTintSource;
import net.neoforged.neoforge.fluids.FluidStack;

/**
 * White-room replacement for Catnip's FluidRenderer ({@code renderFluidBox}): a box of fluid, textured with the
 * fluid's still sprite (tiled by block units, as Catnip does) and tinted like the fluid, for basins, tanks and
 * spouts. Submitted as custom geometry on the translucent block sheet.
 * <p>
 * 26.1.2: the sprite and tint come from vanilla's {@link FluidModel} ({@code ModelManager.getFluidStateModelSet}),
 * with NeoForge's {@link FluidTintSource#colorAsStack} for stack-specific tints. Glowing fluids are lit at least
 * at their fluid type's light level. Port change: no gas inversion (Create's {@code invertGasses} flag is accepted
 * and ignored; no ported fluid is a gas).
 */
public class FluidRenderer {

	/** Box corners are in block units (0-1) relative to the current pose. */
	public static void renderFluidBox(FluidStack fluid, float xMin, float yMin, float zMin, float xMax, float yMax,
		float zMax, PoseStack ms, SubmitNodeCollector collector, int light, boolean renderBottom,
		boolean invertGasses) {
		if (fluid.isEmpty())
			return;

		FluidModel model = Minecraft.getInstance()
			.getModelManager()
			.getFluidStateModelSet()
			.get(fluid.getFluid()
				.defaultFluidState());
		TextureAtlasSprite sprite = model.stillMaterial()
			.sprite();
		int color = tint(model.tintSource(), fluid);
		int emission = fluid.getFluidType()
			.getLightLevel();
		int packedLight = LightCoordsUtil.max(light, LightCoordsUtil.pack(emission, 0));

		Box box = new Box(sprite, color, packedLight, xMin, yMin, zMin, xMax, yMax, zMax, renderBottom);
		collector.submitCustomGeometry(ms, Sheets.translucentBlockSheet(), box::emit);
	}

	/**
	 * Catnip's renderFluidStream, simplified: a square stream of fluid ({@code radius} half-width) along {@code side}
	 * of the block, {@code progress} (0-1) of the way between the block's middle and that side. Inbound streams grow
	 * from the side towards the middle, outbound ones from the middle out. Drawn with the fluid's still texture.
	 */
	public static void renderFluidStream(FluidStack fluid, Direction side, float radius, float progress,
		boolean inbound, PoseStack ms, SubmitNodeCollector collector, int light) {
		if (fluid.isEmpty() || progress <= 0)
			return;
		float edge = side.getAxisDirection() == Direction.AxisDirection.POSITIVE ? 1 : 0;
		float length = .5f * Math.min(progress, 1);
		float from = inbound ? edge : .5f;
		float to = inbound ? edge + (.5f - edge) * (length * 2) : .5f + (edge - .5f) * (length * 2);
		float a = Math.min(from, to);
		float b = Math.max(from, to);
		float min = .5f - radius;
		float max = .5f + radius;
		switch (side.getAxis()) {
		case X -> renderFluidBox(fluid, a, min, min, b, max, max, ms, collector, light, true, false);
		case Y -> renderFluidBox(fluid, min, a, min, max, b, max, ms, collector, light, true, false);
		case Z -> renderFluidBox(fluid, min, min, a, max, max, b, ms, collector, light, true, false);
		}
	}

	private static int tint(BlockTintSource tintSource, FluidStack fluid) {
		if (tintSource == null)
			return -1;
		int color = tintSource instanceof FluidTintSource fluidTint ? fluidTint.colorAsStack(fluid)
			: tintSource.color(fluid.getFluid()
				.defaultFluidState()
				.createLegacyBlock());
		// Tint sources give RGB; an unset alpha means opaque
		return (color >>> 24) == 0 ? color | 0xFF000000 : color;
	}

	private record Box(TextureAtlasSprite sprite, int color, int light, float x0, float y0, float z0, float x1,
		float y1, float z1, boolean renderBottom) {

		void emit(PoseStack.Pose pose, VertexConsumer vc) {
			for (Direction side : Direction.values()) {
				if (side == Direction.DOWN && !renderBottom)
					continue;
				face(pose, vc, side);
			}
		}

		private void face(PoseStack.Pose pose, VertexConsumer vc, Direction side) {
			// Corners counter-clockwise seen from outside; u / v are the box's extent in block units on that face
			float[][] corners = switch (side) {
				case UP -> new float[][] { { x0, y1, z0 }, { x0, y1, z1 }, { x1, y1, z1 }, { x1, y1, z0 } };
				case DOWN -> new float[][] { { x0, y0, z1 }, { x0, y0, z0 }, { x1, y0, z0 }, { x1, y0, z1 } };
				case NORTH -> new float[][] { { x1, y1, z0 }, { x1, y0, z0 }, { x0, y0, z0 }, { x0, y1, z0 } };
				case SOUTH -> new float[][] { { x0, y1, z1 }, { x0, y0, z1 }, { x1, y0, z1 }, { x1, y1, z1 } };
				case WEST -> new float[][] { { x0, y1, z0 }, { x0, y0, z0 }, { x0, y0, z1 }, { x0, y1, z1 } };
				case EAST -> new float[][] { { x1, y1, z1 }, { x1, y0, z1 }, { x1, y0, z0 }, { x1, y1, z0 } };
			};
			Matrix4f matrix = pose.pose();
			Vector3f normal = pose.transformNormal(side.getUnitVec3f(), new Vector3f());
			Vector3f pos = new Vector3f();
			for (float[] c : corners) {
				float u;
				float v;
				switch (side.getAxis()) {
				case Y -> {
					u = c[0];
					v = c[2];
				}
				case X -> {
					u = c[2];
					v = 1 - c[1];
				}
				default -> {
					u = c[0];
					v = 1 - c[1];
				}
				}
				matrix.transformPosition(c[0], c[1], c[2], pos);
				vc.addVertex(pos.x, pos.y, pos.z, color, sprite.getU(frac(u)), sprite.getV(frac(v)),
					OverlayTexture.NO_OVERLAY, light, normal.x, normal.y, normal.z);
			}
		}

		/** Keeps tiling inside one sprite: whole-block coordinates map to the sprite edge, not past it. */
		private static float frac(float f) {
			if (f >= 0 && f <= 1)
				return f;
			float r = f - (float) Math.floor(f);
			return r == 0 ? 1 : r;
		}
	}

}
