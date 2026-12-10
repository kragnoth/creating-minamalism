package com.simibubi.create.foundation.model;

import java.util.ArrayList;
import java.util.List;

import org.jspecify.annotations.Nullable;
import org.joml.Vector3fc;

import com.simibubi.create.Create;

import net.minecraft.client.model.geom.builders.UVPair;
import net.minecraft.client.renderer.block.BlockAndTintGetter;
import net.minecraft.client.renderer.block.dispatch.BlockStateModel;
import net.minecraft.client.renderer.block.dispatch.BlockStateModelPart;
import net.minecraft.client.renderer.texture.TextureAtlasSprite;
import net.minecraft.client.resources.model.geometry.BakedQuad;
import net.minecraft.client.resources.model.sprite.Material;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.block.state.BlockState;
import net.neoforged.neoforge.client.model.DelegateBlockStateModel;

/**
 * Port of Rust and Rebar's TiledModel to the 26.1.2 model pipeline.
 * <p>
 * Any of this mod's block textures wider than 16 px is a sheet of tiles (128 px = 8x8 blocks).
 * Quads drawn with one get their UVs recomputed from where the face sits in the world, so a
 * run of blocks shows one continuous sheet instead of a grid of identical blocks. Whatever the
 * model JSON's own UVs said, the picture lines up with the world.
 * <p>
 * Position-dependent, so this model returns no geometry key (the default) and is never cached.
 */
public class TiledBlockStateModel extends DelegateBlockStateModel {

	public TiledBlockStateModel(BlockStateModel delegate) {
		super(delegate);
	}

	@Override
	public void collectParts(BlockAndTintGetter level, BlockPos pos, BlockState state, RandomSource random,
		List<BlockStateModelPart> parts) {
		List<BlockStateModelPart> inner = new ArrayList<>();
		delegate.collectParts(level, pos, state, random, inner);
		BlockPos immutable = pos.immutable();
		for (BlockStateModelPart part : inner)
			parts.add(new TiledPart(part, immutable));
	}

	/** No world position (items, falling blocks): the sheet's first tiles. */
	@Override
	@Deprecated
	public void collectParts(RandomSource random, List<BlockStateModelPart> parts) {
		List<BlockStateModelPart> inner = new ArrayList<>();
		delegate.collectParts(random, inner);
		for (BlockStateModelPart part : inner)
			parts.add(new TiledPart(part, BlockPos.ZERO));
	}

	/** How many blocks across a sprite's sheet is: 1 for ordinary 16 px textures and other mods' sprites. */
	static int tilesOf(TextureAtlasSprite sprite) {
		if (!Create.ID.equals(sprite.contents().name().getNamespace()))
			return 1;
		int w = sprite.contents().width();
		return w > 16 && w == sprite.contents().height() ? w / 16 : 1;
	}

	private static BakedQuad retile(BakedQuad q, BlockPos pos, int tiles) {
		Direction d = q.direction();
		TextureAtlasSprite s = q.materialInfo().sprite();
		float[] us = new float[4];
		float[] vs = new float[4];
		float cu = 0, cv = 0;
		for (int k = 0; k < 4; k++) {
			Vector3fc p = q.position(k);
			float x = pos.getX() + p.x();
			float y = pos.getY() + p.y();
			float z = pos.getZ() + p.z();
			// Chosen by axis, not facing, so both sides of a see-through block show the same pixel.
			switch (d.getAxis()) {
			case Z -> {
				us[k] = x;
				vs[k] = -y;
			}
			case X -> {
				us[k] = z;
				vs[k] = -y;
			}
			default -> {
				us[k] = x;
				vs[k] = z;
			}
			}
			cu += us[k] / 4;
			cv += vs[k] / 4;
		}
		// The face's middle says which block's tile it belongs to (edge vertices are ambiguous).
		int bu = Mth.floor(cu);
		int bv = Mth.floor(cv);
		int tu = Math.floorMod(bu, tiles);
		int tv = Math.floorMod(bv, tiles);
		long[] uv = new long[4];
		for (int k = 0; k < 4; k++) {
			float lu = Mth.clamp(us[k] - bu, 0, 1);
			float lv = Mth.clamp(vs[k] - bv, 0, 1);
			uv[k] = UVPair.pack(s.getU((tu + lu) / tiles), s.getV((tv + lv) / tiles));
		}
		return new BakedQuad(q.position0(), q.position1(), q.position2(), q.position3(), uv[0], uv[1], uv[2],
			uv[3], d, q.materialInfo());
	}

	private record TiledPart(BlockStateModelPart delegate, BlockPos pos) implements BlockStateModelPart {

		@Override
		public List<BakedQuad> getQuads(@Nullable Direction direction) {
			List<BakedQuad> quads = delegate.getQuads(direction);
			List<BakedQuad> out = null;
			for (int i = 0; i < quads.size(); i++) {
				BakedQuad q = quads.get(i);
				int tiles = tilesOf(q.materialInfo()
					.sprite());
				if (tiles > 1) {
					if (out == null) {
						out = new ArrayList<>(quads.size());
						for (int k = 0; k < i; k++)
							out.add(quads.get(k));
					}
					out.add(retile(q, pos, tiles));
				} else if (out != null) {
					out.add(q);
				}
			}
			return out == null ? quads : out;
		}

		@Override
		public boolean useAmbientOcclusion() {
			return delegate.useAmbientOcclusion();
		}

		@Override
		public Material.Baked particleMaterial() {
			return delegate.particleMaterial();
		}

		@Override
		@BakedQuad.MaterialFlags
		public int materialFlags() {
			return delegate.materialFlags();
		}
	}
}
