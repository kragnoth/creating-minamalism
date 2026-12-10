package com.simibubi.create.content.kinetics.waterwheel;

import com.simibubi.create.AllPartialModels;
import com.simibubi.create.content.kinetics.base.KineticBlockEntityRenderer;
import com.simibubi.create.content.kinetics.base.KineticRenderState;

import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
import net.minecraft.world.phys.AABB;

/**
 * Port of Create's WaterWheelRenderer.
 * <ul>
 * <li>Small wheel: the frame is the normal block model; the wheel partial
 * (water_wheel/wheel, an OBJ model) spins, oriented to the block's FACING.</li>
 * <li>Large wheel: the block is invisible in the chunk mesh and its own blockstate model
 * (large_water_wheel/block or block_extension, also OBJ) spins.</li>
 * </ul>
 * Not ported yet: re-texturing the wheel to the applied planks/log (Create builds a
 * re-skinned model per wood type at runtime). The models' textures are set to spruce,
 * Create's default material.
 */
public class WaterWheelRenderer<T extends WaterWheelBlockEntity> extends KineticBlockEntityRenderer<T> {

	protected final boolean large;

	public WaterWheelRenderer(BlockEntityRendererProvider.Context context, boolean large) {
		super(context);
		this.large = large;
	}

	public static <T extends WaterWheelBlockEntity> WaterWheelRenderer<T> standard(BlockEntityRendererProvider.Context context) {
		return new WaterWheelRenderer<>(context, false);
	}

	public static <T extends WaterWheelBlockEntity> WaterWheelRenderer<T> large(BlockEntityRendererProvider.Context context) {
		return new WaterWheelRenderer<>(context, true);
	}

	@Override
	public AABB getRenderBoundingBox(T blockEntity) {
		return new AABB(blockEntity.getBlockPos()).inflate(blockEntity.getSize());
	}

	@Override
	protected void extractModel(T be, KineticRenderState state) {
		if (large) {
			super.extractModel(be, state);
			return;
		}
		state.renderBlockModel = false;
		state.partial = null;
		state.secondaryPart = null;
		state.orientedPart = AllPartialModels.WATER_WHEEL.get(be.getBlockState()
			.getValue(WaterWheelBlock.FACING));
	}

}
