package com.simibubi.create;

import java.util.EnumMap;
import java.util.Map;

import com.simibubi.create.content.contraptions.bearing.MechanicalBearingBlock;
import com.simibubi.create.content.contraptions.bearing.SailBlock;
import com.simibubi.create.content.contraptions.bearing.WindmillBearingBlock;
import com.simibubi.create.content.contraptions.chassis.LinearChassisBlock;
import com.simibubi.create.content.contraptions.chassis.RadialChassisBlock;
import com.simibubi.create.content.decoration.encasing.CasingBlock;
import com.simibubi.create.content.decoration.encasing.EncasingRegistry;
import com.simibubi.create.content.decoration.girder.GirderBlock;
import com.simibubi.create.content.decoration.girder.GirderEncasedShaftBlock;
import com.simibubi.create.content.fluids.drain.ItemDrainBlock;
import com.simibubi.create.content.fluids.pipes.EncasedPipeBlock;
import com.simibubi.create.content.fluids.pipes.FluidPipeBlock;
import com.simibubi.create.content.fluids.pipes.GlassFluidPipeBlock;
import com.simibubi.create.content.fluids.pump.PumpBlock;
import com.simibubi.create.content.fluids.spout.SpoutBlock;
import com.simibubi.create.content.fluids.tank.FluidTankBlock;
import com.simibubi.create.content.kinetics.belt.BeltBlock;
import com.simibubi.create.content.kinetics.chainDrive.ChainDriveBlock;
import com.simibubi.create.content.kinetics.chainDrive.ChainGearshiftBlock;
import com.simibubi.create.content.kinetics.crank.HandCrankBlock;
import com.simibubi.create.content.kinetics.crank.ValveHandleBlock;
import com.simibubi.create.content.kinetics.crusher.CrushingWheelBlock;
import com.simibubi.create.content.kinetics.crusher.CrushingWheelControllerBlock;
import com.simibubi.create.content.kinetics.deployer.DeployerBlock;
import com.simibubi.create.content.kinetics.drill.DrillBlock;
import com.simibubi.create.content.kinetics.fan.EncasedFanBlock;
import com.simibubi.create.content.kinetics.gauge.GaugeBlock;
import com.simibubi.create.content.kinetics.gearbox.GearboxBlock;
import com.simibubi.create.content.kinetics.hydrodam.HydroDamBlock;
import com.simibubi.create.content.kinetics.hydrodam.HydroDamHousingBlock;
import com.simibubi.create.content.kinetics.hydrodam.HydroDamHousingStructuralBlock;
import com.simibubi.create.content.kinetics.hydrodam.HydroDamStructuralBlock;
import com.simibubi.create.content.kinetics.mechanicalArm.ArmBlock;
import com.simibubi.create.content.kinetics.millstone.MillstoneBlock;
import com.simibubi.create.content.kinetics.mixer.MechanicalMixerBlock;
import com.simibubi.create.content.kinetics.motor.CreativeMotorBlock;
import com.simibubi.create.content.kinetics.press.MechanicalPressBlock;
import com.simibubi.create.content.kinetics.saw.SawBlock;
import com.simibubi.create.content.kinetics.simpleRelays.CogWheelBlock;
import com.simibubi.create.content.kinetics.simpleRelays.ShaftBlock;
import com.simibubi.create.content.kinetics.simpleRelays.encased.EncasedCogwheelBlock;
import com.simibubi.create.content.kinetics.simpleRelays.encased.EncasedShaftBlock;
import com.simibubi.create.content.kinetics.speedController.SpeedControllerBlock;
import com.simibubi.create.content.kinetics.steamEngine.PoweredShaftBlock;
import com.simibubi.create.content.kinetics.steamEngine.SteamEngineBlock;
import com.simibubi.create.content.kinetics.transmission.ClutchBlock;
import com.simibubi.create.content.kinetics.transmission.GearshiftBlock;
import com.simibubi.create.content.kinetics.transmission.sequencer.SequencedGearshiftBlock;
import com.simibubi.create.content.kinetics.waterwheel.LargeWaterWheelBlock;
import com.simibubi.create.content.kinetics.waterwheel.WaterWheelBlock;
import com.simibubi.create.content.kinetics.waterwheel.WaterWheelStructuralBlock;
import com.simibubi.create.content.logistics.chute.ChuteBlock;
import com.simibubi.create.content.logistics.depot.DepotBlock;
import com.simibubi.create.content.logistics.funnel.AndesiteFunnelBlock;
import com.simibubi.create.content.logistics.funnel.BeltFunnelBlock;
import com.simibubi.create.content.logistics.funnel.BrassFunnelBlock;
import com.simibubi.create.content.logistics.vault.ItemVaultBlock;
import com.simibubi.create.content.processing.basin.BasinBlock;
import com.simibubi.create.content.processing.burner.BlazeBurnerBlock;
import com.simibubi.create.content.processing.burner.LitBlazeBurnerBlock;

import net.minecraft.world.item.DyeColor;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.RotatedPillarBlock;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.material.MapColor;
import net.minecraft.world.level.material.PushReaction;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.registries.DeferredBlock;
import net.neoforged.neoforge.registries.DeferredRegister;

import com.simibubi.create.content.equipment.armor.BacktankBlock;
import com.simibubi.create.content.contraptions.piston.MechanicalPistonBlock;
import com.simibubi.create.content.contraptions.piston.MechanicalPistonHeadBlock;
import com.simibubi.create.content.contraptions.piston.PistonExtensionPoleBlock;
import com.simibubi.create.content.contraptions.pulley.PulleyBlock;
import com.simibubi.create.content.fluids.hosePulley.HosePulleyBlock;
import com.simibubi.create.content.redstone.link.RedstoneLinkBlock;
/**
 * Block registry. Create uses Registrate here; this port uses plain DeferredRegister and
 * ships the blockstate/model/loot JSON by hand. Registry names match Create's.
 */
public class AllBlocks {

	public static final DeferredRegister.Blocks BLOCKS = DeferredRegister.createBlocks(Create.ID);

	// Create: SharedProperties::stone -> andesite-like strength
	private static BlockBehaviour.Properties stone(BlockBehaviour.Properties p) {
		return p.strength(1.5f, 6.0f)
			.sound(SoundType.STONE);
	}

	// forceSolidOff is deprecated in vanilla but still the only switch: without it a vertical shaft's full-height
	// collision box counts as "solid" (fluids, mob pathing), unlike Create.
	@SuppressWarnings("deprecation")
	public static final DeferredBlock<ShaftBlock> SHAFT = BLOCKS.registerBlock("shaft", ShaftBlock::new,
		p -> stone(p).mapColor(MapColor.METAL)
			.sound(SoundType.METAL)
			.noOcclusion()
			.forceSolidOff());

	public static final DeferredBlock<CogWheelBlock> COGWHEEL = BLOCKS.registerBlock("cogwheel", CogWheelBlock::small,
		p -> stone(p).sound(SoundType.WOOD)
			.mapColor(MapColor.DIRT)
			.noOcclusion());

	public static final DeferredBlock<CogWheelBlock> LARGE_COGWHEEL = BLOCKS.registerBlock("large_cogwheel",
		CogWheelBlock::large, p -> stone(p).sound(SoundType.WOOD)
			.mapColor(MapColor.DIRT)
			.noOcclusion());

	public static final DeferredBlock<GearboxBlock> GEARBOX = BLOCKS.registerBlock("gearbox", GearboxBlock::new,
		p -> stone(p).noOcclusion()
			.mapColor(MapColor.PODZOL));

	public static final DeferredBlock<CreativeMotorBlock> CREATIVE_MOTOR = BLOCKS.registerBlock("creative_motor",
		CreativeMotorBlock::new, p -> stone(p).mapColor(MapColor.COLOR_PURPLE)
			.noOcclusion()
			.forceSolidOn());

	// Create: SharedProperties::wooden
	private static BlockBehaviour.Properties wooden(BlockBehaviour.Properties p) {
		return p.strength(2.0f, 3.0f)
			.sound(SoundType.WOOD);
	}

	public static final DeferredBlock<WaterWheelBlock> WATER_WHEEL = BLOCKS.registerBlock("water_wheel",
		WaterWheelBlock::new, p -> wooden(p).noOcclusion()
			.mapColor(MapColor.DIRT));

	public static final DeferredBlock<LargeWaterWheelBlock> LARGE_WATER_WHEEL = BLOCKS.registerBlock("large_water_wheel",
		LargeWaterWheelBlock::new, p -> wooden(p).noOcclusion()
			.mapColor(MapColor.DIRT));

	public static final DeferredBlock<WaterWheelStructuralBlock> WATER_WHEEL_STRUCTURAL =
		BLOCKS.registerBlock("water_wheel_structure", WaterWheelStructuralBlock::new, p -> wooden(p).noOcclusion()
			.mapColor(MapColor.DIRT)
			.pushReaction(PushReaction.BLOCK)
			.noLootTable());

	public static final DeferredBlock<GearshiftBlock> GEARSHIFT = BLOCKS.registerBlock("gearshift", GearshiftBlock::new,
		p -> stone(p).noOcclusion()
			.mapColor(MapColor.STONE));

	public static final DeferredBlock<ClutchBlock> CLUTCH = BLOCKS.registerBlock("clutch", ClutchBlock::new,
		p -> stone(p).noOcclusion()
			.mapColor(MapColor.STONE));

	public static final DeferredBlock<ChainDriveBlock> ENCASED_CHAIN_DRIVE = BLOCKS.registerBlock("encased_chain_drive",
		ChainDriveBlock::new, p -> stone(p).noOcclusion()
			.mapColor(MapColor.PODZOL));

	public static final DeferredBlock<ChainGearshiftBlock> ADJUSTABLE_CHAIN_GEARSHIFT = BLOCKS.registerBlock(
		"adjustable_chain_gearshift", ChainGearshiftBlock::new, p -> stone(p).noOcclusion()
			.mapColor(MapColor.NETHER));

	// Create's CasingBlock (wrench pickup, no rotation); connected textures are not ported.
	public static final DeferredBlock<CasingBlock> ANDESITE_CASING = BLOCKS.registerBlock("andesite_casing", CasingBlock::new,
		p -> wooden(p).mapColor(MapColor.PODZOL));

	public static final DeferredBlock<CasingBlock> COPPER_CASING = BLOCKS.registerBlock("copper_casing", CasingBlock::new,
		p -> wooden(p).mapColor(MapColor.PODZOL));

	// Create's brass casing (B1); same CasingBlock and properties as the copper one.
	public static final DeferredBlock<CasingBlock> BRASS_CASING = BLOCKS.registerBlock("brass_casing", CasingBlock::new,
		p -> wooden(p).mapColor(MapColor.TERRACOTTA_BROWN));

	// Phase G: Create's encased shaft / cogwheels, one block per casing as in Create (Create ids). Copper ones are
	// a port addition (not in Create), registered the same way so they join encasing and casing swaps.
	public static final DeferredBlock<EncasedShaftBlock> ANDESITE_ENCASED_SHAFT = encasedShaft("andesite", ANDESITE_CASING);
	public static final DeferredBlock<EncasedShaftBlock> COPPER_ENCASED_SHAFT = encasedShaft("copper", COPPER_CASING);
	public static final DeferredBlock<EncasedShaftBlock> BRASS_ENCASED_SHAFT = encasedShaft("brass", BRASS_CASING);
	public static final DeferredBlock<EncasedCogwheelBlock> ANDESITE_ENCASED_COGWHEEL =
		encasedCogwheel("andesite", false, ANDESITE_CASING);
	public static final DeferredBlock<EncasedCogwheelBlock> COPPER_ENCASED_COGWHEEL =
		encasedCogwheel("copper", false, COPPER_CASING);
	public static final DeferredBlock<EncasedCogwheelBlock> BRASS_ENCASED_COGWHEEL =
		encasedCogwheel("brass", false, BRASS_CASING);
	public static final DeferredBlock<EncasedCogwheelBlock> ANDESITE_ENCASED_LARGE_COGWHEEL =
		encasedCogwheel("andesite", true, ANDESITE_CASING);
	public static final DeferredBlock<EncasedCogwheelBlock> COPPER_ENCASED_LARGE_COGWHEEL =
		encasedCogwheel("copper", true, COPPER_CASING);
	public static final DeferredBlock<EncasedCogwheelBlock> BRASS_ENCASED_LARGE_COGWHEEL =
		encasedCogwheel("brass", true, BRASS_CASING);

	/** Create's BuilderTransformers.encasedBase: stone-like, no occlusion, drops the base part. */
	private static DeferredBlock<EncasedShaftBlock> encasedShaft(String casing, DeferredBlock<? extends Block> casingBlock) {
		DeferredBlock<EncasedShaftBlock> block = BLOCKS.registerBlock(casing + "_encased_shaft",
			p -> new EncasedShaftBlock(p, casingBlock::get), p -> stone(p).noOcclusion()
				.mapColor(MapColor.PODZOL));
		EncasingRegistry.addVariant(SHAFT, block);
		return block;
	}

	private static DeferredBlock<EncasedCogwheelBlock> encasedCogwheel(String casing, boolean large,
		DeferredBlock<? extends Block> casingBlock) {
		DeferredBlock<EncasedCogwheelBlock> block = BLOCKS.registerBlock(
			casing + (large ? "_encased_large_cogwheel" : "_encased_cogwheel"),
			p -> new EncasedCogwheelBlock(p, large, casingBlock::get), p -> stone(p).noOcclusion()
				.mapColor(MapColor.PODZOL));
		EncasingRegistry.addVariant(large ? LARGE_COGWHEEL : COGWHEEL, block);
		return block;
	}

	public static final DeferredBlock<BeltBlock> BELT = BLOCKS.registerBlock("belt", BeltBlock::new,
		p -> p.sound(SoundType.WOOL)
			.strength(0.8f)
			.mapColor(MapColor.COLOR_GRAY)
			.noOcclusion());

	public static final DeferredBlock<DepotBlock> DEPOT = BLOCKS.registerBlock("depot", DepotBlock::new,
		p -> stone(p).mapColor(MapColor.COLOR_GRAY)
			.noOcclusion());

	public static final DeferredBlock<BasinBlock> BASIN = BLOCKS.registerBlock("basin", BasinBlock::new,
		p -> stone(p).strength(2.0f, 6.0f)
			.sound(SoundType.NETHERITE_BLOCK)
			.mapColor(MapColor.COLOR_GRAY)
			.noOcclusion()
			.requiresCorrectToolForDrops());

	public static final DeferredBlock<GaugeBlock> SPEEDOMETER = BLOCKS.registerBlock("speedometer", GaugeBlock::speed,
		p -> wooden(p).noOcclusion()
			.mapColor(MapColor.PODZOL));

	public static final DeferredBlock<GaugeBlock> STRESSOMETER = BLOCKS.registerBlock("stressometer", GaugeBlock::stress,
		p -> wooden(p).noOcclusion()
			.mapColor(MapColor.PODZOL));

	public static final DeferredBlock<EncasedFanBlock> ENCASED_FAN = BLOCKS.registerBlock("encased_fan",
		EncasedFanBlock::new, p -> stone(p).mapColor(MapColor.PODZOL));

	public static final DeferredBlock<MillstoneBlock> MILLSTONE = BLOCKS.registerBlock("millstone", MillstoneBlock::new,
		p -> stone(p).noOcclusion()
			.mapColor(MapColor.METAL));

	public static final DeferredBlock<CrushingWheelBlock> CRUSHING_WHEEL = BLOCKS.registerBlock("crushing_wheel",
		CrushingWheelBlock::new, p -> stone(p).noOcclusion()
			.mapColor(MapColor.METAL));

	public static final DeferredBlock<CrushingWheelControllerBlock> CRUSHING_WHEEL_CONTROLLER =
		BLOCKS.registerBlock("crushing_wheel_controller", CrushingWheelControllerBlock::new,
			p -> p.mapColor(MapColor.STONE)
				.noOcclusion()
				.noLootTable()
				.noCollision()
				.pushReaction(PushReaction.BLOCK));

	public static final DeferredBlock<MechanicalPressBlock> MECHANICAL_PRESS = BLOCKS.registerBlock("mechanical_press",
		MechanicalPressBlock::new, p -> stone(p).noOcclusion()
			.mapColor(MapColor.PODZOL));

	// Create: SharedProperties::stone, MapColor.PODZOL, axe or pickaxe (no noOcclusion, as in Create).
	// M2: Create: SharedProperties::stone, MapColor.PODZOL, axe or pickaxe, cutout (model render_type).
	public static final DeferredBlock<SawBlock> MECHANICAL_SAW = BLOCKS.registerBlock("mechanical_saw", SawBlock::new,
		p -> stone(p).mapColor(MapColor.PODZOL));

	public static final DeferredBlock<DeployerBlock> DEPLOYER = BLOCKS.registerBlock("deployer", DeployerBlock::new,
		p -> stone(p).mapColor(MapColor.PODZOL));

	public static final DeferredBlock<MechanicalMixerBlock> MECHANICAL_MIXER = BLOCKS.registerBlock("mechanical_mixer",
		MechanicalMixerBlock::new, p -> stone(p).noOcclusion()
			.mapColor(MapColor.STONE));

	// Create: SharedProperties::softMetal is the gold block's properties.
	public static final DeferredBlock<BlazeBurnerBlock> BLAZE_BURNER = BLOCKS.registerBlock("blaze_burner",
		BlazeBurnerBlock::new, p -> p.strength(3.0f, 6.0f)
			.sound(SoundType.METAL)
			.requiresCorrectToolForDrops()
			.mapColor(MapColor.COLOR_GRAY)
			.lightLevel(BlazeBurnerBlock::getLight));

	public static final DeferredBlock<LitBlazeBurnerBlock> LIT_BLAZE_BURNER = BLOCKS.registerBlock("lit_blaze_burner",
		LitBlazeBurnerBlock::new, p -> p.strength(3.0f, 6.0f)
			.sound(SoundType.METAL)
			.requiresCorrectToolForDrops()
			.mapColor(MapColor.COLOR_LIGHT_GRAY)
			.lightLevel(LitBlazeBurnerBlock::getLight));

	/** Create: SharedProperties::softMetal (the gold block's properties). */
	private static BlockBehaviour.Properties softMetal(BlockBehaviour.Properties p) {
		return p.mapColor(MapColor.GOLD)
			.requiresCorrectToolForDrops()
			.strength(3.0f, 6.0f)
			.sound(SoundType.METAL);
	}

	// Spout and item drain. Create: SharedProperties::copperMetal (the copper block's properties).
	private static BlockBehaviour.Properties copperMetal(BlockBehaviour.Properties p) {
		return p.mapColor(MapColor.COLOR_ORANGE)
			.strength(3.0f, 6.0f)
			.sound(SoundType.COPPER)
			.requiresCorrectToolForDrops();
	}

	public static final DeferredBlock<SpoutBlock> SPOUT = BLOCKS.registerBlock("spout", SpoutBlock::new,
		p -> copperMetal(p).noOcclusion());

	public static final DeferredBlock<ItemDrainBlock> ITEM_DRAIN = BLOCKS.registerBlock("item_drain",
		ItemDrainBlock::new, p -> copperMetal(p).noOcclusion());

	// Fluids: pipes, pump, tank. Create: SharedProperties::copperMetal.
	@SuppressWarnings("deprecation")
	public static final DeferredBlock<FluidPipeBlock> FLUID_PIPE = BLOCKS.registerBlock("fluid_pipe",
		FluidPipeBlock::new, p -> copperMetal(p).forceSolidOff()
			.noOcclusion());

	public static final DeferredBlock<EncasedPipeBlock> ENCASED_FLUID_PIPE = BLOCKS.registerBlock("encased_fluid_pipe",
		p -> new EncasedPipeBlock(p, COPPER_CASING::get), p -> copperMetal(p).noOcclusion()
			.isRedstoneConductor((state, level, pos) -> false));

	static {
		EncasingRegistry.addVariant(FLUID_PIPE, ENCASED_FLUID_PIPE);
	}

	@SuppressWarnings("deprecation")
	public static final DeferredBlock<GlassFluidPipeBlock> GLASS_FLUID_PIPE = BLOCKS.registerBlock("glass_fluid_pipe",
		GlassFluidPipeBlock::new, p -> copperMetal(p).forceSolidOff()
			.noOcclusion());

	public static final DeferredBlock<PumpBlock> MECHANICAL_PUMP = BLOCKS.registerBlock("mechanical_pump",
		PumpBlock::new, p -> copperMetal(p).mapColor(MapColor.STONE)
			.noOcclusion());

	// F1: Create: SharedProperties::copperMetal, mapColor(MapColor.STONE), noOcclusion, pickaxe
	public static final DeferredBlock<HosePulleyBlock> HOSE_PULLEY = BLOCKS.registerBlock("hose_pulley",
		HosePulleyBlock::new, p -> copperMetal(p).mapColor(MapColor.STONE).noOcclusion());

	public static final DeferredBlock<FluidTankBlock> FLUID_TANK = BLOCKS.registerBlock("fluid_tank",
		FluidTankBlock::regular, p -> copperMetal(p).noOcclusion()
			.isRedstoneConductor((state, level, pos) -> true));

	// Steam engine (M1). Create: SharedProperties::copperMetal; powered shaft: ::stone, METAL, forceSolidOn (render
	// and occlusion as the port's shaft).
	public static final DeferredBlock<SteamEngineBlock> STEAM_ENGINE = BLOCKS.registerBlock("steam_engine",
		SteamEngineBlock::new, AllBlocks::copperMetal);

	public static final DeferredBlock<PoweredShaftBlock> POWERED_SHAFT = BLOCKS.registerBlock("powered_shaft",
		PoweredShaftBlock::new, p -> stone(p).mapColor(MapColor.METAL)
			.sound(SoundType.METAL)
			.noOcclusion()
			.forceSolidOn());

	// Logistics: funnels and chutes. Create: SharedProperties::stone (funnels), ::softMetal (chute, industrial iron).
	public static final DeferredBlock<AndesiteFunnelBlock> ANDESITE_FUNNEL = BLOCKS.registerBlock("andesite_funnel",
		AndesiteFunnelBlock::new, p -> stone(p).mapColor(MapColor.STONE)
			.noOcclusion());

	public static final DeferredBlock<BeltFunnelBlock> ANDESITE_BELT_FUNNEL = BLOCKS.registerBlock(
		"andesite_belt_funnel", p -> new BeltFunnelBlock(ANDESITE_FUNNEL, p), p -> stone(p).mapColor(MapColor.STONE)
			.noOcclusion());

	public static final DeferredBlock<BrassFunnelBlock> BRASS_FUNNEL = BLOCKS.registerBlock("brass_funnel",
		BrassFunnelBlock::new, p -> stone(p).mapColor(MapColor.TERRACOTTA_YELLOW)
			.noOcclusion());

	public static final DeferredBlock<BeltFunnelBlock> BRASS_BELT_FUNNEL = BLOCKS.registerBlock("brass_belt_funnel",
		p -> new BeltFunnelBlock(BRASS_FUNNEL, p), p -> stone(p).mapColor(MapColor.TERRACOTTA_YELLOW)
			.noOcclusion());

	// Create: SharedProperties::softMetal is the gold block's properties.
	// L3. Create: wooden, TERRACOTTA_BROWN, forceSolidOn
	public static final DeferredBlock<RedstoneLinkBlock> REDSTONE_LINK = BLOCKS.registerBlock("redstone_link",
		RedstoneLinkBlock::new, p -> wooden(p).mapColor(MapColor.TERRACOTTA_BROWN).forceSolidOn());
	public static final DeferredBlock<ChuteBlock> CHUTE = BLOCKS.registerBlock("chute", ChuteBlock::new,
		p -> p.strength(3.0f, 6.0f)
			.requiresCorrectToolForDrops()
			.mapColor(MapColor.COLOR_GRAY)
			.sound(SoundType.NETHERITE_BLOCK)
			.noOcclusion()
			.isSuffocating((state, level, pos) -> false));

	// Create: SharedProperties::softMetal is the gold block's properties.
	public static final DeferredBlock<ItemVaultBlock> ITEM_VAULT = BLOCKS.registerBlock("item_vault",
		ItemVaultBlock::new, p -> p.strength(3.0f, 6.0f)
			.requiresCorrectToolForDrops()
			.mapColor(MapColor.TERRACOTTA_BLUE)
			.sound(SoundType.NETHERITE_BLOCK)
			.explosionResistance(1200));

	// Create: SharedProperties::softMetal is the gold block's properties; MapColor.TERRACOTTA_YELLOW, axe or pickaxe.
	public static final DeferredBlock<ArmBlock> MECHANICAL_ARM = BLOCKS.registerBlock("mechanical_arm", ArmBlock::new,
		p -> p.strength(3.0f, 6.0f)
			.requiresCorrectToolForDrops()
			.mapColor(MapColor.TERRACOTTA_YELLOW)
			.sound(SoundType.NETHERITE_BLOCK));

	public static final DeferredBlock<Block> INDUSTRIAL_IRON_BLOCK = BLOCKS.registerBlock("industrial_iron_block",
		Block::new, p -> p.strength(3.0f, 6.0f)
			.requiresCorrectToolForDrops()
			.mapColor(MapColor.COLOR_GRAY)
			.sound(SoundType.NETHERITE_BLOCK));

	// Rose quartz blocks. Create copies vanilla amethyst block (block) / deepslate (tiles) properties; spelled out here.
	public static final DeferredBlock<RotatedPillarBlock> ROSE_QUARTZ_BLOCK =
		BLOCKS.registerBlock("rose_quartz_block", RotatedPillarBlock::new, p -> p.strength(1.5f)
			.requiresCorrectToolForDrops()
			.mapColor(MapColor.TERRACOTTA_PINK)
			.sound(SoundType.DEEPSLATE));
	public static final DeferredBlock<Block> ROSE_QUARTZ_TILES = BLOCKS.registerBlock("rose_quartz_tiles", Block::new,
		p -> p.strength(3.0f, 6.0f)
			.requiresCorrectToolForDrops()
			.mapColor(MapColor.TERRACOTTA_PINK)
			.sound(SoundType.DEEPSLATE));
	public static final DeferredBlock<Block> SMALL_ROSE_QUARTZ_TILES =
		BLOCKS.registerBlock("small_rose_quartz_tiles", Block::new, p -> p.strength(3.0f, 6.0f)
			.requiresCorrectToolForDrops()
			.mapColor(MapColor.TERRACOTTA_PINK)
			.sound(SoundType.DEEPSLATE));

	// Phase Z1: zinc. Create copies vanilla gold / iron block properties; the values are spelled out here.
	public static final DeferredBlock<Block> ZINC_ORE = BLOCKS.registerBlock("zinc_ore", Block::new,
		p -> p.strength(3.0f, 3.0f)
			.mapColor(MapColor.METAL)
			.requiresCorrectToolForDrops()
			.sound(SoundType.STONE));

	public static final DeferredBlock<Block> DEEPSLATE_ZINC_ORE = BLOCKS.registerBlock("deepslate_zinc_ore",
		Block::new, p -> p.strength(4.5f, 3.0f)
			.mapColor(MapColor.STONE)
			.requiresCorrectToolForDrops()
			.sound(SoundType.DEEPSLATE));

	public static final DeferredBlock<Block> RAW_ZINC_BLOCK = BLOCKS.registerBlock("raw_zinc_block", Block::new,
		p -> p.strength(5.0f, 6.0f)
			.mapColor(MapColor.GLOW_LICHEN)
			.requiresCorrectToolForDrops());

	public static final DeferredBlock<Block> ZINC_BLOCK = BLOCKS.registerBlock("zinc_block", Block::new,
		p -> p.strength(5.0f, 6.0f)
			.mapColor(MapColor.GLOW_LICHEN)
			.sound(SoundType.METAL)
			.requiresCorrectToolForDrops());

	// Create's brass block: iron-block strength (B1).
	public static final DeferredBlock<Block> BRASS_BLOCK = BLOCKS.registerBlock("brass_block", Block::new,
		p -> p.strength(5.0f, 6.0f)
			.mapColor(MapColor.TERRACOTTA_YELLOW)
			.sound(SoundType.METAL)
			.requiresCorrectToolForDrops());

	// Not in Create: concrete spillway that turns falling water into rotation (phase 1: static block).
	public static final DeferredBlock<HydroDamBlock> HYDRO_DAM = BLOCKS.registerBlock("hydro_dam",
		HydroDamBlock::new, p -> p.strength(3.0f, 6.0f)
			.sound(SoundType.STONE)
			.mapColor(MapColor.STONE)
			.noOcclusion()
			.pushReaction(PushReaction.BLOCK)
			.requiresCorrectToolForDrops());

	public static final DeferredBlock<HydroDamStructuralBlock> HYDRO_DAM_STRUCTURE =
		BLOCKS.registerBlock("hydro_dam_structure", HydroDamStructuralBlock::new, p -> p.strength(3.0f, 6.0f)
			.sound(SoundType.STONE)
			.mapColor(MapColor.STONE)
			.noOcclusion()
			.pushReaction(PushReaction.BLOCK)
			.requiresCorrectToolForDrops()
			.noLootTable());

	// Not in Create: weathered-metal housing that stands beside a hydro dam and will turn its flow into rotation
	// (phase 6a: looks and multiblock only).
	public static final DeferredBlock<HydroDamHousingBlock> HYDRO_DAM_HOUSING = BLOCKS.registerBlock(
		"hydro_dam_housing", HydroDamHousingBlock::new, p -> p.strength(3.5f, 6.0f)
			.sound(SoundType.NETHERITE_BLOCK)
			.mapColor(MapColor.METAL)
			.noOcclusion() // lets light in, so the shaft rendered inside isn't black
			.pushReaction(PushReaction.BLOCK)
			.requiresCorrectToolForDrops());

	public static final DeferredBlock<HydroDamHousingStructuralBlock> HYDRO_DAM_HOUSING_STRUCTURE =
		BLOCKS.registerBlock("hydro_dam_housing_structure", HydroDamHousingStructuralBlock::new, p -> p.strength(3.5f, 6.0f)
			.sound(SoundType.NETHERITE_BLOCK)
			.mapColor(MapColor.METAL)
			.pushReaction(PushReaction.BLOCK)
			.requiresCorrectToolForDrops()
			.noLootTable());

	// girders: Create: SharedProperties::softMetal, mapColor(MapColor.COLOR_GRAY).sound(SoundType.NETHERITE_BLOCK), pickaxe
	public static final DeferredBlock<GirderBlock> METAL_GIRDER = BLOCKS.registerBlock("metal_girder", GirderBlock::new,
		p -> softMetal(p).mapColor(MapColor.COLOR_GRAY).sound(SoundType.NETHERITE_BLOCK));

	// girders: Create: SharedProperties::softMetal, mapColor(MapColor.COLOR_GRAY).sound(SoundType.NETHERITE_BLOCK), pickaxe
	public static final DeferredBlock<GirderEncasedShaftBlock> METAL_GIRDER_ENCASED_SHAFT = BLOCKS.registerBlock("metal_girder_encased_shaft", GirderEncasedShaftBlock::new,
		p -> softMetal(p).mapColor(MapColor.COLOR_GRAY).sound(SoundType.NETHERITE_BLOCK));

	// drill: Create: SharedProperties::stone, mapColor(MapColor.PODZOL), axe or pickaxe
	public static final DeferredBlock<DrillBlock> MECHANICAL_DRILL = BLOCKS.registerBlock("mechanical_drill", DrillBlock::new,
		p -> stone(p).mapColor(MapColor.PODZOL));

	// M4: Create: SharedProperties::copperMetal (BuilderTransformers.valveHandle), pickaxe
	public static final DeferredBlock<ValveHandleBlock> COPPER_VALVE_HANDLE = BLOCKS.registerBlock("copper_valve_handle",
		ValveHandleBlock::copper, AllBlocks::copperMetal);

	// M4: Create's DyedBlockList: "<colour>_valve_handle", copperMetal + the dye's map colour, pickaxe
	public static final Map<DyeColor, DeferredBlock<ValveHandleBlock>> DYED_VALVE_HANDLES = new EnumMap<>(DyeColor.class);

	static {
		for (DyeColor colour : DyeColor.values())
			DYED_VALVE_HANDLES.put(colour, BLOCKS.registerBlock(colour.getSerializedName() + "_valve_handle",
				p -> ValveHandleBlock.dyed(p, colour), p -> copperMetal(p).mapColor(colour.getMapColor())));
	}

	// M4: Create: SharedProperties::wooden, mapColor(MapColor.PODZOL), axe or pickaxe
	public static final DeferredBlock<HandCrankBlock> HAND_CRANK = BLOCKS.registerBlock("hand_crank",
		HandCrankBlock::new, p -> wooden(p).mapColor(MapColor.PODZOL));

	// M4: Create: SharedProperties::softMetal, mapColor(MapColor.TERRACOTTA_YELLOW), axe or pickaxe
	public static final DeferredBlock<SpeedControllerBlock> ROTATION_SPEED_CONTROLLER = BLOCKS.registerBlock(
		"rotation_speed_controller", SpeedControllerBlock::new,
		p -> softMetal(p).mapColor(MapColor.TERRACOTTA_YELLOW));

	// M4: Create: SharedProperties::stone, mapColor(MapColor.TERRACOTTA_BROWN), axe or pickaxe
	public static final DeferredBlock<SequencedGearshiftBlock> SEQUENCED_GEARSHIFT = BLOCKS.registerBlock(
		"sequenced_gearshift", SequencedGearshiftBlock::new, p -> stone(p).mapColor(MapColor.TERRACOTTA_BROWN));

	// C1p: Create: SharedProperties::wooden, mapColor(MapColor.TERRACOTTA_BROWN), axe or pickaxe
	public static final DeferredBlock<LinearChassisBlock> LINEAR_CHASSIS = BLOCKS.registerBlock("linear_chassis", LinearChassisBlock::new,
		p -> wooden(p).mapColor(MapColor.TERRACOTTA_BROWN));

	// C1p: Create: SharedProperties::wooden, mapColor(MapColor.DIRT), axe or pickaxe
	public static final DeferredBlock<RadialChassisBlock> RADIAL_CHASSIS = BLOCKS.registerBlock("radial_chassis", RadialChassisBlock::new,
		p -> wooden(p).mapColor(MapColor.DIRT));

	// C1p: Create: SharedProperties::wooden, mapColor(MapColor.SNOW).sound(SoundType.SCAFFOLDING).noOcclusion(), axe
	public static final DeferredBlock<SailBlock> SAIL = BLOCKS.registerBlock("white_sail",
		p -> SailBlock.withCanvas(p, DyeColor.WHITE),
		p -> wooden(p).mapColor(MapColor.SNOW).sound(SoundType.SCAFFOLDING).noOcclusion());

	// C1p: Create: SharedProperties::wooden, mapColor(MapColor.DIRT).sound(SoundType.SCAFFOLDING).noOcclusion(), axe
	public static final DeferredBlock<SailBlock> SAIL_FRAME = BLOCKS.registerBlock("sail_frame", SailBlock::frame,
		p -> wooden(p).mapColor(MapColor.DIRT).sound(SoundType.SCAFFOLDING).noOcclusion());

	/** Create's DYED_SAILS (a DyedBlockList; here a map): white is {@link #SAIL}, the rest drop a white sail. */
	public static final Map<DyeColor, DeferredBlock<SailBlock>> DYED_SAILS = new EnumMap<>(DyeColor.class);

	static {
		for (DyeColor colour : DyeColor.values())
			DYED_SAILS.put(colour, colour == DyeColor.WHITE ? SAIL
				: BLOCKS.registerBlock(colour.getSerializedName() + "_sail", p -> SailBlock.withCanvas(p, colour),
					p -> wooden(p).mapColor(colour.getMapColor()).sound(SoundType.SCAFFOLDING).noOcclusion()));
	}

	// C1p: Create: SharedProperties::wooden, mapColor(MapColor.PODZOL), axe or pickaxe
	public static final DeferredBlock<LinearChassisBlock> SECONDARY_LINEAR_CHASSIS = BLOCKS.registerBlock("secondary_linear_chassis", LinearChassisBlock::new,
		p -> wooden(p).mapColor(MapColor.PODZOL));

	// C1a: Create: mapColor(MapColor.PODZOL), axe or pickaxe, BuilderTransformers.bearing
	public static final DeferredBlock<MechanicalBearingBlock> MECHANICAL_BEARING = BLOCKS.registerBlock("mechanical_bearing", MechanicalBearingBlock::new,
		p -> stone(p).mapColor(MapColor.PODZOL).noOcclusion()); // BuilderTransformers.bearing: stone + noOcclusion

	// C1a: Create: mapColor(MapColor.PODZOL), axe or pickaxe, BuilderTransformers.bearing
	// E1: Create: SharedProperties::copperMetal / ::netheriteMetal (the netherite block's values, set by hand:
	// a full copy of another block's properties would drop the block id 26.1 needs)
	public static final DeferredBlock<BacktankBlock> COPPER_BACKTANK = BLOCKS.registerBlock("copper_backtank",
		BacktankBlock::new, p -> copperMetal(p).noOcclusion());
	public static final DeferredBlock<BacktankBlock> NETHERITE_BACKTANK = BLOCKS.registerBlock("netherite_backtank",
		BacktankBlock::new, p -> p.mapColor(MapColor.COLOR_BLACK)
			.strength(50.0f, 1200.0f)
			.sound(SoundType.NETHERITE_BLOCK)
			.requiresCorrectToolForDrops()
			.noOcclusion());
	public static final DeferredBlock<WindmillBearingBlock> WINDMILL_BEARING = BLOCKS.registerBlock("windmill_bearing", WindmillBearingBlock::new,
		p -> stone(p).mapColor(MapColor.PODZOL).noOcclusion()); // BuilderTransformers.bearing: stone + noOcclusion

	// C3: Create: mapColor(MapColor.PODZOL), axe or pickaxe, BuilderTransformers.mechanicalPiston: stone + noOcclusion
	public static final DeferredBlock<MechanicalPistonBlock> MECHANICAL_PISTON = BLOCKS.registerBlock("mechanical_piston",
		MechanicalPistonBlock::normal, p -> stone(p).mapColor(MapColor.PODZOL).noOcclusion());
	public static final DeferredBlock<MechanicalPistonBlock> STICKY_MECHANICAL_PISTON = BLOCKS.registerBlock(
		"sticky_mechanical_piston", MechanicalPistonBlock::sticky, p -> stone(p).mapColor(MapColor.PODZOL).noOcclusion());
	// C3: Create: initialProperties(Blocks.PISTON_HEAD) (strength 1.5, push reaction BLOCK), axe or pickaxe
	public static final DeferredBlock<PistonExtensionPoleBlock> PISTON_EXTENSION_POLE = BLOCKS.registerBlock(
		"piston_extension_pole", PistonExtensionPoleBlock::new, p -> p.strength(1.5f).pushReaction(PushReaction.BLOCK)
			.sound(SoundType.SCAFFOLDING).mapColor(MapColor.WOOD).forceSolidOn());
	// C3: Create: as the pole, mapColor(MapColor.PODZOL); drops a pole (loot table staged)
	public static final DeferredBlock<MechanicalPistonHeadBlock> MECHANICAL_PISTON_HEAD = BLOCKS.registerBlock(
		"mechanical_piston_head", MechanicalPistonHeadBlock::new, p -> p.strength(1.5f).pushReaction(PushReaction.BLOCK)
			.sound(SoundType.STONE).mapColor(MapColor.PODZOL).forceSolidOn());

	// C4: Create: SharedProperties::stone, mapColor(MapColor.COLOR_BROWN), noOcclusion, axe or pickaxe
	public static final DeferredBlock<PulleyBlock> ROPE_PULLEY = BLOCKS.registerBlock("rope_pulley", PulleyBlock::new,
		p -> stone(p).mapColor(MapColor.COLOR_BROWN).noOcclusion());
	// C4: Create: Properties.of() + wool sound, brown (brittle, climbable: tags)
	public static final DeferredBlock<PulleyBlock.RopeBlock> ROPE = BLOCKS.registerBlock("rope", PulleyBlock.RopeBlock::new,
		p -> p.sound(SoundType.WOOL).mapColor(MapColor.COLOR_BROWN));
	// C4: Create: SharedProperties::stone (brittle, climbable: tags)
	public static final DeferredBlock<PulleyBlock.MagnetBlock> PULLEY_MAGNET = BLOCKS.registerBlock("pulley_magnet",
		PulleyBlock.MagnetBlock::new, p -> stone(p));

	public static void register(IEventBus modEventBus) {
		BLOCKS.register(modEventBus);
	}

}
