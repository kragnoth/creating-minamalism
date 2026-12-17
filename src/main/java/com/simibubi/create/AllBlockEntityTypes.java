package com.simibubi.create;

import java.util.HashSet;
import java.util.Set;
import java.util.function.Supplier;

import com.simibubi.create.content.contraptions.bearing.MechanicalBearingBlockEntity;
import com.simibubi.create.content.contraptions.bearing.WindmillBearingBlockEntity;
import com.simibubi.create.content.contraptions.chassis.ChassisBlockEntity;
import com.simibubi.create.content.fluids.drain.ItemDrainBlockEntity;
import com.simibubi.create.content.fluids.pipes.FluidPipeBlockEntity;
import com.simibubi.create.content.fluids.pipes.StraightPipeBlockEntity;
import com.simibubi.create.content.fluids.pump.PumpBlockEntity;
import com.simibubi.create.content.fluids.spout.SpoutBlockEntity;
import com.simibubi.create.content.fluids.tank.FluidTankBlockEntity;
import com.simibubi.create.content.kinetics.belt.BeltBlockEntity;
import com.simibubi.create.content.kinetics.chainDrive.ChainGearshiftBlockEntity;
import com.simibubi.create.content.kinetics.crank.HandCrankBlockEntity;
import com.simibubi.create.content.kinetics.crank.ValveHandleBlockEntity;
import com.simibubi.create.content.kinetics.crusher.CrushingWheelBlockEntity;
import com.simibubi.create.content.kinetics.crusher.CrushingWheelControllerBlockEntity;
import com.simibubi.create.content.kinetics.deployer.DeployerBlockEntity;
import com.simibubi.create.content.kinetics.drill.DrillBlockEntity;
import com.simibubi.create.content.kinetics.fan.EncasedFanBlockEntity;
import com.simibubi.create.content.kinetics.gauge.SpeedGaugeBlockEntity;
import com.simibubi.create.content.kinetics.gauge.StressGaugeBlockEntity;
import com.simibubi.create.content.kinetics.gearbox.GearboxBlockEntity;
import com.simibubi.create.content.kinetics.hydrodam.HydroDamHousingBlockEntity;
import com.simibubi.create.content.kinetics.mechanicalArm.ArmBlockEntity;
import com.simibubi.create.content.kinetics.millstone.MillstoneBlockEntity;
import com.simibubi.create.content.kinetics.mixer.MechanicalMixerBlockEntity;
import com.simibubi.create.content.kinetics.motor.CreativeMotorBlockEntity;
import com.simibubi.create.content.kinetics.press.MechanicalPressBlockEntity;
import com.simibubi.create.content.kinetics.saw.SawBlockEntity;
import com.simibubi.create.content.kinetics.simpleRelays.SimpleKineticBlockEntity;
import com.simibubi.create.content.kinetics.speedController.SpeedControllerBlockEntity;
import com.simibubi.create.content.kinetics.steamEngine.PoweredShaftBlockEntity;
import com.simibubi.create.content.kinetics.steamEngine.SteamEngineBlockEntity;
import com.simibubi.create.content.kinetics.transmission.ClutchBlockEntity;
import com.simibubi.create.content.kinetics.transmission.GearshiftBlockEntity;
import com.simibubi.create.content.kinetics.transmission.sequencer.SequencedGearshiftBlockEntity;
import com.simibubi.create.content.kinetics.waterwheel.LargeWaterWheelBlockEntity;
import com.simibubi.create.content.kinetics.waterwheel.WaterWheelBlockEntity;
import com.simibubi.create.content.logistics.chute.ChuteBlockEntity;
import com.simibubi.create.content.logistics.depot.DepotBlockEntity;
import com.simibubi.create.content.logistics.funnel.FunnelBlockEntity;
import com.simibubi.create.content.logistics.vault.ItemVaultBlockEntity;
import com.simibubi.create.content.processing.basin.BasinBlockEntity;
import com.simibubi.create.content.processing.burner.BlazeBurnerBlockEntity;

import net.minecraft.core.registries.Registries;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.registries.DeferredRegister;

import com.simibubi.create.content.equipment.armor.BacktankBlockEntity;
import com.simibubi.create.content.contraptions.piston.MechanicalPistonBlockEntity;
import com.simibubi.create.content.contraptions.pulley.PulleyBlockEntity;
import com.simibubi.create.content.fluids.hosePulley.HosePulleyBlockEntity;
import com.simibubi.create.content.decoration.slidingDoor.SlidingDoorBlockEntity;
import com.simibubi.create.content.decoration.slidingDoor.SlidingDoorBlocks;
/**
 * Block entity types. Ids match Create's ("simple_kinetic", "motor", "gearbox").
 * Renderers are registered client-side in {@link CreateClient}.
 * <p>
 * 26.1.2: BlockEntityType.Builder is gone; NeoForge's access transformer makes the
 * {@code BlockEntityType(BlockEntitySupplier, Set<Block>)} constructor public.
 */
public class AllBlockEntityTypes {

	public static final DeferredRegister<BlockEntityType<?>> BLOCK_ENTITY_TYPES =
		DeferredRegister.create(Registries.BLOCK_ENTITY_TYPE, Create.ID);

	public static final Supplier<BlockEntityType<SimpleKineticBlockEntity>> SIMPLE_KINETIC =
		BLOCK_ENTITY_TYPES.register("simple_kinetic", () -> new BlockEntityType<>(
			(pos, state) -> new SimpleKineticBlockEntity(AllBlockEntityTypes.SIMPLE_KINETIC.get(), pos, state),
			Set.of(AllBlocks.SHAFT.get(), AllBlocks.COGWHEEL.get(), AllBlocks.LARGE_COGWHEEL.get())));

	public static final Supplier<BlockEntityType<CreativeMotorBlockEntity>> MOTOR =
		BLOCK_ENTITY_TYPES.register("motor", () -> new BlockEntityType<>(
			(pos, state) -> new CreativeMotorBlockEntity(AllBlockEntityTypes.MOTOR.get(), pos, state),
			Set.of(AllBlocks.CREATIVE_MOTOR.get())));

	public static final Supplier<BlockEntityType<GearboxBlockEntity>> GEARBOX =
		BLOCK_ENTITY_TYPES.register("gearbox", () -> new BlockEntityType<>(
			(pos, state) -> new GearboxBlockEntity(AllBlockEntityTypes.GEARBOX.get(), pos, state),
			Set.of(AllBlocks.GEARBOX.get())));

	public static final Supplier<BlockEntityType<WaterWheelBlockEntity>> WATER_WHEEL =
		BLOCK_ENTITY_TYPES.register("water_wheel", () -> new BlockEntityType<>(
			(pos, state) -> new WaterWheelBlockEntity(AllBlockEntityTypes.WATER_WHEEL.get(), pos, state),
			Set.of(AllBlocks.WATER_WHEEL.get())));

	public static final Supplier<BlockEntityType<LargeWaterWheelBlockEntity>> LARGE_WATER_WHEEL =
		BLOCK_ENTITY_TYPES.register("large_water_wheel", () -> new BlockEntityType<>(
			(pos, state) -> new LargeWaterWheelBlockEntity(AllBlockEntityTypes.LARGE_WATER_WHEEL.get(), pos, state),
			Set.of(AllBlocks.LARGE_WATER_WHEEL.get())));
	public static final Supplier<BlockEntityType<GearshiftBlockEntity>> GEARSHIFT =
		BLOCK_ENTITY_TYPES.register("gearshift", () -> new BlockEntityType<>(
			(pos, state) -> new GearshiftBlockEntity(AllBlockEntityTypes.GEARSHIFT.get(), pos, state),
			Set.of(AllBlocks.GEARSHIFT.get())));

	public static final Supplier<BlockEntityType<ClutchBlockEntity>> CLUTCH =
		BLOCK_ENTITY_TYPES.register("clutch", () -> new BlockEntityType<>(
			(pos, state) -> new ClutchBlockEntity(AllBlockEntityTypes.CLUTCH.get(), pos, state),
			Set.of(AllBlocks.CLUTCH.get())));

	public static final Supplier<BlockEntityType<ChainGearshiftBlockEntity>> ADJUSTABLE_CHAIN_GEARSHIFT =
		BLOCK_ENTITY_TYPES.register("adjustable_chain_gearshift", () -> new BlockEntityType<>(
			(pos, state) -> new ChainGearshiftBlockEntity(AllBlockEntityTypes.ADJUSTABLE_CHAIN_GEARSHIFT.get(), pos,
				state),
			Set.of(AllBlocks.ADJUSTABLE_CHAIN_GEARSHIFT.get())));

	public static final Supplier<BlockEntityType<BeltBlockEntity>> BELT =
		BLOCK_ENTITY_TYPES.register("belt", () -> new BlockEntityType<>(
			(pos, state) -> new BeltBlockEntity(AllBlockEntityTypes.BELT.get(), pos, state),
			Set.of(AllBlocks.BELT.get())));

	public static final Supplier<BlockEntityType<DepotBlockEntity>> DEPOT =
		BLOCK_ENTITY_TYPES.register("depot", () -> new BlockEntityType<>(
			(pos, state) -> new DepotBlockEntity(AllBlockEntityTypes.DEPOT.get(), pos, state),
			Set.of(AllBlocks.DEPOT.get())));

	public static final Supplier<BlockEntityType<BasinBlockEntity>> BASIN =
		BLOCK_ENTITY_TYPES.register("basin", () -> new BlockEntityType<>(
			(pos, state) -> new BasinBlockEntity(AllBlockEntityTypes.BASIN.get(), pos, state),
			Set.of(AllBlocks.BASIN.get())));

	public static final Supplier<BlockEntityType<SpoutBlockEntity>> SPOUT =
		BLOCK_ENTITY_TYPES.register("spout", () -> new BlockEntityType<>(
			(pos, state) -> new SpoutBlockEntity(AllBlockEntityTypes.SPOUT.get(), pos, state),
			Set.of(AllBlocks.SPOUT.get())));

	public static final Supplier<BlockEntityType<SlidingDoorBlockEntity>> SLIDING_DOOR = // D8
		BLOCK_ENTITY_TYPES.register("sliding_door", () -> new BlockEntityType<>(
			(pos, state) -> new SlidingDoorBlockEntity(AllBlockEntityTypes.SLIDING_DOOR.get(), pos, state),
			Set.of(SlidingDoorBlocks.ANDESITE_DOOR.get(), SlidingDoorBlocks.BRASS_DOOR.get(),
				SlidingDoorBlocks.COPPER_DOOR.get(), SlidingDoorBlocks.TRAIN_DOOR.get(),
				SlidingDoorBlocks.FRAMED_GLASS_DOOR.get())));
	public static final Supplier<BlockEntityType<ItemDrainBlockEntity>> ITEM_DRAIN =
		BLOCK_ENTITY_TYPES.register("item_drain", () -> new BlockEntityType<>(
			(pos, state) -> new ItemDrainBlockEntity(AllBlockEntityTypes.ITEM_DRAIN.get(), pos, state),
			Set.of(AllBlocks.ITEM_DRAIN.get())));

	public static final Supplier<BlockEntityType<FluidPipeBlockEntity>> FLUID_PIPE =
		BLOCK_ENTITY_TYPES.register("fluid_pipe", () -> new BlockEntityType<>(
			(pos, state) -> new FluidPipeBlockEntity(AllBlockEntityTypes.FLUID_PIPE.get(), pos, state),
			Set.of(AllBlocks.FLUID_PIPE.get())));

	public static final Supplier<BlockEntityType<FluidPipeBlockEntity>> ENCASED_FLUID_PIPE =
		BLOCK_ENTITY_TYPES.register("encased_fluid_pipe", () -> new BlockEntityType<>(
			(pos, state) -> new FluidPipeBlockEntity(AllBlockEntityTypes.ENCASED_FLUID_PIPE.get(), pos, state),
			Set.of(AllBlocks.ENCASED_FLUID_PIPE.get())));

	public static final Supplier<BlockEntityType<StraightPipeBlockEntity>> GLASS_FLUID_PIPE =
		BLOCK_ENTITY_TYPES.register("glass_fluid_pipe", () -> new BlockEntityType<>(
			(pos, state) -> new StraightPipeBlockEntity(AllBlockEntityTypes.GLASS_FLUID_PIPE.get(), pos, state),
			Set.of(AllBlocks.GLASS_FLUID_PIPE.get())));

	public static final Supplier<BlockEntityType<PumpBlockEntity>> MECHANICAL_PUMP =
		BLOCK_ENTITY_TYPES.register("mechanical_pump", () -> new BlockEntityType<>(
			(pos, state) -> new PumpBlockEntity(AllBlockEntityTypes.MECHANICAL_PUMP.get(), pos, state),
			Set.of(AllBlocks.MECHANICAL_PUMP.get())));

	// F1
	public static final Supplier<BlockEntityType<HosePulleyBlockEntity>> HOSE_PULLEY =
		BLOCK_ENTITY_TYPES.register("hose_pulley", () -> new BlockEntityType<>(
			(pos, state) -> new HosePulleyBlockEntity(AllBlockEntityTypes.HOSE_PULLEY.get(), pos, state),
			Set.of(AllBlocks.HOSE_PULLEY.get())));

	public static final Supplier<BlockEntityType<FluidTankBlockEntity>> FLUID_TANK =
		BLOCK_ENTITY_TYPES.register("fluid_tank", () -> new BlockEntityType<>(
			(pos, state) -> new FluidTankBlockEntity(AllBlockEntityTypes.FLUID_TANK.get(), pos, state),
			Set.of(AllBlocks.FLUID_TANK.get())));

	public static final Supplier<BlockEntityType<FunnelBlockEntity>> FUNNEL =
		BLOCK_ENTITY_TYPES.register("funnel", () -> new BlockEntityType<>(
			(pos, state) -> new FunnelBlockEntity(AllBlockEntityTypes.FUNNEL.get(), pos, state),
			Set.of(
				AllBlocks.ANDESITE_FUNNEL.get(), AllBlocks.ANDESITE_BELT_FUNNEL.get(),
				AllBlocks.BRASS_FUNNEL.get(), AllBlocks.BRASS_BELT_FUNNEL.get()
			)));

	public static final Supplier<BlockEntityType<ItemVaultBlockEntity>> ITEM_VAULT =
		BLOCK_ENTITY_TYPES.register("item_vault", () -> new BlockEntityType<>(
			(pos, state) -> new ItemVaultBlockEntity(AllBlockEntityTypes.ITEM_VAULT.get(), pos, state),
			Set.of(AllBlocks.ITEM_VAULT.get())));

	public static final Supplier<BlockEntityType<SteamEngineBlockEntity>> STEAM_ENGINE =
		BLOCK_ENTITY_TYPES.register("steam_engine", () -> new BlockEntityType<>(
			(pos, state) -> new SteamEngineBlockEntity(AllBlockEntityTypes.STEAM_ENGINE.get(), pos, state),
			Set.of(AllBlocks.STEAM_ENGINE.get())));

	public static final Supplier<BlockEntityType<PoweredShaftBlockEntity>> POWERED_SHAFT =
		BLOCK_ENTITY_TYPES.register("powered_shaft", () -> new BlockEntityType<>(
			(pos, state) -> new PoweredShaftBlockEntity(AllBlockEntityTypes.POWERED_SHAFT.get(), pos, state),
			Set.of(AllBlocks.POWERED_SHAFT.get())));

	public static final Supplier<BlockEntityType<ChuteBlockEntity>> CHUTE =
		BLOCK_ENTITY_TYPES.register("chute", () -> new BlockEntityType<>(
			(pos, state) -> new ChuteBlockEntity(AllBlockEntityTypes.CHUTE.get(), pos, state),
			Set.of(AllBlocks.CHUTE.get())));

	public static final Supplier<BlockEntityType<BlazeBurnerBlockEntity>> HEATER =
		BLOCK_ENTITY_TYPES.register("blaze_heater", () -> new BlockEntityType<>(
			(pos, state) -> new BlazeBurnerBlockEntity(AllBlockEntityTypes.HEATER.get(), pos, state),
			Set.of(AllBlocks.BLAZE_BURNER.get())));

	public static final Supplier<BlockEntityType<MechanicalMixerBlockEntity>> MECHANICAL_MIXER =
		BLOCK_ENTITY_TYPES.register("mechanical_mixer", () -> new BlockEntityType<>(
			(pos, state) -> new MechanicalMixerBlockEntity(AllBlockEntityTypes.MECHANICAL_MIXER.get(), pos, state),
			Set.of(AllBlocks.MECHANICAL_MIXER.get())));

	public static final Supplier<BlockEntityType<MechanicalPressBlockEntity>> MECHANICAL_PRESS =
		BLOCK_ENTITY_TYPES.register("mechanical_press", () -> new BlockEntityType<>(
			(pos, state) -> new MechanicalPressBlockEntity(AllBlockEntityTypes.MECHANICAL_PRESS.get(), pos, state),
			Set.of(AllBlocks.MECHANICAL_PRESS.get())));

	// M2
	public static final Supplier<BlockEntityType<SawBlockEntity>> SAW =
		BLOCK_ENTITY_TYPES.register("saw", () -> new BlockEntityType<>(
			(pos, state) -> new SawBlockEntity(AllBlockEntityTypes.SAW.get(), pos, state),
			Set.of(AllBlocks.MECHANICAL_SAW.get())));

	public static final Supplier<BlockEntityType<DeployerBlockEntity>> DEPLOYER =
		BLOCK_ENTITY_TYPES.register("deployer", () -> new BlockEntityType<>(
			(pos, state) -> new DeployerBlockEntity(AllBlockEntityTypes.DEPLOYER.get(), pos, state),
			Set.of(AllBlocks.DEPLOYER.get())));

	public static final Supplier<BlockEntityType<ArmBlockEntity>> MECHANICAL_ARM =
		BLOCK_ENTITY_TYPES.register("mechanical_arm", () -> new BlockEntityType<>(
			(pos, state) -> new ArmBlockEntity(AllBlockEntityTypes.MECHANICAL_ARM.get(), pos, state),
			Set.of(AllBlocks.MECHANICAL_ARM.get())));

	public static final Supplier<BlockEntityType<HydroDamHousingBlockEntity>> HYDRO_DAM_HOUSING =
		BLOCK_ENTITY_TYPES.register("hydro_dam_housing", () -> new BlockEntityType<>(
			(pos, state) -> new HydroDamHousingBlockEntity(AllBlockEntityTypes.HYDRO_DAM_HOUSING.get(), pos, state),
			Set.of(AllBlocks.HYDRO_DAM_HOUSING.get())));

	public static final Supplier<BlockEntityType<SpeedGaugeBlockEntity>> SPEEDOMETER =
		BLOCK_ENTITY_TYPES.register("speedometer", () -> new BlockEntityType<>(
			(pos, state) -> new SpeedGaugeBlockEntity(AllBlockEntityTypes.SPEEDOMETER.get(), pos, state),
			Set.of(AllBlocks.SPEEDOMETER.get())));

	public static final Supplier<BlockEntityType<StressGaugeBlockEntity>> STRESSOMETER =
		BLOCK_ENTITY_TYPES.register("stressometer", () -> new BlockEntityType<>(
			(pos, state) -> new StressGaugeBlockEntity(AllBlockEntityTypes.STRESSOMETER.get(), pos, state),
			Set.of(AllBlocks.STRESSOMETER.get())));

	public static final Supplier<BlockEntityType<MillstoneBlockEntity>> MILLSTONE =
		BLOCK_ENTITY_TYPES.register("millstone", () -> new BlockEntityType<>(
			(pos, state) -> new MillstoneBlockEntity(AllBlockEntityTypes.MILLSTONE.get(), pos, state),
			Set.of(AllBlocks.MILLSTONE.get())));

	public static final Supplier<BlockEntityType<CrushingWheelBlockEntity>> CRUSHING_WHEEL =
		BLOCK_ENTITY_TYPES.register("crushing_wheel", () -> new BlockEntityType<>(
			(pos, state) -> new CrushingWheelBlockEntity(AllBlockEntityTypes.CRUSHING_WHEEL.get(), pos, state),
			Set.of(AllBlocks.CRUSHING_WHEEL.get())));

	public static final Supplier<BlockEntityType<CrushingWheelControllerBlockEntity>> CRUSHING_WHEEL_CONTROLLER =
		BLOCK_ENTITY_TYPES.register("crushing_wheel_controller", () -> new BlockEntityType<>(
			(pos, state) -> new CrushingWheelControllerBlockEntity(
				AllBlockEntityTypes.CRUSHING_WHEEL_CONTROLLER.get(), pos, state),
			Set.of(AllBlocks.CRUSHING_WHEEL_CONTROLLER.get())));

	public static final Supplier<BlockEntityType<SimpleKineticBlockEntity>> ENCASED_SHAFT =
		BLOCK_ENTITY_TYPES.register("encased_shaft", () -> new BlockEntityType<>(
			(pos, state) -> new SimpleKineticBlockEntity(AllBlockEntityTypes.ENCASED_SHAFT.get(), pos, state),
			Set.of(AllBlocks.METAL_GIRDER_ENCASED_SHAFT.get(), AllBlocks.ANDESITE_ENCASED_SHAFT.get(), AllBlocks.COPPER_ENCASED_SHAFT.get(),
				AllBlocks.BRASS_ENCASED_SHAFT.get(), AllBlocks.ENCASED_CHAIN_DRIVE.get())));

	public static final Supplier<BlockEntityType<SimpleKineticBlockEntity>> ENCASED_COGWHEEL =
		BLOCK_ENTITY_TYPES.register("encased_cogwheel", () -> new BlockEntityType<>(
			(pos, state) -> new SimpleKineticBlockEntity(AllBlockEntityTypes.ENCASED_COGWHEEL.get(), pos, state),
			Set.of(AllBlocks.ANDESITE_ENCASED_COGWHEEL.get(), AllBlocks.COPPER_ENCASED_COGWHEEL.get(),
				AllBlocks.BRASS_ENCASED_COGWHEEL.get())));

	public static final Supplier<BlockEntityType<SimpleKineticBlockEntity>> ENCASED_LARGE_COGWHEEL =
		BLOCK_ENTITY_TYPES.register("encased_large_cogwheel", () -> new BlockEntityType<>(
			(pos, state) -> new SimpleKineticBlockEntity(AllBlockEntityTypes.ENCASED_LARGE_COGWHEEL.get(), pos, state),
			Set.of(AllBlocks.ANDESITE_ENCASED_LARGE_COGWHEEL.get(),
				AllBlocks.COPPER_ENCASED_LARGE_COGWHEEL.get(),
				AllBlocks.BRASS_ENCASED_LARGE_COGWHEEL.get())));

	public static final Supplier<BlockEntityType<EncasedFanBlockEntity>> ENCASED_FAN =
		BLOCK_ENTITY_TYPES.register("encased_fan", () -> new BlockEntityType<>(
			(pos, state) -> new EncasedFanBlockEntity(AllBlockEntityTypes.ENCASED_FAN.get(), pos, state),
			Set.of(AllBlocks.ENCASED_FAN.get())));

	// drill
	public static final Supplier<BlockEntityType<DrillBlockEntity>> DRILL =
		BLOCK_ENTITY_TYPES.register("drill", () -> new BlockEntityType<>(
			(pos, state) -> new DrillBlockEntity(AllBlockEntityTypes.DRILL.get(), pos, state),
			Set.of(AllBlocks.MECHANICAL_DRILL.get())));

	// M4
	public static final Supplier<BlockEntityType<HandCrankBlockEntity>> HAND_CRANK =
		BLOCK_ENTITY_TYPES.register("hand_crank", () -> new BlockEntityType<>(
			(pos, state) -> new HandCrankBlockEntity(AllBlockEntityTypes.HAND_CRANK.get(), pos, state),
			Set.of(AllBlocks.HAND_CRANK.get())));

	// M4
	public static final Supplier<BlockEntityType<SpeedControllerBlockEntity>> ROTATION_SPEED_CONTROLLER =
		BLOCK_ENTITY_TYPES.register("rotation_speed_controller", () -> new BlockEntityType<>(
			(pos, state) -> new SpeedControllerBlockEntity(AllBlockEntityTypes.ROTATION_SPEED_CONTROLLER.get(), pos, state),
			Set.of(AllBlocks.ROTATION_SPEED_CONTROLLER.get())));

	// M4
	public static final Supplier<BlockEntityType<SequencedGearshiftBlockEntity>> SEQUENCED_GEARSHIFT =
		BLOCK_ENTITY_TYPES.register("sequenced_gearshift", () -> new BlockEntityType<>(
			(pos, state) -> new SequencedGearshiftBlockEntity(AllBlockEntityTypes.SEQUENCED_GEARSHIFT.get(), pos, state),
			Set.of(AllBlocks.SEQUENCED_GEARSHIFT.get())));

	// M4
	public static final Supplier<BlockEntityType<ValveHandleBlockEntity>> VALVE_HANDLE =
		BLOCK_ENTITY_TYPES.register("valve_handle", () -> new BlockEntityType<>(
			(pos, state) -> new ValveHandleBlockEntity(AllBlockEntityTypes.VALVE_HANDLE.get(), pos, state),
			validValveHandles()));

	// C1p
	public static final Supplier<BlockEntityType<ChassisBlockEntity>> CHASSIS =
		BLOCK_ENTITY_TYPES.register("chassis", () -> new BlockEntityType<>(
			(pos, state) -> new ChassisBlockEntity(AllBlockEntityTypes.CHASSIS.get(), pos, state),
			Set.of(AllBlocks.RADIAL_CHASSIS.get(), AllBlocks.LINEAR_CHASSIS.get(), AllBlocks.SECONDARY_LINEAR_CHASSIS.get())));

	// C1a
	public static final Supplier<BlockEntityType<BacktankBlockEntity>> BACKTANK = // E1
		BLOCK_ENTITY_TYPES.register("backtank", () -> new BlockEntityType<>(
			(pos, state) -> new BacktankBlockEntity(AllBlockEntityTypes.BACKTANK.get(), pos, state),
			Set.of(AllBlocks.COPPER_BACKTANK.get(), AllBlocks.NETHERITE_BACKTANK.get())));
	public static final Supplier<BlockEntityType<MechanicalBearingBlockEntity>> MECHANICAL_BEARING =
		BLOCK_ENTITY_TYPES.register("mechanical_bearing", () -> new BlockEntityType<>(
			(pos, state) -> new MechanicalBearingBlockEntity(AllBlockEntityTypes.MECHANICAL_BEARING.get(), pos, state),
			Set.of(AllBlocks.MECHANICAL_BEARING.get())));

	// C1a
	public static final Supplier<BlockEntityType<WindmillBearingBlockEntity>> WINDMILL_BEARING =
		BLOCK_ENTITY_TYPES.register("windmill_bearing", () -> new BlockEntityType<>(
			(pos, state) -> new WindmillBearingBlockEntity(AllBlockEntityTypes.WINDMILL_BEARING.get(), pos, state),
			Set.of(AllBlocks.WINDMILL_BEARING.get())));

	// C3
	public static final Supplier<BlockEntityType<MechanicalPistonBlockEntity>> MECHANICAL_PISTON =
		BLOCK_ENTITY_TYPES.register("mechanical_piston", () -> new BlockEntityType<>(
			(pos, state) -> new MechanicalPistonBlockEntity(AllBlockEntityTypes.MECHANICAL_PISTON.get(), pos, state),
			Set.of(AllBlocks.MECHANICAL_PISTON.get(), AllBlocks.STICKY_MECHANICAL_PISTON.get())));

	// C4
	public static final Supplier<BlockEntityType<PulleyBlockEntity>> ROPE_PULLEY =
		BLOCK_ENTITY_TYPES.register("rope_pulley", () -> new BlockEntityType<>(
			(pos, state) -> new PulleyBlockEntity(AllBlockEntityTypes.ROPE_PULLEY.get(), pos, state),
			Set.of(AllBlocks.ROPE_PULLEY.get())));

	private static Set<Block> validValveHandles() {
		Set<Block> blocks = new HashSet<>();
		blocks.add(AllBlocks.COPPER_VALVE_HANDLE.get());
		AllBlocks.DYED_VALVE_HANDLES.values()
			.forEach(b -> blocks.add(b.get()));
		return blocks;
	}

	public static void register(IEventBus modEventBus) {
		BLOCK_ENTITY_TYPES.register(modEventBus);
	}

}
