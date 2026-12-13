package com.simibubi.create.content.fluids.tank;

import java.util.ArrayList;
import java.util.List;

import org.jspecify.annotations.Nullable;

import com.simibubi.create.AllSpriteShifts;
import com.simibubi.create.api.connectivity.ConnectivityHandler;
import com.simibubi.create.foundation.block.connected.CTSpriteShiftEntry;
import com.simibubi.create.foundation.model.CTBlockStateModel;

import net.minecraft.client.renderer.block.BlockAndTintGetter;
import net.minecraft.client.renderer.block.dispatch.BlockStateModel;
import net.minecraft.client.renderer.block.dispatch.BlockStateModelPart;
import net.minecraft.client.resources.model.geometry.BakedQuad;
import net.minecraft.client.resources.model.sprite.Material;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.util.TriState;
import net.minecraft.world.level.block.state.BlockState;

/**
 * Port of Create's FluidTankModel: connected textures driven by the tank multiblock
 * ({@link FluidTankCTBehaviour}), and the inner faces between blocks of the same tank left out.
 * <p>
 * 26.1.2 / port changes: a {@link CTBlockStateModel} instead of a 1.21 {@code CTModel}; Create's {@code CullData}
 * model property is worked out per position when the part is wrapped. As in Create, every face is returned as
 * unculled ({@code getQuads(null)}) so the renderer's own culling doesn't hide the tank's outer faces. The creative
 * tank is not ported, so only {@link #standard}.
 */
public class FluidTankModel extends CTBlockStateModel {

	public static FluidTankModel standard(BlockStateModel originalModel) {
		return new FluidTankModel(originalModel, AllSpriteShifts.FLUID_TANK, AllSpriteShifts.FLUID_TANK_TOP,
			AllSpriteShifts.FLUID_TANK_INNER);
	}

	private FluidTankModel(BlockStateModel originalModel, CTSpriteShiftEntry side, CTSpriteShiftEntry top,
		CTSpriteShiftEntry inner) {
		super(originalModel, new FluidTankCTBehaviour(side, top, inner));
	}

	@Override
	protected BlockStateModelPart wrapPart(BlockStateModelPart part, BlockAndTintGetter level, BlockPos pos,
		BlockState state) {
		boolean[] culled = new boolean[6];
		for (Direction d : Direction.Plane.HORIZONTAL)
			culled[d.get3DDataValue()] = ConnectivityHandler.isConnected(level, pos, pos.relative(d));
		return new CulledPart(part, culled);
	}

	private record CulledPart(BlockStateModelPart delegate, boolean[] culled) implements BlockStateModelPart {

		@Override
		public List<BakedQuad> getQuads(@Nullable Direction side) {
			if (side != null)
				return List.of();
			List<BakedQuad> quads = new ArrayList<>();
			for (Direction d : Direction.values()) {
				if (culled[d.get3DDataValue()])
					continue;
				quads.addAll(delegate.getQuads(d));
			}
			quads.addAll(delegate.getQuads(null));
			return quads;
		}

		@Override
		public boolean useAmbientOcclusion() {
			return delegate.useAmbientOcclusion();
		}

		@Override
		public TriState ambientOcclusion() {
			return delegate.ambientOcclusion();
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
