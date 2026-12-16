package com.simibubi.create.infrastructure.config;

import java.util.LinkedHashMap;
import java.util.Map;

import com.simibubi.create.Create;

import net.minecraft.resources.Identifier;
import net.neoforged.neoforge.common.ModConfigSpec;

import com.simibubi.create.content.fluids.transfer.FluidManipulationBehaviour.BottomlessFluidMode;
/**
 * Minimal stand-in for Create's config tree (CServer/CKinetics/CStress). Only the values
 * the ported code reads are exposed. Registered as COMMON so it is always loaded.
 * <p>
 * Stress defaults are Create's (set via CStress.setImpact/setCapacity in AllBlocks).
 * When porting a new kinetic block, add its default to {@link #DEFAULT_IMPACTS} or
 * {@link #DEFAULT_CAPACITIES}; blocks not listed have 0.
 */
public class AllConfigs {

	// Create's per-block defaults, in stress units at 1 RPM. Keyed by registry path in the create namespace.
	private static final Map<String, Double> DEFAULT_IMPACTS = new LinkedHashMap<>();
	private static final Map<String, Double> DEFAULT_CAPACITIES = new LinkedHashMap<>();

	static {
		DEFAULT_IMPACTS.put("shaft", 0d);
		DEFAULT_IMPACTS.put("cogwheel", 0d);
		DEFAULT_IMPACTS.put("large_cogwheel", 0d);
		DEFAULT_IMPACTS.put("gearbox", 0d);
		DEFAULT_IMPACTS.put("gearshift", 0d);
		DEFAULT_IMPACTS.put("clutch", 0d);
		DEFAULT_IMPACTS.put("encased_chain_drive", 0d);
		DEFAULT_IMPACTS.put("adjustable_chain_gearshift", 0d);
		DEFAULT_IMPACTS.put("mechanical_press", 8d);
		DEFAULT_IMPACTS.put("millstone", 4d);
		DEFAULT_IMPACTS.put("crushing_wheel", 8d);
		DEFAULT_IMPACTS.put("mechanical_mixer", 4d);
		DEFAULT_IMPACTS.put("mechanical_pump", 4d);
		DEFAULT_IMPACTS.put("encased_fan", 2d);
		DEFAULT_IMPACTS.put("deployer", 4d);
		DEFAULT_IMPACTS.put("mechanical_arm", 2d);
		DEFAULT_IMPACTS.put("mechanical_saw", 4d); // M2
		DEFAULT_IMPACTS.put("mechanical_drill", 4.0d); // drill
		DEFAULT_IMPACTS.put("mechanical_bearing", 4.0d); // C1a
		DEFAULT_IMPACTS.put("mechanical_piston", 4.0d); // C3
		DEFAULT_IMPACTS.put("sticky_mechanical_piston", 4.0d); // C3
		DEFAULT_IMPACTS.put("rope_pulley", 4.0d); // C4
		DEFAULT_IMPACTS.put("hose_pulley", 4.0d); // F1
		DEFAULT_IMPACTS.put("copper_backtank", 4.0d); // E1
		DEFAULT_IMPACTS.put("netherite_backtank", 4.0d); // E1

		DEFAULT_CAPACITIES.put("creative_motor", 16384d);
		DEFAULT_CAPACITIES.put("water_wheel", 32d);
		DEFAULT_CAPACITIES.put("large_water_wheel", 128d);
		DEFAULT_CAPACITIES.put("steam_engine", 1024d);
		// Not in Create: per flowing hydro dam, provided through its housings at 8 RPM (= 1024 SU, 2x a large wheel)
		DEFAULT_CAPACITIES.put("hydro_dam", 128d);
		DEFAULT_CAPACITIES.put("copper_valve_handle", 8.0d); // M4
		DEFAULT_CAPACITIES.put("hand_crank", 8.0d); // M4
		DEFAULT_CAPACITIES.put("windmill_bearing", 512.0d); // C1a
	}

	private static final ModConfigSpec.Builder BUILDER = new ModConfigSpec.Builder();

	static {
		BUILDER.push("kinetics");
	}

	public static final ModConfigSpec.BooleanValue DISABLE_STRESS = BUILDER
		.comment("Disable the Stress mechanic altogether.")
		.define("disableStress", false);

	// Not in Create: gear tooth skipping (see content/kinetics/slip/GearSlipping)
	public static final ModConfigSpec.BooleanValue GEAR_SLIPPING = BUILDER
		.comment("Gear tooth skipping: a slightly overstressed network keeps running instead of stopping.",
			"The first gear mesh out from the strongest source slips (smoke, grinding) and everything past it",
			"turns at capacity / stress of its normal speed. Only where gears mesh; pure shaft lines still stop.",
			"On for testing; planned to ship off by default.")
		.define("gearSlipping", true);

	public static final ModConfigSpec.DoubleValue GEAR_SLIP_THRESHOLD = BUILDER
		.comment("Largest stress / capacity ratio that slips instead of overstressing (1.25 = up to 125% load).")
		.defineInRange("gearSlipThreshold", 1.25, 1.0, 4.0);

	public static final ModConfigSpec.IntValue MAX_ROTATION_SPEED = BUILDER
		.comment("Maximum allowed rotation speed for any kinetic block (RPM).")
		.defineInRange("maxRotationSpeed", 256, 64, 4096);

	public static final ModConfigSpec.IntValue CRUSHING_DAMAGE = BUILDER
		.comment("Damage dealt per hit to a mob caught between two crushing wheels.")
		.defineInRange("crushingDamage", 4, 0, 10);

	public static final ModConfigSpec.IntValue KINETIC_VALIDATION_FREQUENCY = BUILDER
		.comment("Ticks between validation checks of kinetic sources.")
		.defineInRange("kineticValidationFrequency", 60, 5, 1200);

	public static final ModConfigSpec.IntValue MEDIUM_SPEED = BUILDER
		.comment("Minimum speed of rotation to be considered 'medium' (RPM).")
		.defineInRange("mediumSpeed", 30, 1, 4096);

	public static final ModConfigSpec.IntValue FAST_SPEED = BUILDER
		.comment("Minimum speed of rotation to be considered 'fast' (RPM).")
		.defineInRange("fastSpeed", 100, 1, 65535);

	// Create: CRecipes.allowShapelessInMixer
	public static final ModConfigSpec.BooleanValue ALLOW_SHAPELESS_IN_MIXER = BUILDER
		.comment("When true, allows any shapeless crafting recipes to be processed by a Mechanical Mixer + Basin.")
		.define("allowShapelessInMixer", true);

	// Create: CRecipes.allowShapedSquareInPress
	public static final ModConfigSpec.BooleanValue ALLOW_SHAPED_SQUARE_IN_PRESS = BUILDER
		.comment("When true, allows any shaped crafting recipes with 2x2 or 3x3 squares of one item to be processed by a Mechanical Press + Basin.")
		.define("allowShapedSquareInPress", true);

	// Create: CKinetics.maxBeltLength
	public static final ModConfigSpec.IntValue MAX_BELT_LENGTH = BUILDER
		.comment("Maximum length in blocks of mechanical belts.")
		.defineInRange("maxBeltLength", 20, 5, Integer.MAX_VALUE);

	// Create: CKinetics.ignoreDeployerAttacks
	public enum DeployerAggroSetting {
		ALL, CREEPERS, NONE
	}

	public static final ModConfigSpec.EnumValue<DeployerAggroSetting> IGNORE_DEPLOYER_ATTACKS = BUILDER
		.comment("Select what mobs should ignore Deployers when attacked by them.")
		.defineEnum("ignoreDeployerAttacks", DeployerAggroSetting.CREEPERS);
	// M4: Create: CKinetics.crankHungerMultiplier
	public static final ModConfigSpec.DoubleValue CRANK_HUNGER_MULTIPLIER = BUILDER
		.comment("multiplier used for calculating exhaustion from speed when a crank is turned.")
		.defineInRange("crankHungerMultiplier", .01d, 0, 1);
	// C1p: Create: CKinetics.maxChassisRange
	public static final ModConfigSpec.IntValue MAX_CHASSIS_RANGE = BUILDER
		.comment("Maximum value of a chassis attachment range.")
		.defineInRange("maxChassisRange", 16, 1, Integer.MAX_VALUE);
	// C1a: Create: CKinetics.maxBlocksMoved
	public static final ModConfigSpec.IntValue MAX_BLOCKS_MOVED = BUILDER
		.comment("Maximum amount of blocks in a structure movable by Pistons, Bearings or other means.")
		.defineInRange("maxBlocksMoved", 2048, 1, Integer.MAX_VALUE);
	// C1s2: Create: CKinetics.moveItemsToStorage
	public static final ModConfigSpec.BooleanValue MOVE_ITEMS_TO_STORAGE = BUILDER
		.comment("Whether items mined or harvested by contraptions should be placed in their mounted storage.")
		.define("moveItemsToStorage", true);
	// C2a port addition (not in Create)
	public static final ModConfigSpec.BooleanValue MOUNT_ANY_STORAGE = BUILDER
		.comment("[Port addition] Let other mods' storage blocks (any block entity with an item inventory) work as",
			"contraption storage, keeping their own slot sizes and settings. Vanilla and Create blocks are unaffected.",
			"A mod's own Create compat always takes priority. Restart to apply.")
		.define("mountAnyStorage", true);
	// E1: Create: CEquipment.airInBacktank / enchantedBacktankCapacity
	public static final ModConfigSpec.IntValue AIR_IN_BACKTANK = BUILDER
		.comment("The total amount of air a backtank can hold (seconds of breathing underwater).")
		.defineInRange("airInBacktank", 900, 1, Integer.MAX_VALUE);
	public static final ModConfigSpec.IntValue ENCHANTED_BACKTANK_CAPACITY = BUILDER
		.comment("The volume of air added by each level of the backtank's Capacity enchantment.")
		.defineInRange("enchantedBacktankCapacity", 300, 1, Integer.MAX_VALUE);
	// C3: Create: CKinetics.stabiliseStableContraptions
	public static final ModConfigSpec.BooleanValue STABILISE_STABLE_CONTRAPTIONS = BUILDER
		.comment("Whether stabilised bearings create a separated entity even on non-rotating contraptions.")
		.define("stabiliseStableContraptions", false);
	// C4: Create: CKinetics.maxRopeLength
	public static final ModConfigSpec.IntValue MAX_ROPE_LENGTH = BUILDER
		.comment("Max length of rope available off a Rope Pulley.")
		.defineInRange("maxRopeLength", 384, 1, Integer.MAX_VALUE);
	// C1a: Create: CKinetics.maxPistonPoles
	public static final ModConfigSpec.IntValue MAX_PISTON_POLES = BUILDER
		.comment("Maximum amount of extension poles behind a Mechanical Piston.")
		.defineInRange("maxPistonPoles", 64, 1, Integer.MAX_VALUE);
	// C1a: Create: CKinetics.minimumWindmillSails
	public static final ModConfigSpec.IntValue MINIMUM_WINDMILL_SAILS = BUILDER
		.comment("Amount of sail-type blocks required for a windmill to assemble successfully.")
		.defineInRange("minimumWindmillSails", 8, 0, Integer.MAX_VALUE);
	// C1a: Create: CKinetics.noDropWhenContraptionReplaceBlocks
	public static final ModConfigSpec.BooleanValue NO_DROP_WHEN_CONTRAPTION_REPLACE_BLOCKS = BUILDER
		.comment("Whether to prevent block dropping when contraption is placed inside in-world blocks.")
		.define("noDropWhenContraptionReplaceBlocks", false);
	// C1a: Create: CKinetics.windmillSailsPerRPM
	public static final ModConfigSpec.IntValue WINDMILL_SAILS_PER_RPM = BUILDER
		.comment("Number of sail-type blocks required to increase windmill speed by 1RPM.")
		.defineInRange("windmillSailsPerRPM", 8, 1, Integer.MAX_VALUE);

	private static final Map<String, ModConfigSpec.DoubleValue> IMPACTS = new LinkedHashMap<>();
	private static final Map<String, ModConfigSpec.DoubleValue> CAPACITIES = new LinkedHashMap<>();

	static {
		BUILDER.comment("[in Stress Units]",
				"Configure the individual stress impact of mechanical blocks. Note that this cost is doubled for every speed increase it receives.")
			.push("stressImpact");
		DEFAULT_IMPACTS.forEach((id, value) -> IMPACTS.put(id, BUILDER.defineInRange(id, value, 0, Double.MAX_VALUE)));
		BUILDER.pop();

		BUILDER.comment("[in Stress Units]", "Configure how much stress a source can accommodate for.")
			.push("stressCapacity");
		DEFAULT_CAPACITIES.forEach((id, value) -> CAPACITIES.put(id, BUILDER.defineInRange(id, value, 0, Double.MAX_VALUE)));
		BUILDER.pop();

		BUILDER.pop();
	}

	static {
		BUILDER.push("recipes");
	}

	public static final ModConfigSpec.BooleanValue BULK_PRESSING = BUILDER
		.comment("Allow the Mechanical Press to process entire stacks at a time.")
		.define("bulkPressing", false);
	// M2: mechanical saw
	public static final ModConfigSpec.BooleanValue BULK_CUTTING = BUILDER
		.comment("Allow the Mechanical Saw to process entire stacks at a time.")
		.define("bulkCutting", false);
	public static final ModConfigSpec.BooleanValue ALLOW_STONECUTTING_ON_SAW = BUILDER
		.comment("Allow any stonecutting recipes to be processed by a Mechanical Saw.")
		.define("allowStonecuttingOnSaw", true);

	static {
		BUILDER.pop();
	}

	// Create: CFluids (the options of the ported fluid blocks)
	static {
		BUILDER.push("fluids");
	}

	public static final ModConfigSpec.IntValue FLUID_TANK_CAPACITY = BUILDER
		.comment("[in Buckets]", "The amount of liquid a tank can hold per block.")
		.defineInRange("fluidTankCapacity", 8, 1, Integer.MAX_VALUE);

	public static final ModConfigSpec.IntValue FLUID_TANK_MAX_HEIGHT = BUILDER
		.comment("[in Blocks]", "The maximum height a fluid tank can reach.")
		.defineInRange("fluidTankMaxHeight", 32, 1, Integer.MAX_VALUE);

	public static final ModConfigSpec.IntValue MECHANICAL_PUMP_RANGE = BUILDER
		.comment("[in Blocks]", "The maximum distance a mechanical pump can push or pull liquids on either side.")
		.defineInRange("mechanicalPumpRange", 16, 1, Integer.MAX_VALUE);

	// F1: Create: CFluids hose pulley options
	public static final ModConfigSpec.IntValue HOSE_PULLEY_RANGE = BUILDER
		.comment("[in Blocks]", "The maximum distance a hose pulley can draw fluid blocks from.")
		.defineInRange("hosePulleyRange", 128, 1, Integer.MAX_VALUE);

	public static final ModConfigSpec.IntValue HOSE_PULLEY_BLOCK_THRESHOLD = BUILDER
		.comment("[in Blocks]", "[-1 to disable this behaviour]",
			"The minimum amount of fluid blocks the hose pulley needs to find before deeming it an infinite source.")
		.defineInRange("hosePulleyBlockThreshold", 10000, -1, Integer.MAX_VALUE);

	public static final ModConfigSpec.BooleanValue FILL_INFINITE = BUILDER
		.comment("Whether hose pulleys should continue filling up above-threshold sources.")
		.define("fillInfinite", false);

	public static final ModConfigSpec.EnumValue<BottomlessFluidMode> BOTTOMLESS_FLUID_MODE = BUILDER
		.comment("Configure which fluids can be drained infinitely.")
		.defineEnum("bottomlessFluidMode", BottomlessFluidMode.ALLOW_BY_TAG);

	public static final ModConfigSpec.BooleanValue FLUID_FILL_PLACE_FLUID_SOURCE_BLOCKS = BUILDER
		.comment("Whether hose pulleys should be allowed to place fluid sources.")
		.define("fluidFillPlaceFluidSourceBlocks", true);
	public static final ModConfigSpec.BooleanValue PIPES_PLACE_FLUID_SOURCE_BLOCKS = BUILDER
		.comment("Whether open-ended pipes should be allowed to place fluid sources.")
		.define("pipesPlaceFluidSourceBlocks", true);

	static {
		BUILDER.pop();
	}

	// Create: CLogistics (the options of the ported logistics blocks)
	static {
		BUILDER.push("logistics");
	}

	public static final ModConfigSpec.IntValue DEFAULT_EXTRACTION_TIMER = BUILDER
		.comment("The amount of ticks a funnel waits between item transferrals, when it is not re-activated by redstone.")
		.defineInRange("defaultExtractionTimer", 8, 1, Integer.MAX_VALUE);

	public static final ModConfigSpec.IntValue MECHANICAL_ARM_RANGE = BUILDER
		.comment("Maximum distance in blocks a Mechanical Arm can reach across.")
		.defineInRange("mechanicalArmRange", 5, 1, Integer.MAX_VALUE);

	public static final ModConfigSpec.IntValue LINK_RANGE = BUILDER // L3
		.comment("Maximum possible range in blocks of redstone link connections.")
		.defineInRange("linkRange", 256, 1, Integer.MAX_VALUE);
	public static final ModConfigSpec.IntValue VAULT_CAPACITY = BUILDER
		.comment("The total amount of stacks an item vault can hold per block in size.")
		.defineInRange("vaultCapacity", 20, 1, 2048);

	static {
		BUILDER.pop();
	}

	// Create: CKinetics "encasedFan" group + CClient.fanParticleDensity (client option kept in common here)
	static {
		BUILDER.push("encasedFan");
	}

	public static final ModConfigSpec.IntValue FAN_PUSH_DISTANCE = BUILDER
		.comment("Maximum distance in blocks Fans can push entities.")
		.defineInRange("fanPushDistance", 20, 5, Integer.MAX_VALUE);
	public static final ModConfigSpec.IntValue FAN_PULL_DISTANCE = BUILDER
		.comment("Maximum distance in blocks from where Fans can pull entities.")
		.defineInRange("fanPullDistance", 20, 5, Integer.MAX_VALUE);
	public static final ModConfigSpec.IntValue FAN_BLOCK_CHECK_RATE = BUILDER
		.comment("Game ticks between Fans checking for anything blocking their air flow.")
		.defineInRange("fanBlockCheckRate", 30, 10, Integer.MAX_VALUE);
	public static final ModConfigSpec.IntValue FAN_ROTATION_ARGMAX = BUILDER
		.comment("[in Revolutions per Minute]", "Rotation speed at which the maximum stats of fans are reached.")
		.defineInRange("fanRotationArgmax", 256, 64, Integer.MAX_VALUE);
	public static final ModConfigSpec.IntValue FAN_PROCESSING_TIME = BUILDER
		.comment("Game ticks required for a Fan-based processing recipe to take effect.")
		.defineInRange("fanProcessingTime", 150, 0, Integer.MAX_VALUE);
	public static final ModConfigSpec.DoubleValue FAN_PARTICLE_DENSITY = BUILDER
		.comment("Higher density means more spawned air flow particles.")
		.defineInRange("fanParticleDensity", .5, 0, 1);

	static {
		BUILDER.pop();
	}

	// Create: CEquipment.placementAssistRange
	static {
		BUILDER.push("equipment");
	}

	public static final ModConfigSpec.IntValue PLACEMENT_ASSIST_RANGE = BUILDER
		.comment("The maximum amount of blocks a shaft can be extended by placement assist (placing a shaft on a shaft).")
		.defineInRange("placementAssistRange", 12, 3, Integer.MAX_VALUE);

	static {
		BUILDER.pop();
	}

	// Create: CWorldGen.disable
	static {
		BUILDER.push("worldgen");
	}

	public static final ModConfigSpec.BooleanValue DISABLE_WORLDGEN = BUILDER
		.comment("Prevents all worldgen added by Create from taking effect (zinc ore and the striated stone blobs).")
		.define("disableWorldGen", false);

	static {
		BUILDER.pop();
	}

	// C0. Create: CServer.tickrateSyncTimer
	static {
		BUILDER.push("server");
	}

	public static final ModConfigSpec.IntValue TICKRATE_SYNC_TIMER = BUILDER
		.comment("[in Ticks] The amount of time a server waits before sending out tickrate synchronization packets.",
			"These packets help animations to be more accurate when tps is below 20.")
		.defineInRange("tickrateSyncTimer", 20, 5, Integer.MAX_VALUE);

	static {
		BUILDER.pop();
	}

	public static final ModConfigSpec SPEC = BUILDER.build();

	private static <T> T get(ModConfigSpec.ConfigValue<T> value) {
		return SPEC.isLoaded() ? value.get() : value.getDefault();
	}

	public static boolean disableWorldGen() {
		return get(DISABLE_WORLDGEN);
	}

	public static int tickrateSyncTimer() {
		return get(TICKRATE_SYNC_TIMER);
	}

	public static int placementAssistRange() {
		return get(PLACEMENT_ASSIST_RANGE);
	}

	public static boolean gearSlipping() {
		return get(GEAR_SLIPPING);
	}

	public static double gearSlipThreshold() {
		return get(GEAR_SLIP_THRESHOLD);
	}

	public static boolean disableStress() {
		return get(DISABLE_STRESS);
	}

	public static int maxRotationSpeed() {
		return get(MAX_ROTATION_SPEED);
	}

	public static int vaultCapacity() {
		return get(VAULT_CAPACITY);
	}

	public static int fluidTankCapacity() {
		return get(FLUID_TANK_CAPACITY);
	}

	public static int fluidTankMaxHeight() {
		return get(FLUID_TANK_MAX_HEIGHT);
	}

	public static int mechanicalPumpRange() {
		return get(MECHANICAL_PUMP_RANGE);
	}

	public static int linkRange() { // L3
		return get(LINK_RANGE);
	}
	public static int defaultExtractionTimer() {
		return get(DEFAULT_EXTRACTION_TIMER);
	}

	public static int hosePulleyRange() { // F1
		return get(HOSE_PULLEY_RANGE);
	}

	public static int hosePulleyBlockThreshold() { // F1
		return get(HOSE_PULLEY_BLOCK_THRESHOLD);
	}

	public static boolean fillInfinite() { // F1
		return get(FILL_INFINITE);
	}

	public static BottomlessFluidMode bottomlessFluidMode() { // F1
		return get(BOTTOMLESS_FLUID_MODE);
	}

	public static boolean fluidFillPlaceFluidSourceBlocks() { // F1
		return get(FLUID_FILL_PLACE_FLUID_SOURCE_BLOCKS);
	}
	public static boolean pipesPlaceFluidSourceBlocks() {
		return get(PIPES_PLACE_FLUID_SOURCE_BLOCKS);
	}

	public static int crushingDamage() {
		return get(CRUSHING_DAMAGE);
	}

	public static int kineticValidationFrequency() {
		return get(KINETIC_VALIDATION_FREQUENCY);
	}

	public static int mediumSpeed() {
		return get(MEDIUM_SPEED);
	}

	public static int fastSpeed() {
		return get(FAST_SPEED);
	}

	public static int fanPushDistance() {
		return get(FAN_PUSH_DISTANCE);
	}

	public static int fanPullDistance() {
		return get(FAN_PULL_DISTANCE);
	}

	public static int fanBlockCheckRate() {
		return get(FAN_BLOCK_CHECK_RATE);
	}

	public static int fanRotationArgmax() {
		return get(FAN_ROTATION_ARGMAX);
	}

	public static int fanProcessingTime() {
		return get(FAN_PROCESSING_TIME);
	}

	public static double fanParticleDensity() {
		return get(FAN_PARTICLE_DENSITY);
	}

	public static boolean bulkPressing() {
		return get(BULK_PRESSING);
	}

	public static boolean bulkCutting() {
		return get(BULK_CUTTING);
	}

	public static boolean allowStonecuttingOnSaw() {
		return get(ALLOW_STONECUTTING_ON_SAW);
	}

	public static float crankHungerMultiplier() {
		return get(CRANK_HUNGER_MULTIPLIER).floatValue();
	}

	public static int maxChassisRange() {
		return get(MAX_CHASSIS_RANGE);
	}

	public static int maxBlocksMoved() {
		return get(MAX_BLOCKS_MOVED);
	}

	public static int airInBacktank() { // E1
		return get(AIR_IN_BACKTANK);
	}

	public static int enchantedBacktankCapacity() { // E1
		return get(ENCHANTED_BACKTANK_CAPACITY);
	}
	public static boolean mountAnyStorage() { // C2a
		return get(MOUNT_ANY_STORAGE);
	}
	public static boolean moveItemsToStorage() {
		return get(MOVE_ITEMS_TO_STORAGE);
	}

	public static boolean stabiliseStableContraptions() { // C3
		return get(STABILISE_STABLE_CONTRAPTIONS);
	}
	public static int maxRopeLength() { // C4
		return get(MAX_ROPE_LENGTH);
	}
	public static int maxPistonPoles() {
		return get(MAX_PISTON_POLES);
	}

	public static int minimumWindmillSails() {
		return get(MINIMUM_WINDMILL_SAILS);
	}

	public static boolean noDropWhenContraptionReplaceBlocks() {
		return get(NO_DROP_WHEN_CONTRAPTION_REPLACE_BLOCKS);
	}

	public static int windmillSailsPerRPM() {
		return get(WINDMILL_SAILS_PER_RPM);
	}

	public static double getStressImpact(Identifier blockId) {
		return lookup(IMPACTS, blockId);
	}

	public static double getStressCapacity(Identifier blockId) {
		return lookup(CAPACITIES, blockId);
	}

	private static double lookup(Map<String, ModConfigSpec.DoubleValue> values, Identifier blockId) {
		if (blockId == null || !Create.ID.equals(blockId.getNamespace()))
			return 0;
		ModConfigSpec.DoubleValue value = values.get(blockId.getPath());
		return value == null ? 0 : get(value);
	}

}
