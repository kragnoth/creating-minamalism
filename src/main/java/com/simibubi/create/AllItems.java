package com.simibubi.create;

import java.util.EnumMap;
import java.util.List;
import java.util.Map;

import com.simibubi.create.content.contraptions.bearing.BlankSailBlockItem;
import com.simibubi.create.content.contraptions.glue.SuperGlueItem;
import com.simibubi.create.content.equipment.goggles.GogglesItem;
import com.simibubi.create.content.equipment.sandPaper.SandPaperItem;
import com.simibubi.create.content.equipment.wrench.WrenchItem;
import com.simibubi.create.content.fluids.tank.FluidTankItem;
import com.simibubi.create.content.kinetics.belt.item.BeltConnectorItem;
import com.simibubi.create.content.kinetics.gearbox.VerticalGearboxItem;
import com.simibubi.create.content.kinetics.hydrodam.HydroDamBlockItem;
import com.simibubi.create.content.kinetics.hydrodam.HydroDamHousingBlockItem;
import com.simibubi.create.content.kinetics.mechanicalArm.ArmItem;
import com.simibubi.create.content.kinetics.press.AssemblyOperatorBlockItem;
import com.simibubi.create.content.kinetics.simpleRelays.CogwheelBlockItem;
import com.simibubi.create.content.kinetics.waterwheel.LargeWaterWheelBlockItem;
import com.simibubi.create.content.logistics.chute.ChuteItem;
import com.simibubi.create.content.logistics.filter.AttributeFilterItem;
import com.simibubi.create.content.logistics.filter.FilterItem;
import com.simibubi.create.content.logistics.filter.ListFilterItem;
import com.simibubi.create.content.logistics.funnel.FunnelItem;
import com.simibubi.create.content.logistics.vault.ItemVaultItem;
import com.simibubi.create.content.materials.ExperienceNuggetItem;
import com.simibubi.create.content.processing.burner.BlazeBurnerBlockItem;
import com.simibubi.create.content.processing.sequenced.SequencedAssemblyItem;

import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.DyeColor;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.Rarity;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.registries.DeferredItem;
import net.neoforged.neoforge.registries.DeferredRegister;

import com.simibubi.create.content.equipment.armor.AllArmorMaterials;
import com.simibubi.create.content.equipment.armor.BacktankItem;
import com.simibubi.create.content.equipment.armor.DivingBootsItem;
import com.simibubi.create.content.equipment.armor.DivingHelmetItem;
import net.minecraft.world.item.equipment.ArmorType;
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
	// M2
	public static final DeferredItem<BlockItem> MECHANICAL_SAW = ITEMS.registerSimpleBlockItem(AllBlocks.MECHANICAL_SAW);
	public static final DeferredItem<AssemblyOperatorBlockItem> DEPLOYER = ITEMS.registerItem("deployer",
		p -> new AssemblyOperatorBlockItem(AllBlocks.DEPLOYER.get(), p), p -> p.useBlockDescriptionPrefix());
	public static final DeferredItem<AssemblyOperatorBlockItem> MECHANICAL_PRESS = ITEMS.registerItem("mechanical_press",
		p -> new AssemblyOperatorBlockItem(AllBlocks.MECHANICAL_PRESS.get(), p), p -> p.useBlockDescriptionPrefix());

	public static final DeferredItem<ArmItem> MECHANICAL_ARM = ITEMS.registerItem("mechanical_arm",
		p -> new ArmItem(AllBlocks.MECHANICAL_ARM.get(), p), p -> p.useBlockDescriptionPrefix());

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

	// Dusts of natural materials (port addition): washing crushed raw material gives its dust (instead of nuggets).
	// Dusts of metals with an ingot in the port smelt / blast to it; the others are items only for now.
	public static final DeferredItem<Item> IRON_DUST = ITEMS.registerSimpleItem("iron_dust");
	public static final DeferredItem<Item> GOLD_DUST = ITEMS.registerSimpleItem("gold_dust");
	public static final DeferredItem<Item> COPPER_DUST = ITEMS.registerSimpleItem("copper_dust");
	public static final DeferredItem<Item> ZINC_DUST = ITEMS.registerSimpleItem("zinc_dust");
	public static final DeferredItem<Item> TIN_DUST = ITEMS.registerSimpleItem("tin_dust");
	public static final DeferredItem<Item> LEAD_DUST = ITEMS.registerSimpleItem("lead_dust");
	public static final DeferredItem<Item> SILVER_DUST = ITEMS.registerSimpleItem("silver_dust");
	public static final DeferredItem<Item> NICKEL_DUST = ITEMS.registerSimpleItem("nickel_dust");
	public static final DeferredItem<Item> ALUMINUM_DUST = ITEMS.registerSimpleItem("aluminum_dust");
	public static final DeferredItem<Item> URANIUM_DUST = ITEMS.registerSimpleItem("uranium_dust");
	public static final DeferredItem<Item> OSMIUM_DUST = ITEMS.registerSimpleItem("osmium_dust");
	public static final DeferredItem<Item> PLATINUM_DUST = ITEMS.registerSimpleItem("platinum_dust");
	public static final DeferredItem<Item> IRIDIUM_DUST = ITEMS.registerSimpleItem("iridium_dust");
	public static final DeferredItem<Item> COBALT_DUST = ITEMS.registerSimpleItem("cobalt_dust");
	public static final DeferredItem<Item> TITANIUM_DUST = ITEMS.registerSimpleItem("titanium_dust");
	public static final DeferredItem<Item> TUNGSTEN_DUST = ITEMS.registerSimpleItem("tungsten_dust");
	public static final DeferredItem<Item> CHROMIUM_DUST = ITEMS.registerSimpleItem("chromium_dust");
	public static final DeferredItem<Item> MAGNESIUM_DUST = ITEMS.registerSimpleItem("magnesium_dust");
	public static final DeferredItem<Item> DIAMOND_DUST = ITEMS.registerSimpleItem("diamond_dust");
	public static final DeferredItem<Item> EMERALD_DUST = ITEMS.registerSimpleItem("emerald_dust");
	public static final DeferredItem<Item> LAPIS_DUST = ITEMS.registerSimpleItem("lapis_dust");
	public static final DeferredItem<Item> QUARTZ_DUST = ITEMS.registerSimpleItem("quartz_dust");
	public static final DeferredItem<Item> COAL_DUST = ITEMS.registerSimpleItem("coal_dust");
	public static final DeferredItem<Item> AMETHYST_DUST = ITEMS.registerSimpleItem("amethyst_dust");
	public static final DeferredItem<Item> RUBY_DUST = ITEMS.registerSimpleItem("ruby_dust");
	public static final DeferredItem<Item> SAPPHIRE_DUST = ITEMS.registerSimpleItem("sapphire_dust");
	public static final DeferredItem<Item> PERIDOT_DUST = ITEMS.registerSimpleItem("peridot_dust");
	public static final DeferredItem<Item> SULFUR_DUST = ITEMS.registerSimpleItem("sulfur_dust");
	public static final DeferredItem<Item> SALTPETER_DUST = ITEMS.registerSimpleItem("saltpeter_dust");
	public static final DeferredItem<Item> SALT_DUST = ITEMS.registerSimpleItem("salt_dust");
	public static final DeferredItem<Item> FLUORITE_DUST = ITEMS.registerSimpleItem("fluorite_dust");
	public static final DeferredItem<Item> CERTUS_QUARTZ_DUST = ITEMS.registerSimpleItem("certus_quartz_dust");
	public static final DeferredItem<Item> APATITE_DUST = ITEMS.registerSimpleItem("apatite_dust");
	public static final DeferredItem<Item> CINNABAR_DUST = ITEMS.registerSimpleItem("cinnabar_dust");
	public static final DeferredItem<Item> GRAPHITE_DUST = ITEMS.registerSimpleItem("graphite_dust");

	// Copper dust + zinc dust (shapeless, lossy); smelts / blasts to 1 brass ingot.
	public static final DeferredItem<Item> BRASS_AMALGAM = ITEMS.registerSimpleItem("brass_amalgam");

	/** Every dust above, in creative-tab order. */
	public static final List<DeferredItem<Item>> DUSTS = List.of(
		IRON_DUST,
		GOLD_DUST,
		COPPER_DUST,
		ZINC_DUST,
		TIN_DUST,
		LEAD_DUST,
		SILVER_DUST,
		NICKEL_DUST,
		ALUMINUM_DUST,
		URANIUM_DUST,
		OSMIUM_DUST,
		PLATINUM_DUST,
		IRIDIUM_DUST,
		COBALT_DUST,
		TITANIUM_DUST,
		TUNGSTEN_DUST,
		CHROMIUM_DUST,
		MAGNESIUM_DUST,
		DIAMOND_DUST,
		EMERALD_DUST,
		LAPIS_DUST,
		QUARTZ_DUST,
		COAL_DUST,
		AMETHYST_DUST,
		RUBY_DUST,
		SAPPHIRE_DUST,
		PERIDOT_DUST,
		SULFUR_DUST,
		SALTPETER_DUST,
		SALT_DUST,
		FLUORITE_DUST,
		CERTUS_QUARTZ_DUST,
		APATITE_DUST,
		CINNABAR_DUST,
		GRAPHITE_DUST);

	// Phase L5: the blaze burner. The empty burner captures a blaze; the filled one is the burner block's item.
	public static final DeferredItem<AssemblyOperatorBlockItem> SPOUT = ITEMS.registerItem("spout",
		p -> new AssemblyOperatorBlockItem(AllBlocks.SPOUT.get(), p), p -> p.useBlockDescriptionPrefix());
	public static final DeferredItem<BlockItem> ITEM_DRAIN = ITEMS.registerSimpleBlockItem(AllBlocks.ITEM_DRAIN);

	public static final DeferredItem<BlockItem> FLUID_PIPE = ITEMS.registerSimpleBlockItem(AllBlocks.FLUID_PIPE);
	public static final DeferredItem<BlockItem> MECHANICAL_PUMP = ITEMS.registerSimpleBlockItem(AllBlocks.MECHANICAL_PUMP);
	public static final DeferredItem<BlockItem> HOSE_PULLEY = ITEMS.registerSimpleBlockItem(AllBlocks.HOSE_PULLEY); // F1
	public static final DeferredItem<FluidTankItem> FLUID_TANK = ITEMS.registerItem("fluid_tank",
		p -> new FluidTankItem(AllBlocks.FLUID_TANK.get(), p), p -> p.useBlockDescriptionPrefix());

	public static final DeferredItem<BlockItem> STEAM_ENGINE = ITEMS.registerSimpleBlockItem(AllBlocks.STEAM_ENGINE);

	public static final DeferredItem<FunnelItem> ANDESITE_FUNNEL = ITEMS.registerItem("andesite_funnel",
		p -> new FunnelItem(AllBlocks.ANDESITE_FUNNEL.get(), p), p -> p.useBlockDescriptionPrefix());
	public static final DeferredItem<FunnelItem> BRASS_FUNNEL = ITEMS.registerItem("brass_funnel",
		p -> new FunnelItem(AllBlocks.BRASS_FUNNEL.get(), p), p -> p.useBlockDescriptionPrefix());
	public static final DeferredItem<ItemVaultItem> ITEM_VAULT = ITEMS.registerItem("item_vault",
		p -> new ItemVaultItem(AllBlocks.ITEM_VAULT.get(), p), p -> p.useBlockDescriptionPrefix());
	public static final DeferredItem<BlockItem> REDSTONE_LINK = ITEMS.registerSimpleBlockItem(AllBlocks.REDSTONE_LINK); // L3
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
	public static final DeferredItem<Item> TRANSMITTER = ITEMS.registerSimpleItem("transmitter"); // L3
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
	// girders
	public static final DeferredItem<BlockItem> METAL_GIRDER = ITEMS.registerSimpleBlockItem(AllBlocks.METAL_GIRDER);
	// drill
	public static final DeferredItem<BlockItem> MECHANICAL_DRILL = ITEMS.registerSimpleBlockItem(AllBlocks.MECHANICAL_DRILL);

	// M4
	public static final DeferredItem<BlockItem> HAND_CRANK = ITEMS.registerSimpleBlockItem(AllBlocks.HAND_CRANK);
	// M4
	public static final DeferredItem<BlockItem> ROTATION_SPEED_CONTROLLER =
		ITEMS.registerSimpleBlockItem(AllBlocks.ROTATION_SPEED_CONTROLLER);
	// M4
	public static final DeferredItem<BlockItem> SEQUENCED_GEARSHIFT =
		ITEMS.registerSimpleBlockItem(AllBlocks.SEQUENCED_GEARSHIFT);
	// M4: copper + 16 dyed valve handles (item tag create:valve_handles)
	public static final DeferredItem<BlockItem> COPPER_VALVE_HANDLE =
		ITEMS.registerSimpleBlockItem(AllBlocks.COPPER_VALVE_HANDLE);
	public static final Map<DyeColor, DeferredItem<BlockItem>> DYED_VALVE_HANDLES = new EnumMap<>(DyeColor.class);

	static {
		AllBlocks.DYED_VALVE_HANDLES.forEach((colour, block) ->
			DYED_VALVE_HANDLES.put(colour, ITEMS.registerSimpleBlockItem(block)));
	}

	// Filters (list filter / attribute filter); the package filter is not ported
	public static final DeferredItem<ListFilterItem> FILTER = ITEMS.registerItem("filter", FilterItem::regular);
	public static final DeferredItem<AttributeFilterItem> ATTRIBUTE_FILTER =
		ITEMS.registerItem("attribute_filter", FilterItem::attribute);
	// C1p
	public static final DeferredItem<BlockItem> LINEAR_CHASSIS = ITEMS.registerSimpleBlockItem(AllBlocks.LINEAR_CHASSIS);
	// C1p
	public static final DeferredItem<BlockItem> RADIAL_CHASSIS = ITEMS.registerSimpleBlockItem(AllBlocks.RADIAL_CHASSIS);
	// C1p
	public static final DeferredItem<BlankSailBlockItem> SAIL = ITEMS.registerItem("white_sail",
		p -> new BlankSailBlockItem(AllBlocks.SAIL.get(), p), p -> p.useBlockDescriptionPrefix());
	// C1p
	public static final DeferredItem<BlockItem> SAIL_FRAME = ITEMS.registerSimpleBlockItem(AllBlocks.SAIL_FRAME);
	// C1p
	public static final DeferredItem<BlockItem> SECONDARY_LINEAR_CHASSIS = ITEMS.registerSimpleBlockItem(AllBlocks.SECONDARY_LINEAR_CHASSIS);

	// C1a: bearings (Create: BuilderTransformers.bearing item)
	public static final DeferredItem<BlockItem> MECHANICAL_BEARING = ITEMS.registerSimpleBlockItem(AllBlocks.MECHANICAL_BEARING);
	public static final DeferredItem<BlockItem> WINDMILL_BEARING = ITEMS.registerSimpleBlockItem(AllBlocks.WINDMILL_BEARING);
	// C3: pistons and the extension pole (the head has no item)
	public static final DeferredItem<BlockItem> MECHANICAL_PISTON = ITEMS.registerSimpleBlockItem(AllBlocks.MECHANICAL_PISTON);
	public static final DeferredItem<BlockItem> STICKY_MECHANICAL_PISTON = ITEMS.registerSimpleBlockItem(AllBlocks.STICKY_MECHANICAL_PISTON);
	public static final DeferredItem<BlockItem> PISTON_EXTENSION_POLE = ITEMS.registerSimpleBlockItem(AllBlocks.PISTON_EXTENSION_POLE);
	public static final DeferredItem<BlockItem> ROPE_PULLEY = ITEMS.registerSimpleBlockItem(AllBlocks.ROPE_PULLEY); // C4

	// C1p: Create: stacksTo(1), durability(99), tag minecraft:durability_enchantable
	// E1: diving gear (26.1 armor = data components, see AllArmorMaterials; backtank = equippable block item)
	public static final DeferredItem<DivingHelmetItem> COPPER_DIVING_HELMET = ITEMS.registerItem("copper_diving_helmet",
		DivingHelmetItem::new, p -> AllArmorMaterials.helmet(p, AllArmorMaterials.COPPER));
	public static final DeferredItem<BacktankItem> COPPER_BACKTANK = ITEMS.registerItem("copper_backtank",
		p -> new BacktankItem(AllBlocks.COPPER_BACKTANK.get(), p), p -> AllArmorMaterials.chest(p, AllArmorMaterials.COPPER));
	public static final DeferredItem<DivingBootsItem> COPPER_DIVING_BOOTS = ITEMS.registerItem("copper_diving_boots",
		DivingBootsItem::new, p -> p.humanoidArmor(AllArmorMaterials.COPPER, ArmorType.BOOTS));
	public static final DeferredItem<DivingHelmetItem> NETHERITE_DIVING_HELMET = ITEMS.registerItem("netherite_diving_helmet",
		DivingHelmetItem::new, p -> AllArmorMaterials.helmet(p, AllArmorMaterials.NETHERITE).fireResistant());
	public static final DeferredItem<BacktankItem> NETHERITE_BACKTANK = ITEMS.registerItem("netherite_backtank",
		p -> new BacktankItem(AllBlocks.NETHERITE_BACKTANK.get(), p),
		p -> AllArmorMaterials.chest(p, AllArmorMaterials.NETHERITE).fireResistant());
	public static final DeferredItem<DivingBootsItem> NETHERITE_DIVING_BOOTS = ITEMS.registerItem("netherite_diving_boots",
		DivingBootsItem::new, p -> p.humanoidArmor(AllArmorMaterials.NETHERITE, ArmorType.BOOTS).fireResistant());
	public static final DeferredItem<SuperGlueItem> SUPER_GLUE = ITEMS.registerItem("super_glue", SuperGlueItem::new,
		p -> p.stacksTo(1).durability(99));

	public static void register(IEventBus modEventBus) {
		ITEMS.register(modEventBus);
	}

}
