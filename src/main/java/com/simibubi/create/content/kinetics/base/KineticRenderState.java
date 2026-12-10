package com.simibubi.create.content.kinetics.base;

import java.util.EnumMap;
import java.util.Map;

import org.jspecify.annotations.Nullable;

import net.minecraft.client.renderer.block.BlockModelRenderState;
import net.minecraft.client.renderer.block.dispatch.BlockStateModelPart;
import net.minecraft.client.renderer.blockentity.state.BlockEntityRenderState;
import net.minecraft.core.Direction;
import net.minecraft.core.Direction.Axis;

/**
 * Render state for kinetic block entities (26.1.2 splits BE rendering into
 * extract -> state -> submit). Holds either a full block model ({@link #model}) or a
 * partial model ({@link #partial}) plus the rotation to apply.
 */
public class KineticRenderState extends BlockEntityRenderState {

	/** Block model resolved from the rendered block state. */
	public final BlockModelRenderState model = new BlockModelRenderState();
	public boolean renderBlockModel;

	/** Optional partial model, oriented towards {@link #partialFacing}. */
	public @Nullable BlockStateModelPart partial;
	public Direction partialFacing = Direction.UP;

	/** Optional pre-oriented partial (baked per axis), rotated by {@link #angle}. */
	public @Nullable BlockStateModelPart orientedPart;

	/** Optional second pre-oriented partial with its own angle (large cog shaft). */
	public @Nullable BlockStateModelPart secondaryPart;
	public float secondaryAngle;

	/** Optional pre-oriented part that does not rotate, moved down by {@link #staticPartDrop} blocks (press head). */
	public @Nullable BlockStateModelPart staticPart;
	public float staticPartDrop;

	public Axis axis = Axis.Y;
	public float partialTicks;

	/** Rotation angle in radians around {@link #axis}. */
	public float angle;

	/** Per-direction shaft half angles, used by renderers with several rotating parts (gearbox). */
	public final Map<Direction, Float> halfAngles = new EnumMap<>(Direction.class);

}
