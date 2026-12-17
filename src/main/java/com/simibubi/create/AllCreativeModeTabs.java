package com.simibubi.create;

import java.util.function.Supplier;

import com.simibubi.create.content.decoration.palettes.AllPaletteBlocks;

import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.CreativeModeTab;
import net.minecraft.world.item.CreativeModeTabs;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.registries.DeferredItem;
import net.neoforged.neoforge.registries.DeferredRegister;

import com.simibubi.create.content.decoration.palettes.VanillaPaletteBlocks;
import com.simibubi.create.content.decoration.palettes.WindowPaletteBlocks;
import com.simibubi.create.content.decoration.palettes.CopperPaletteBlocks;
import com.simibubi.create.content.decoration.MetalDecorationBlocks;
import com.simibubi.create.content.decoration.slidingDoor.SlidingDoorBlocks;
public class AllCreativeModeTabs {

	public static final DeferredRegister<CreativeModeTab> TABS = DeferredRegister.create(Registries.CREATIVE_MODE_TAB, Create.ID);

	public static final Supplier<CreativeModeTab> BASE = TABS.register("base", () -> CreativeModeTab.builder()
		.title(Component.translatable("itemGroup.create.base"))
		.withTabsBefore(CreativeModeTabs.SPAWN_EGGS)
		.icon(() -> AllItems.COGWHEEL.get()
			.getDefaultInstance())
		.displayItems((parameters, output) -> {
			output.accept(AllItems.ANDESITE_ALLOY.get());
			output.accept(AllItems.WRENCH.get());
			output.accept(AllItems.GOGGLES.get());
			output.accept(AllItems.COPPER_DIVING_HELMET.get()); // E1
			output.accept(AllItems.COPPER_BACKTANK.get());
			output.accept(AllItems.COPPER_DIVING_BOOTS.get());
			output.accept(AllItems.NETHERITE_DIVING_HELMET.get());
			output.accept(AllItems.NETHERITE_BACKTANK.get());
			output.accept(AllItems.NETHERITE_DIVING_BOOTS.get());
			output.accept(AllItems.FILTER.get());
			output.accept(AllItems.ATTRIBUTE_FILTER.get());
			output.accept(AllItems.SAND_PAPER.get());
			output.accept(AllItems.RED_SAND_PAPER.get());
			output.accept(AllItems.SHAFT.get());
			output.accept(AllItems.COGWHEEL.get());
			output.accept(AllItems.LARGE_COGWHEEL.get());
			output.accept(AllItems.GEARBOX.get());
			output.accept(AllItems.VERTICAL_GEARBOX.get());
			output.accept(AllItems.GEARSHIFT.get());
			output.accept(AllItems.CLUTCH.get());
			output.accept(AllItems.ENCASED_CHAIN_DRIVE.get());
			output.accept(AllItems.ADJUSTABLE_CHAIN_GEARSHIFT.get());
			output.accept(AllItems.SEQUENCED_GEARSHIFT.get()); // M4
			output.accept(AllItems.ROTATION_SPEED_CONTROLLER.get()); // M4
			output.accept(AllItems.WATER_WHEEL.get());
			output.accept(AllItems.LARGE_WATER_WHEEL.get());
			output.accept(AllItems.CREATIVE_MOTOR.get());
			output.accept(AllItems.HAND_CRANK.get()); // M4
			output.accept(AllItems.COPPER_VALVE_HANDLE.get()); // M4
			// M4: Create shows the dyed valve handles in creative search only
			AllItems.DYED_VALVE_HANDLES.values()
				.forEach(i -> output.accept(i.get(), CreativeModeTab.TabVisibility.SEARCH_TAB_ONLY));
			output.accept(AllItems.ANDESITE_CASING.get());
			output.accept(AllItems.COPPER_CASING.get());
			output.accept(AllItems.BRASS_CASING.get());
			output.accept(AllItems.BELT_CONNECTOR.get());
			output.accept(AllItems.DEPOT.get());
			output.accept(AllItems.BASIN.get());
			output.accept(AllItems.HYDRO_DAM.get());
			output.accept(AllItems.HYDRO_DAM_HOUSING.get());
			output.accept(AllItems.MECHANICAL_PRESS.get());
			output.accept(AllItems.DEPLOYER.get());
			output.accept(AllItems.MECHANICAL_SAW.get()); // M2
			output.accept(AllItems.MECHANICAL_MIXER.get());
			output.accept(AllItems.SPOUT.get());
			output.accept(AllItems.ITEM_DRAIN.get());
			output.accept(AllItems.FLUID_PIPE.get());
			output.accept(AllItems.MECHANICAL_PUMP.get());
			output.accept(AllItems.HOSE_PULLEY.get()); // F1
			output.accept(AllItems.FLUID_TANK.get());
			output.accept(AllItems.STEAM_ENGINE.get());
			output.accept(AllItems.ITEM_VAULT.get());
			output.accept(AllItems.MECHANICAL_ARM.get());
			output.accept(AllItems.ANDESITE_FUNNEL.get());
			output.accept(AllItems.BRASS_FUNNEL.get());
			output.accept(AllItems.CHUTE.get());
			output.accept(AllItems.MILLSTONE.get());
			output.accept(AllItems.CRUSHING_WHEEL.get());
			output.accept(AllItems.ENCASED_FAN.get());
			output.accept(AllItems.PROPELLER.get());
			output.accept(AllItems.SPEEDOMETER.get());
			output.accept(AllItems.STRESSOMETER.get());
			output.accept(AllItems.WHEAT_FLOUR.get());
			output.accept(AllItems.ROSE_QUARTZ.get());
			output.accept(AllItems.POLISHED_ROSE_QUARTZ.get());
			output.accept(AllItems.ELECTRON_TUBE.get());
			output.accept(AllItems.ROSE_QUARTZ_BLOCK.get());
			output.accept(AllItems.ROSE_QUARTZ_TILES.get());
			output.accept(AllItems.SMALL_ROSE_QUARTZ_TILES.get());
			output.accept(AllItems.COPPER_SHEET.get());
			output.accept(AllItems.BRASS_SHEET.get());
			output.accept(AllItems.IRON_SHEET.get());
			output.accept(AllItems.WHISK.get());
			output.accept(AllItems.BRASS_HAND.get());
			output.accept(AllItems.GOLDEN_SHEET.get());
			output.accept(AllItems.PRECISION_MECHANISM.get());
			output.accept(AllItems.INDUSTRIAL_IRON_BLOCK.get());
			for (DeferredItem<? extends BlockItem> item : MetalDecorationBlocks.ITEMS) { // D7
				output.accept(item.get());
			}
			output.accept(AllItems.ZINC_ORE.get());
			output.accept(AllItems.DEEPSLATE_ZINC_ORE.get());
			output.accept(AllItems.RAW_ZINC_BLOCK.get());
			output.accept(AllItems.ZINC_BLOCK.get());
			output.accept(AllItems.RAW_ZINC.get());
			output.accept(AllItems.ZINC_INGOT.get());
			output.accept(AllItems.ZINC_NUGGET.get());
			output.accept(AllItems.BRASS_BLOCK.get());
			output.accept(AllItems.BRASS_INGOT.get());
			output.accept(AllItems.BRASS_NUGGET.get());
			output.accept(AllItems.CRUSHED_ZINC.get());
			output.accept(AllItems.CRUSHED_IRON.get());
			output.accept(AllItems.CRUSHED_COPPER.get());
			output.accept(AllItems.CRUSHED_GOLD.get());
			output.accept(AllItems.EXP_NUGGET.get());
			output.accept(AllItems.CINDER_FLOUR.get());
			output.accept(AllItems.POWDERED_OBSIDIAN.get());
			AllItems.DUSTS.forEach(dust -> output.accept(dust.get()));
			output.accept(AllItems.BRASS_AMALGAM.get());
			output.accept(AllItems.EMPTY_BLAZE_BURNER.get());
			output.accept(AllItems.BLAZE_BURNER.get());
			output.accept(AllItems.BLAZE_CAKE_BASE.get());
			output.accept(AllItems.BLAZE_CAKE.get());
			output.accept(AllItems.CREATIVE_BLAZE_CAKE.get());
			output.accept(AllItems.METAL_GIRDER.get()); // girders
			output.accept(AllFluids.HONEY.bucket.get());
			output.accept(AllFluids.CHOCOLATE.bucket.get());
			output.accept(AllItems.MECHANICAL_DRILL.get()); // drill
			// C1p / C1a: Create's order
			output.accept(AllItems.WINDMILL_BEARING.get());
			output.accept(AllItems.MECHANICAL_BEARING.get());
			output.accept(AllItems.MECHANICAL_PISTON.get()); // C3
			output.accept(AllItems.STICKY_MECHANICAL_PISTON.get());
			output.accept(AllItems.PISTON_EXTENSION_POLE.get());
			output.accept(AllItems.ROPE_PULLEY.get()); // C4
			output.accept(AllItems.LINEAR_CHASSIS.get());
			output.accept(AllItems.SECONDARY_LINEAR_CHASSIS.get());
			output.accept(AllItems.RADIAL_CHASSIS.get());
			output.accept(AllItems.SUPER_GLUE.get());
			output.accept(AllItems.SAIL_FRAME.get());
			output.accept(AllItems.SAIL.get());
			for (DeferredItem<BlockItem> item : WindowPaletteBlocks.ITEMS) { // D5
				output.accept(item.get());
			}

			for (DeferredItem<BlockItem> item : VanillaPaletteBlocks.ITEMS) { // D4
				output.accept(item.get());
			}
			for (DeferredItem<BlockItem> item : CopperPaletteBlocks.ITEMS) { // D6
				output.accept(item.get());
			}
			for (DeferredItem<BlockItem> item : SlidingDoorBlocks.ITEMS) { // D8
				output.accept(item.get());
			}
			for (DeferredItem<BlockItem> item : AllPaletteBlocks.ITEMS) {
				output.accept(item.get());
}
		})
		.build());

	public static void register(IEventBus modEventBus) {
		TABS.register(modEventBus);
	}

}
