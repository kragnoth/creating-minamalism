package com.simibubi.create;

import com.simibubi.create.content.equipment.goggles.GogglesItem;
import com.simibubi.create.content.equipment.sandPaper.SandPaperItem;
import com.simibubi.create.content.equipment.wrench.WrenchItem;
import com.simibubi.create.content.fluids.tank.FluidTankItem;
import com.simibubi.create.content.kinetics.belt.item.BeltConnectorItem;
import com.simibubi.create.content.kinetics.gearbox.VerticalGearboxItem;
import com.simibubi.create.content.kinetics.hydrodam.HydroDamBlockItem;
import com.simibubi.create.content.kinetics.hydrodam.HydroDamHousingBlockItem;
import com.simibubi.create.content.kinetics.press.AssemblyOperatorBlockItem;
import com.simibubi.create.content.kinetics.simpleRelays.CogwheelBlockItem;
import com.simibubi.create.content.kinetics.waterwheel.LargeWaterWheelBlockItem;
import com.simibubi.create.content.logistics.chute.ChuteItem;
import com.simibubi.create.content.logistics.funnel.FunnelItem;
import com.simibubi.create.content.materials.ExperienceNuggetItem;
import com.simibubi.create.content.processing.burner.BlazeBurnerBlockItem;
import com.simibubi.create.content.processing.sequenced.SequencedAssemblyItem;

import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.Rarity;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.registries.DeferredItem;
import net.neoforged.neoforge.registries.DeferredRegister;

/**
 * Item registry (block items included - Create registers those through Registrate).
 */
public class AllItems {

	public static final DeferredRegister.Items ITEMS = DeferredRegister.createItems(Create.ID);

	public static final DeferredItem<Item> ANDESITE_ALLOY = ITEMS.registerSimpleItem("andesite_alloy");

	public static final DeferredItem<BlockItem> SHAFT = ITEMS.registerSimpleBlockItem(AllBlocks.SHAFT);
	public static final DeferredItem<CogwheelBlockItem> COGWHEEL = ITEMS.registerItem("cogwheel",
		p -> new CogwheelBlockItem(AllBlocks.COGWHEEL.get(), p), p -> p.useBlockDescriptionPrefix());
	public static final DeferredItem<CogwheelBlockItem> LARGE_COGWHEEL = ITEMS.registerItem("large_cogwheel",
		p -> new CogwheelBlockItem(AllBlocks.LARGE_COGWHEEL.get(), p), p -> p.useBlockDescriptionPrefix());
	public static final DeferredItem<BlockItem> GEARSHIFT = ITEMS.registerSimpleBlockItem(AllBlocks.GEARSHIFT);
	public static final DeferredItem<BlockItem> CLUTCH = ITEMS.registerSimpleBlockItem(AllBlocks.CLUTCH);
	public static final DeferredItem<BlockItem> ENCASED_CHAIN_DRIVE = ITEMS.registerSimpleBlockItem(AllBlocks.ENCASED_CHAIN_DRIVE);
	public static final DeferredItem<BlockItem> ADJUSTABLE_CHAIN_GEARSHIFT =
		ITEMS.registerSimpleBlockItem(AllBlocks.ADJUSTABLE_CHAIN_GEARSHIFT);
	public static final DeferredItem<BlockItem> GEARBOX = ITEMS.registerSimpleBlockItem(AllBlocks.GEARBOX);
	public static final DeferredItem<VerticalGearboxItem> VERTICAL_GEARBOX =
		ITEMS.registerItem("vertical_gearbox", VerticalGearboxItem::new);
	public static final DeferredItem<BlockItem> CREATIVE_MOTOR =
		ITEMS.registerSimpleBlockItem(AllBlocks.CREATIVE_MOTOR, p -> p.rarity(Rarity.EPIC));

	public static final DeferredItem<BlockItem> WATER_WHEEL = ITEMS.registerSimpleBlockItem(AllBlocks.WATER_WHEEL);
	public static final DeferredItem<LargeWaterWheelBlockItem> LARGE_WATER_WHEEL = ITEMS.registerItem("large_water_wheel",
		p -> new LargeWaterWheelBlockItem(AllBlocks.LARGE_WATER_WHEEL.get(), p), p -> p.useBlockDescriptionPrefix());

	public static final DeferredItem<BlockItem> ANDESITE_CASING = ITEMS.registerSimpleBlockItem(AllBlocks.ANDESITE_CASING);
	public static final DeferredItem<BlockItem> COPPER_CASING = ITEMS.registerSimpleBlockItem(AllBlocks.COPPER_CASING);
	public static final DeferredItem<BlockItem> BRASS_CASING = ITEMS.registerSimpleBlockItem(AllBlocks.BRASS_CASING);
	public static final DeferredItem<BeltConnectorItem> BELT_CONNECTOR =
		ITEMS.registerItem("belt_connector", BeltConnectorItem::new);
	public static final DeferredItem<BlockItem> DEPOT = ITEMS.registerSimpleBlockItem(AllBlocks.DEPOT);
	public static final DeferredItem<BlockItem> BASIN = ITEMS.registerSimpleBlockItem(AllBlocks.BASIN);
	public static final DeferredItem<HydroDamBlockItem> HYDRO_DAM = ITEMS.registerItem("hydro_dam",
		p -> new HydroDamBlockItem(AllBlocks.HYDRO_DAM.get(), p), p -> p.useBlockDescriptionPrefix());
	public static final DeferredItem<HydroDamHousingBlockItem> HYDRO_DAM_HOUSING = ITEMS.registerItem("hydro_dam_housing",
		p -> new HydroDamHousingBlockItem(AllBlocks.HYDRO_DAM_HOUSING.get(), p), p -> p.useBlockDescriptionPrefix());

	public static final DeferredItem<BlockItem> ENCASED_FAN = ITEMS.registerSimpleBlockItem(AllBlocks.ENCASED_FAN);
	public static final DeferredItem<Item> PROPELLER = ITEMS.registerSimpleItem("propeller");
	public static final DeferredItem<BlockItem> MILLSTONE = ITEMS.registerSimpleBlockItem(AllBlocks.MILLSTONE);
	public static final DeferredItem<BlockItem> CRUSHING_WHEEL = ITEMS.registerSimpleBlockItem(AllBlocks.CRUSHING_WHEEL);
	public static final DeferredItem<BlockItem> SPEEDOMETER = ITEMS.registerSimpleBlockItem(AllBlocks.SPEEDOMETER);
	public static final DeferredItem<BlockItem> STRESSOMETER = ITEMS.registerSimpleBlockItem(AllBlocks.STRESSOMETER);

	public static final DeferredItem<AssemblyOperatorBlockItem> MECHANICAL_MIXER = ITEMS.registerItem("mechanical_mixer",
		p -> new AssemblyOperatorBlockItem(AllBlocks.MECHANICAL_MIXER.get(), p), p -> p.useBlockDescriptionPrefix());
	public static final DeferredItem<AssemblyOperatorBlockItem> DEPLOYER = ITEMS.registerItem("deployer",
		p -> new AssemblyOperatorBlockItem(AllBlocks.DEPLOYER.get(), p), p -> p.useBlockDescriptionPrefix());
	public static final DeferredItem<AssemblyOperatorBlockItem> MECHANICAL_PRESS = ITEMS.registerItem("mechanical_press",
		p -> new AssemblyOperatorBlockItem(AllBlocks.MECHANICAL_PRESS.get(), p), p -> p.useBlockDescriptionPrefix());

	// Phase Z1: zinc
	public static final DeferredItem<BlockItem> ZINC_ORE = ITEMS.registerSimpleBlockItem(AllBlocks.ZINC_ORE);
	public static final DeferredItem<BlockItem> DEEPSLATE_ZINC_ORE =
		ITEMS.registerSimpleBlockItem(AllBlocks.DEEPSLATE_ZINC_ORE);
	public static final DeferredItem<BlockItem> RAW_ZINC_BLOCK = ITEMS.registerSimpleBlockItem(AllBlocks.RAW_ZINC_BLOCK);
	public static final DeferredItem<BlockItem> ZINC_BLOCK = ITEMS.registerSimpleBlockItem(AllBlocks.ZINC_BLOCK);
	public static final DeferredItem<Item> RAW_ZINC = ITEMS.registerSimpleItem("raw_zinc");
	public static final DeferredItem<Item> ZINC_INGOT = ITEMS.registerSimpleItem("zinc_ingot");
	public static final DeferredItem<Item> ZINC_NUGGET = ITEMS.registerSimpleItem("zinc_nugget");
	public static final DeferredItem<BlockItem> BRASS_BLOCK = ITEMS.registerSimpleBlockItem(AllBlocks.BRASS_BLOCK);
	public static final DeferredItem<Item> BRASS_INGOT = ITEMS.registerSimpleItem("brass_ingot");
	public static final DeferredItem<Item> BRASS_NUGGET = ITEMS.registerSimpleItem("brass_nugget");
	public static final DeferredItem<Item> CRUSHED_ZINC = ITEMS.registerSimpleItem("crushed_raw_zinc");

	// Phase Z2: what the crushing wheels produce
	public static final DeferredItem<ExperienceNuggetItem> EXP_NUGGET =
		ITEMS.registerItem("experience_nugget", ExperienceNuggetItem::new, p -> p.rarity(Rarity.UNCOMMON));
	public static final DeferredItem<Item> CRUSHED_IRON = ITEMS.registerSimpleItem("crushed_raw_iron");
	public static final DeferredItem<Item> CRUSHED_COPPER = ITEMS.registerSimpleItem("crushed_raw_copper");
	public static final DeferredItem<Item> CRUSHED_GOLD = ITEMS.registerSimpleItem("crushed_raw_gold");
	public static final DeferredItem<Item> CINDER_FLOUR = ITEMS.registerSimpleItem("cinder_flour");
	public static final DeferredItem<Item> POWDERED_OBSIDIAN = ITEMS.registerSimpleItem("powdered_obsidian");

	// Phase L5: the blaze burner. The empty burner captures a blaze; the filled one is the burner block's item.
	public static final DeferredItem<AssemblyOperatorBlockItem> SPOUT = ITEMS.registerItem("spout",
		p -> new AssemblyOperatorBlockItem(AllBlocks.SPOUT.get(), p), p -> p.useBlockDescriptionPrefix());
	public static final DeferredItem<BlockItem> ITEM_DRAIN = ITEMS.registerSimpleBlockItem(AllBlocks.ITEM_DRAIN);

	public static final DeferredItem<BlockItem> FLUID_PIPE = ITEMS.registerSimpleBlockItem(AllBlocks.FLUID_PIPE);
	public static final DeferredItem<BlockItem> MECHANICAL_PUMP = ITEMS.registerSimpleBlockItem(AllBlocks.MECHANICAL_PUMP);
	public static final DeferredItem<FluidTankItem> FLUID_TANK = ITEMS.registerItem("fluid_tank",
		p -> new FluidTankItem(AllBlocks.FLUID_TANK.get(), p), p -> p.useBlockDescriptionPrefix());

	public static final DeferredItem<FunnelItem> ANDESITE_FUNNEL = ITEMS.registerItem("andesite_funnel",
		p -> new FunnelItem(AllBlocks.ANDESITE_FUNNEL.get(), p), p -> p.useBlockDescriptionPrefix());
	public static final DeferredItem<FunnelItem> BRASS_FUNNEL = ITEMS.registerItem("brass_funnel",
		p -> new FunnelItem(AllBlocks.BRASS_FUNNEL.get(), p), p -> p.useBlockDescriptionPrefix());
	public static final DeferredItem<ChuteItem> CHUTE = ITEMS.registerItem("chute",
		p -> new ChuteItem(AllBlocks.CHUTE.get(), p), p -> p.useBlockDescriptionPrefix());
	public static final DeferredItem<BlockItem> INDUSTRIAL_IRON_BLOCK =
		ITEMS.registerSimpleBlockItem(AllBlocks.INDUSTRIAL_IRON_BLOCK);

	public static final DeferredItem<BlazeBurnerBlockItem> EMPTY_BLAZE_BURNER =
		ITEMS.registerItem("empty_blaze_burner", BlazeBurnerBlockItem::empty);
	public static final DeferredItem<BlazeBurnerBlockItem> BLAZE_BURNER = ITEMS.registerItem("blaze_burner",
		p -> BlazeBurnerBlockItem.withBlaze(AllBlocks.BLAZE_BURNER.get(), p), p -> p.useBlockDescriptionPrefix());
	public static final DeferredItem<Item> BLAZE_CAKE_BASE = ITEMS.registerSimpleItem("blaze_cake_base");
	public static final DeferredItem<Item> BLAZE_CAKE = ITEMS.registerSimpleItem("blaze_cake");
	public static final DeferredItem<Item> CREATIVE_BLAZE_CAKE =
		ITEMS.registerItem("creative_blaze_cake", Item::new, p -> p.rarity(Rarity.EPIC));

	// Phase I: equipment
	public static final DeferredItem<WrenchItem> WRENCH = ITEMS.registerItem("wrench", WrenchItem::new,
		p -> p.stacksTo(1));
	public static final DeferredItem<GogglesItem> GOGGLES = ITEMS.registerItem("goggles", GogglesItem::new,
		p -> p.stacksTo(1)
			.equippable(EquipmentSlot.HEAD));

	// Sandpaper: polishes items (create:sandpaper_polishing recipes) and scrapes oxidation / wax off blocks
	public static final DeferredItem<SandPaperItem> SAND_PAPER = ITEMS.registerItem("sand_paper", SandPaperItem::new);
	public static final DeferredItem<SandPaperItem> RED_SAND_PAPER =
		ITEMS.registerItem("red_sand_paper", SandPaperItem::new);

	public static final DeferredItem<Item> ROSE_QUARTZ = ITEMS.registerSimpleItem("rose_quartz");
	public static final DeferredItem<Item> POLISHED_ROSE_QUARTZ = ITEMS.registerSimpleItem("polished_rose_quartz");
	public static final DeferredItem<Item> ELECTRON_TUBE = ITEMS.registerSimpleItem("electron_tube");
	public static final DeferredItem<BlockItem> ROSE_QUARTZ_BLOCK =
		ITEMS.registerSimpleBlockItem(AllBlocks.ROSE_QUARTZ_BLOCK);
	public static final DeferredItem<BlockItem> ROSE_QUARTZ_TILES =
		ITEMS.registerSimpleBlockItem(AllBlocks.ROSE_QUARTZ_TILES);
	public static final DeferredItem<BlockItem> SMALL_ROSE_QUARTZ_TILES =
		ITEMS.registerSimpleBlockItem(AllBlocks.SMALL_ROSE_QUARTZ_TILES);

	public static final DeferredItem<Item> WHEAT_FLOUR = ITEMS.registerSimpleItem("wheat_flour");
	public static final DeferredItem<Item> COPPER_SHEET = ITEMS.registerSimpleItem("copper_sheet");
	public static final DeferredItem<Item> BRASS_SHEET = ITEMS.registerSimpleItem("brass_sheet");
	public static final DeferredItem<Item> IRON_SHEET = ITEMS.registerSimpleItem("iron_sheet");
	public static final DeferredItem<Item> WHISK = ITEMS.registerSimpleItem("whisk");
	public static final DeferredItem<Item> BRASS_HAND = ITEMS.registerSimpleItem("brass_hand");
	public static final DeferredItem<Item> GOLDEN_SHEET = ITEMS.registerSimpleItem("golden_sheet");
	public static final DeferredItem<Item> PRECISION_MECHANISM = ITEMS.registerSimpleItem("precision_mechanism");
	public static final DeferredItem<SequencedAssemblyItem> INCOMPLETE_PRECISION_MECHANISM =
		ITEMS.registerItem("incomplete_precision_mechanism", SequencedAssemblyItem::new);

	public static void register(IEventBus modEventBus) {
		ITEMS.register(modEventBus);
	}

}
