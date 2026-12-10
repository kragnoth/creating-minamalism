package com.simibubi.create;

import java.util.ArrayList;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;

import org.jspecify.annotations.Nullable;

import com.mojang.math.Quadrant;

import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.block.dispatch.BlockModelRotation;
import net.minecraft.client.renderer.block.dispatch.BlockStateModelPart;
import net.minecraft.client.renderer.block.dispatch.ModelState;
import net.minecraft.core.Direction.Axis;
import net.minecraft.resources.Identifier;
import net.neoforged.neoforge.client.event.ModelEvent;
import net.neoforged.neoforge.client.model.standalone.SimpleUnbakedStandaloneModel;
import net.neoforged.neoforge.client.model.standalone.StandaloneModelKey;

/**
 * Port of Create's AllPartialModels (Flywheel PartialModel) onto NeoForge standalone
 * models. Each partial is baked as a single {@link BlockStateModelPart} and looked up
 * from the ModelManager at render time.
 * <p>
 * {@link AxisPartial}s are pre-baked once per axis with the same rotations the
 * shaft/cogwheel blockstates use (axis=x: x90 y90, axis=z: x90 y180), so they line up
 * exactly with the full block models. This replaces Catnip's
 * {@code CachedBuffers.partialFacingVertical}.
 */
public class AllPartialModels {

	private static final List<Partial> ALL = new ArrayList<>();
	private static final List<AxisPartial> ALL_AXIS = new ArrayList<>();

	public static final Partial SHAFT_HALF = block("shaft_half");

	public static final AxisPartial
		SHAFTLESS_LARGE_COGWHEEL = axisBlock("large_cogwheel_shaftless"),
		COGWHEEL_SHAFT = axisBlock("cogwheel_shaft");

	private static Partial block(String path) {
		Partial partial = new Partial(Create.asResource("block/" + path));
		ALL.add(partial);
		return partial;
	}

	private static AxisPartial axisBlock(String path) {
		AxisPartial partial = new AxisPartial(Create.asResource("block/" + path));
		ALL_AXIS.add(partial);
		return partial;
	}

	public static void register(ModelEvent.RegisterStandalone event) {
		for (Partial partial : ALL)
			event.register(partial.key, SimpleUnbakedStandaloneModel.simpleModelWrapper(partial.modelId));
		for (AxisPartial partial : ALL_AXIS)
			for (Axis axis : Axis.values())
				event.register(partial.keys.get(axis),
					SimpleUnbakedStandaloneModel.simpleModelWrapper(partial.modelId, rotationFor(axis)));
	}

	/** Same rotations as Create's axis blockstates (BlockStateGen.axisBlockProvider). */
	private static ModelState rotationFor(Axis axis) {
		return switch (axis) {
			case X -> BlockModelRotation.get(Quadrant.fromXYAngles(Quadrant.R90, Quadrant.R90));
			case Y -> BlockModelRotation.IDENTITY;
			case Z -> BlockModelRotation.get(Quadrant.fromXYAngles(Quadrant.R90, Quadrant.R180));
		};
	}

	public static final class Partial {
		public final Identifier modelId;
		private final StandaloneModelKey<BlockStateModelPart> key;

		private Partial(Identifier modelId) {
			this.modelId = modelId;
			this.key = new StandaloneModelKey<>(modelId::toString);
		}

		public @Nullable BlockStateModelPart get() {
			return Minecraft.getInstance()
				.getModelManager()
				.getStandaloneModel(key);
		}
	}

	public static final class AxisPartial {
		public final Identifier modelId;
		private final Map<Axis, StandaloneModelKey<BlockStateModelPart>> keys = new EnumMap<>(Axis.class);

		private AxisPartial(Identifier modelId) {
			this.modelId = modelId;
			for (Axis axis : Axis.values())
				keys.put(axis, new StandaloneModelKey<>(() -> modelId + "#axis=" + axis.getSerializedName()));
		}

		public @Nullable BlockStateModelPart get(Axis axis) {
			return Minecraft.getInstance()
				.getModelManager()
				.getStandaloneModel(keys.get(axis));
		}
	}

}
