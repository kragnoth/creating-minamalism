package com.simibubi.create;

import java.util.ArrayList;
import java.util.EnumMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.function.Function;

import org.jspecify.annotations.Nullable;

import com.mojang.math.Quadrant;
import com.simibubi.create.content.fluids.FluidTransportBehaviour;
import com.simibubi.create.foundation.utility.Iterate;

import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.block.dispatch.BlockModelRotation;
import net.minecraft.client.renderer.block.dispatch.BlockStateModelPart;
import net.minecraft.client.renderer.block.dispatch.ModelState;
import net.minecraft.core.Direction;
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
 * {@link DirectionalPartial}s are authored pointing UP and pre-baked once per facing with
 * the same rotations Create's directional/axis blockstates use (e.g. east: x90 y90,
 * south: x90 y180), so they line up exactly with the full block models. This replaces
 * Catnip's {@code CachedBuffers.partialFacingVertical} / {@code rotateToFaceVertical}.
 * {@link #horizontalBlock} partials are authored facing NORTH and baked with the y
 * rotations of Create's horizontal blockstates instead (east y90, south y180, west y270).
 */
public class AllPartialModels {

	private static final List<Partial> ALL = new ArrayList<>();
	private static final List<DirectionalPartial> ALL_DIRECTIONAL = new ArrayList<>();

	public static final Partial SHAFT_HALF = block("shaft_half");

	public static final Partial BELT_PULLEY = block("belt_pulley"), BELT_START = block("belt/start"),
		ROPE_COIL = block("rope_pulley/rope_coil"), ROPE_HALF = block("rope_pulley/rope_half"), // C4
		ROPE_HALF_MAGNET = block("rope_pulley/rope_half_magnet"), // C4
		HOSE_COIL = block("hose_pulley/hose_coil"), HOSE = block("hose_pulley/rope"), // F1
		HOSE_MAGNET = block("hose_pulley/pulley_magnet"), HOSE_HALF = block("hose_pulley/rope_half"), // F1
		HOSE_HALF_MAGNET = block("hose_pulley/rope_half_magnet"), // F1
		BELT_MIDDLE = block("belt/middle"), BELT_END = block("belt/end"), BELT_START_BOTTOM = block("belt/start_bottom"),
		BELT_MIDDLE_BOTTOM = block("belt/middle_bottom"), BELT_END_BOTTOM = block("belt/end_bottom"),
		BELT_DIAGONAL_START = block("belt/diagonal_start"), BELT_DIAGONAL_MIDDLE = block("belt/diagonal_middle"),
		BELT_DIAGONAL_END = block("belt/diagonal_end"),
		ANDESITE_BELT_COVER_X = block("belt_cover/andesite_belt_cover_x"),
		ANDESITE_BELT_COVER_Z = block("belt_cover/andesite_belt_cover_z");
	public static final Partial GAUGE_DIAL = block("gauge/dial");
	public static final Partial MILLSTONE_COG = block("millstone/inner");
	public static final Partial ENCASED_FAN_INNER = block("encased_fan/propeller");
	public static final Partial GAUGE_HEAD_SPEED = block("gauge/speedometer/head");
	public static final Partial GAUGE_HEAD_STRESS = block("gauge/stressometer/head");

	public static final DirectionalPartial
		SHAFTLESS_LARGE_COGWHEEL = directionalBlock("large_cogwheel_shaftless"),
		SHAFTLESS_COGWHEEL = directionalBlock("cogwheel_shaftless"),
		COGWHEEL_SHAFT = directionalBlock("cogwheel_shaft"),
		WATER_WHEEL = directionalBlock("water_wheel/wheel");

	public static final DirectionalPartial MECHANICAL_PRESS_HEAD = horizontalBlock("mechanical_press/head");
	public static final Partial MECHANICAL_MIXER_POLE = block("mechanical_mixer/pole"),
		MECHANICAL_MIXER_HEAD = block("mechanical_mixer/head");

	/** Create: DRILL_HEAD (mechanical drill). */
	public static final Partial DRILL_HEAD = block("mechanical_drill/head");

	public static final Partial MECHANICAL_PUMP_COG = block("mechanical_pump/cog"),
		FLUID_PIPE_CASING = block("fluid_pipe/casing");

	public static final Partial FUNNEL_FLAP = block("funnel/flap"), BELT_FUNNEL_FLAP = block("belt_funnel/flap");
	public static final Partial DEPLOYER_POLE = block("deployer/pole"),
		DEPLOYER_HAND_POINTING = block("deployer/hand_pointing"),
		DEPLOYER_HAND_PUNCHING = block("deployer/hand_punching"),
		DEPLOYER_HAND_HOLDING = block("deployer/hand_holding");

	// M2: mechanical saw blades, as Create's.
	public static final Partial SAW_BLADE_HORIZONTAL_ACTIVE = block("mechanical_saw/blade_horizontal_active"),
		SAW_BLADE_HORIZONTAL_INACTIVE = block("mechanical_saw/blade_horizontal_inactive"),
		SAW_BLADE_HORIZONTAL_REVERSED = block("mechanical_saw/blade_horizontal_reversed"),
		SAW_BLADE_VERTICAL_ACTIVE = block("mechanical_saw/blade_vertical_active"),
		SAW_BLADE_VERTICAL_INACTIVE = block("mechanical_saw/blade_vertical_inactive"),
		SAW_BLADE_VERTICAL_REVERSED = block("mechanical_saw/blade_vertical_reversed");

	/** Create: PIPE_ATTACHMENTS, the rim / connection / drain parts of pipe ends, one per side. */
	public static final Map<FluidTransportBehaviour.AttachmentTypes.ComponentPartials, Map<Direction, Partial>> PIPE_ATTACHMENTS =
		new EnumMap<>(FluidTransportBehaviour.AttachmentTypes.ComponentPartials.class);

	/** Create: metal_girder/bracket_<side>, one per horizontal side (ConnectedGirderModel). */
	public static final Map<Direction, Partial> METAL_GIRDER_BRACKETS = new EnumMap<>(Direction.class);

	static {
		for (Direction d : Iterate.horizontalDirections)
			METAL_GIRDER_BRACKETS.put(d, block("metal_girder/bracket_" + d.getSerializedName()));
		for (FluidTransportBehaviour.AttachmentTypes.ComponentPartials type : FluidTransportBehaviour.AttachmentTypes.ComponentPartials
			.values()) {
			Map<Direction, Partial> map = new EnumMap<>(Direction.class);
			for (Direction d : Direction.values())
				map.put(d, block("fluid_pipe/" + type.name()
					.toLowerCase(Locale.ROOT) + "/" + d.getSerializedName()));
			PIPE_ATTACHMENTS.put(type, map);
		}
	}

	public static final Partial SPOUT_TOP = block("spout/top"), SPOUT_MIDDLE = block("spout/middle"),
		SPOUT_BOTTOM = block("spout/bottom");

	// Blaze burner (L5): the blaze head states, goggles, flame and the two rod rings, as Create's.
	public static final Partial BLAZE_INERT = block("blaze_burner/blaze/inert"),
		BLAZE_SUPER_ACTIVE = block("blaze_burner/blaze/super_active"),
		BLAZE_GOGGLES = block("blaze_burner/goggles"), BLAZE_GOGGLES_SMALL = block("blaze_burner/goggles_small"),
		BLAZE_IDLE = block("blaze_burner/blaze/idle"), BLAZE_ACTIVE = block("blaze_burner/blaze/active"),
		BLAZE_SUPER = block("blaze_burner/blaze/super"), BLAZE_BURNER_FLAME = block("blaze_burner/flame"),
		BLAZE_BURNER_RODS = block("blaze_burner/rods_small"), BLAZE_BURNER_RODS_2 = block("blaze_burner/rods_large"),
		BLAZE_BURNER_SUPER_RODS = block("blaze_burner/superheated_rods_small"),
		BLAZE_BURNER_SUPER_RODS_2 = block("blaze_burner/superheated_rods_large");

	// Steam engine and boiler gauge (M1), as Create's.
	// Mechanical arm (Create: ARM_*)
	public static final Partial ARM_COG = block("mechanical_arm/cog"), ARM_BASE = block("mechanical_arm/base"),
		ARM_LOWER_BODY = block("mechanical_arm/lower_body"), ARM_UPPER_BODY = block("mechanical_arm/upper_body"),
		ARM_CLAW_BASE = block("mechanical_arm/claw_base"),
		ARM_CLAW_BASE_GOGGLES = block("mechanical_arm/claw_base_goggles"),
		ARM_CLAW_GRIP_UPPER = block("mechanical_arm/upper_claw_grip"),
		ARM_CLAW_GRIP_LOWER = block("mechanical_arm/lower_claw_grip");

	public static final Partial ENGINE_PISTON = block("steam_engine/piston"), ENGINE_LINKAGE = block("steam_engine/linkage"),
		ENGINE_CONNECTOR = block("steam_engine/shaft_connector"), BOILER_GAUGE = block("steam_engine/gauge"),
		BOILER_GAUGE_DIAL = block("steam_engine/gauge_dial");

	// M4
	public static final Partial HAND_CRANK_HANDLE = block("hand_crank/handle"),
		SPEED_CONTROLLER_BRACKET = block("rotation_speed_controller/bracket");

	// C1a
	public static final Partial BEARING_TOP = block("bearing/top"),
		COPPER_BACKTANK_SHAFT = block("copper_backtank/block_shaft_input"), // E1
		COPPER_BACKTANK_COGS = block("copper_backtank/block_cogs"),
		NETHERITE_BACKTANK_SHAFT = block("netherite_backtank/block_shaft_input"),
		NETHERITE_BACKTANK_COGS = block("netherite_backtank/block_cogs"),
		COPPER_BACKTANK_BODY = block("copper_backtank/block"), // E1: the worn backtank (BacktankArmorLayer)
		NETHERITE_BACKTANK_BODY = block("netherite_backtank/block"),
		BEARING_TOP_WOODEN = block("bearing/top_wooden");

	private static Partial block(String path) {
		Partial partial = new Partial(Create.asResource("block/" + path));
		ALL.add(partial);
		return partial;
	}

	private static DirectionalPartial directionalBlock(String path) {
		DirectionalPartial partial = new DirectionalPartial(Create.asResource("block/" + path), AllPartialModels::rotationFor);
		ALL_DIRECTIONAL.add(partial);
		return partial;
	}

	private static DirectionalPartial horizontalBlock(String path) {
		DirectionalPartial partial =
			new DirectionalPartial(Create.asResource("block/" + path), AllPartialModels::horizontalRotationFor);
		ALL_DIRECTIONAL.add(partial);
		return partial;
	}

	public static void register(ModelEvent.RegisterStandalone event) {
		for (Partial partial : ALL)
			event.register(partial.key, SimpleUnbakedStandaloneModel.simpleModelWrapper(partial.modelId));
		for (DirectionalPartial partial : ALL_DIRECTIONAL)
			for (Direction facing : Direction.values())
				event.register(partial.keys.get(facing),
					SimpleUnbakedStandaloneModel.simpleModelWrapper(partial.modelId, partial.rotations.apply(facing)));
	}

	/**
	 * Same rotations as Create's directional blockstates (BlockStateGen.directionalBlock);
	 * the positive directions match the axis blockstates (axisBlockProvider).
	 */
	private static ModelState rotationFor(Direction facing) {
		return switch (facing) {
			case UP -> BlockModelRotation.IDENTITY;
			case DOWN -> BlockModelRotation.get(Quadrant.fromXYAngles(Quadrant.R180, Quadrant.R0));
			case NORTH -> BlockModelRotation.get(Quadrant.fromXYAngles(Quadrant.R90, Quadrant.R0));
			case SOUTH -> BlockModelRotation.get(Quadrant.fromXYAngles(Quadrant.R90, Quadrant.R180));
			case EAST -> BlockModelRotation.get(Quadrant.fromXYAngles(Quadrant.R90, Quadrant.R90));
			case WEST -> BlockModelRotation.get(Quadrant.fromXYAngles(Quadrant.R90, Quadrant.R270));
		};
	}

	/** Same rotations as Create's horizontal blockstates (BlockStateGen.horizontalBlock); up/down unrotated. */
	private static ModelState horizontalRotationFor(Direction facing) {
		return switch (facing) {
			case UP, DOWN, NORTH -> BlockModelRotation.IDENTITY;
			case EAST -> BlockModelRotation.get(Quadrant.fromXYAngles(Quadrant.R0, Quadrant.R90));
			case SOUTH -> BlockModelRotation.get(Quadrant.fromXYAngles(Quadrant.R0, Quadrant.R180));
			case WEST -> BlockModelRotation.get(Quadrant.fromXYAngles(Quadrant.R0, Quadrant.R270));
		};
	}

	public static final class Partial {
		public final Identifier modelId;
		private final StandaloneModelKey<BlockStateModelPart> key;

		private Partial(Identifier modelId) {
			this.modelId = modelId;
			this.key = new StandaloneModelKey<>(modelId::toString);
		}

		/**
		 * Flywheel's {@code PartialModel.of} for addons: a standalone model registered with the port's own partials.
		 * Call it before models register (e.g. from a static field initialised in the mod constructor).
		 */
		public static Partial of(Identifier modelId) {
			Partial partial = new Partial(modelId);
			ALL.add(partial);
			return partial;
		}

		public @Nullable BlockStateModelPart get() {
			return Minecraft.getInstance()
				.getModelManager()
				.getStandaloneModel(key);
		}
	}

	public static final class DirectionalPartial {
		public final Identifier modelId;
		private final Function<Direction, ModelState> rotations;
		private final Map<Direction, StandaloneModelKey<BlockStateModelPart>> keys = new EnumMap<>(Direction.class);

		private DirectionalPartial(Identifier modelId, Function<Direction, ModelState> rotations) {
			this.modelId = modelId;
			this.rotations = rotations;
			for (Direction facing : Direction.values())
				keys.put(facing, new StandaloneModelKey<>(() -> modelId + "#facing=" + facing.getSerializedName()));
		}

		public @Nullable BlockStateModelPart get(Direction facing) {
			return Minecraft.getInstance()
				.getModelManager()
				.getStandaloneModel(keys.get(facing));
		}

		/**
		 * Addon partial baked once per facing with Create's directional blockstate rotations (UP = as authored).
		 * Call before models register, like {@link Partial#of}.
		 */
		public static DirectionalPartial of(Identifier modelId) {
			DirectionalPartial partial = new DirectionalPartial(modelId, AllPartialModels::rotationFor);
			ALL_DIRECTIONAL.add(partial);
			return partial;
		}

		/** Same, with Create's horizontal blockstate rotations (NORTH = as authored; UP / DOWN unrotated). */
		public static DirectionalPartial horizontal(Identifier modelId) {
			DirectionalPartial partial = new DirectionalPartial(modelId, AllPartialModels::horizontalRotationFor);
			ALL_DIRECTIONAL.add(partial);
			return partial;
		}

		/** Oriented along the positive direction of {@code axis} (as axis blockstates are). */
		public @Nullable BlockStateModelPart get(Axis axis) {
			return get(Direction.get(Direction.AxisDirection.POSITIVE, axis));
		}
	}

}
