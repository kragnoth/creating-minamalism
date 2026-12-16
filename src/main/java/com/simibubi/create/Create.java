package com.simibubi.create;

import java.util.Random;

import org.slf4j.Logger;

import com.mojang.logging.LogUtils;
import com.simibubi.create.api.registry.CreateBuiltInRegistries;
import com.simibubi.create.api.registry.CreateDataMaps;
import com.simibubi.create.content.contraptions.ContraptionHandler;
import com.simibubi.create.content.decoration.encasing.CasingInteractions;
import com.simibubi.create.content.decoration.palettes.AllPaletteBlocks;
import com.simibubi.create.content.equipment.wrench.WrenchEventHandler;
import com.simibubi.create.content.fluids.drain.ItemDrainBlockEntity;
import com.simibubi.create.content.fluids.spout.SpoutBlockEntity;
import com.simibubi.create.content.fluids.tank.BoilerHeaters;
import com.simibubi.create.content.fluids.tank.FluidTankBlockEntity;
import com.simibubi.create.content.kinetics.KineticDebugReadout;
import com.simibubi.create.content.kinetics.TorquePropagator;
import com.simibubi.create.content.kinetics.belt.BeltBlockEntity;
import com.simibubi.create.content.kinetics.belt.BeltHelper;
import com.simibubi.create.content.kinetics.crank.ValveHandleBlock;
import com.simibubi.create.content.kinetics.crusher.CrushingWheelControllerBlockEntity;
import com.simibubi.create.content.kinetics.deployer.DeployerBlockEntity;
import com.simibubi.create.content.kinetics.deployer.ManualApplicationRecipe;
import com.simibubi.create.content.kinetics.drill.CobbleGenOptimisation;
import com.simibubi.create.content.kinetics.fan.processing.AllFanProcessingTypes;
import com.simibubi.create.content.kinetics.mechanicalArm.AllArmInteractionPointTypes;
import com.simibubi.create.content.kinetics.millstone.MillstoneBlockEntity;
import com.simibubi.create.content.kinetics.saw.SawBlockEntity;
import com.simibubi.create.content.logistics.chute.ChuteBlockEntity;
import com.simibubi.create.content.logistics.depot.DepotBlockEntity;
import com.simibubi.create.content.logistics.item.filter.attribute.AllItemAttributeTypes;
import com.simibubi.create.content.logistics.vault.ItemVaultBlockEntity;
import com.simibubi.create.content.processing.basin.BasinBlockEntity;
import com.simibubi.create.content.processing.burner.BlazeBurnerBlockEntity;
import com.simibubi.create.foundation.blockEntity.behaviour.ValueSettingsInputHandler;
import com.simibubi.create.foundation.networking.AllPackets;
import com.simibubi.create.foundation.recipe.RecipeFinder;
import com.simibubi.create.foundation.utility.ServerSpeedProvider;
import com.simibubi.create.infrastructure.config.AllConfigs;
import com.simibubi.create.infrastructure.worldgen.AllFeatures;
import com.simibubi.create.infrastructure.worldgen.AllPlacementModifiers;

import net.minecraft.resources.Identifier;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.ModContainer;
import net.neoforged.fml.common.Mod;
import net.neoforged.fml.config.ModConfig;
import net.neoforged.fml.event.lifecycle.FMLCommonSetupEvent;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.common.NeoForgeMod;
import net.neoforged.neoforge.event.OnDatapackSyncEvent;
import net.neoforged.neoforge.event.TagsUpdatedEvent;
import net.neoforged.neoforge.event.entity.EntityJoinLevelEvent;
import net.neoforged.neoforge.event.level.LevelEvent;
import net.neoforged.neoforge.event.tick.LevelTickEvent;
import net.neoforged.neoforge.event.tick.ServerTickEvent;

import com.simibubi.create.content.decoration.palettes.VanillaPaletteBlocks;
import com.simibubi.create.content.decoration.palettes.WindowPaletteBlocks;
import com.simibubi.create.content.decoration.palettes.CopperPaletteBlocks;
import com.simibubi.create.content.decoration.MetalDecorationBlocks;
import com.simibubi.create.content.fluids.hosePulley.HosePulleyBlockEntity;
import com.simibubi.create.content.redstone.link.RedstoneLinkNetworkHandler;
/**
 * Creating Minimalism - a minimal port of Create to Minecraft 26.1.2 / NeoForge.
 * <p>
 * Current scope: the rotation and stress network (shaft, cogwheel, large cogwheel,
 * gearboxes) driven by the creative motor, plus andesite alloy and basic recipes.
 */
@Mod(Create.ID)
public class Create {

	public static final String ID = "create";
	public static final String NAME = "Creating Minimalism";
	public static final Logger LOGGER = LogUtils.getLogger();
	public static final Random RANDOM = new Random();

	public static final TorquePropagator TORQUE_PROPAGATOR = new TorquePropagator();
	public static final RedstoneLinkNetworkHandler REDSTONE_LINK_NETWORK_HANDLER = new RedstoneLinkNetworkHandler(); // L3

	public Create(IEventBus modEventBus, ModContainer modContainer) {
		AllBlocks.register(modEventBus);
		AllItems.register(modEventBus);
		AllFluids.register(modEventBus);
		// Create: milk as a fluid (chocolate mixing, item drain / spout with milk buckets)
		NeoForgeMod.enableMilkFluid();
		AllPaletteBlocks.init();
		MetalDecorationBlocks.init(); // D7
		CopperPaletteBlocks.init(); // D6
		WindowPaletteBlocks.init(); // D5
		VanillaPaletteBlocks.init(); // D4
		AllBlockEntityTypes.register(modEventBus);
		AllCreativeModeTabs.register(modEventBus);
		AllRecipeTypes.register(modEventBus);
		AllDataComponents.register(modEventBus);
		AllMenuTypes.register(modEventBus);
		AllEntityTypes.register(modEventBus);
		AllContraptionTypes.register(modEventBus);
		AllMountedStorageTypes.register(modEventBus); // C1s1
		AllItemAttributeTypes.register(modEventBus);
		AllParticleTypes.register(modEventBus);
		AllSoundEvents.register(modEventBus);
		AllFeatures.register(modEventBus);
		AllPlacementModifiers.register(modEventBus);

		modEventBus.addListener(MillstoneBlockEntity::registerCapabilities);
		modEventBus.addListener(SawBlockEntity::registerCapabilities); // M2
		modEventBus.addListener(CrushingWheelControllerBlockEntity::registerCapabilities);
		modEventBus.addListener(CreateDataMaps::register);
		modEventBus.addListener(DepotBlockEntity::registerCapabilities);
		modEventBus.addListener(BasinBlockEntity::registerCapabilities);
		modEventBus.addListener(BlazeBurnerBlockEntity::registerCapabilities);
		modEventBus.addListener(SpoutBlockEntity::registerCapabilities);
		modEventBus.addListener(ItemDrainBlockEntity::registerCapabilities);
		modEventBus.addListener(FluidTankBlockEntity::registerCapabilities);
		modEventBus.addListener(HosePulleyBlockEntity::registerCapabilities); // F1
		modEventBus.addListener(ChuteBlockEntity::registerCapabilities);
		modEventBus.addListener(ItemVaultBlockEntity::registerCapabilities);
		modEventBus.addListener(DeployerBlockEntity::registerCapabilities);
		modEventBus.addListener(BeltBlockEntity::registerCapabilities);
		modEventBus.addListener(AllPackets::register);
		modEventBus.addListener(CreateBuiltInRegistries::register);
		AllFanProcessingTypes.REGISTER.register(modEventBus);
		modEventBus.addListener((FMLCommonSetupEvent event) -> event.enqueueWork(() -> {
			BoilerHeaters.registerDefaults();
			AllArmInteractionPointTypes.init();
			AllBlockSpoutingBehaviours.registerDefaults();
			AllMovementBehaviours.registerDefaults(); // C1a
			AllMountedDispenseItemBehaviors.registerDefaults(); // C2m
			AllInteractionBehaviours.registerDefaults(); // C1s3
			AllMountedStorageTypes.registerDefaults(); // C1s1
			AllFluids.registerFluidInteractions();
			AllFluids.registerDispenseBehaviours();
			AllOpenPipeEffectHandlers.registerDefaults();
		}));

		modContainer.registerConfig(ModConfig.Type.COMMON, AllConfigs.SPEC);

		NeoForge.EVENT_BUS.addListener(Create::onLoadWorld);
		NeoForge.EVENT_BUS.addListener((ServerTickEvent.Post event) -> ServerSpeedProvider.serverTick()); // C0
		NeoForge.EVENT_BUS.addListener(Create::onUnloadWorld);
		// C1a: Create's CommonEvents (contraption bookkeeping; the client side ticks from CreateClient)
		NeoForge.EVENT_BUS.addListener((LevelTickEvent.Post event) -> {
			if (!event.getLevel().isClientSide())
				ContraptionHandler.tick(event.getLevel());
		});
		NeoForge.EVENT_BUS.addListener((EntityJoinLevelEvent event) -> ContraptionHandler
			.addSpawnedContraptionsToCollisionList(event.getEntity(), event.getLevel()));
		NeoForge.EVENT_BUS.addListener(KineticDebugReadout::onRightClickBlock);
		NeoForge.EVENT_BUS.addListener(CasingInteractions::onRightClickBlock);
		NeoForge.EVENT_BUS.addListener(ValueSettingsInputHandler::onBlockActivated);
		NeoForge.EVENT_BUS.addListener(EventPriority.LOW, ValveHandleBlock::onBlockActivated); // M4
		NeoForge.EVENT_BUS.addListener((TagsUpdatedEvent event) -> BeltHelper.clearUprightCache());
		NeoForge.EVENT_BUS.addListener(EventPriority.HIGH, WrenchEventHandler::useOwnWrenchLogicForCreateBlocks);
		NeoForge.EVENT_BUS.addListener(ManualApplicationRecipe::manualApplicationRecipesApplyInWorld);
		NeoForge.EVENT_BUS.addListener(Create::onDatapackSync);
	}

	/**
	 * 26.1.2: recipes are server-only unless requested. Item application, deploying and
	 * sequenced assembly are needed on the client (interaction prediction, tooltips).
	 */
	private static void onDatapackSync(OnDatapackSyncEvent event) {
		RecipeFinder.invalidate();
		event.sendRecipes(AllRecipeTypes.ITEM_APPLICATION.getType(), AllRecipeTypes.DEPLOYING.getType(),
			AllRecipeTypes.SEQUENCED_ASSEMBLY.getType(), AllRecipeTypes.PRESSING.getType(),
			AllRecipeTypes.MILLING.getType(), AllRecipeTypes.SPLASHING.getType(), AllRecipeTypes.HAUNTING.getType(),
			AllRecipeTypes.FILLING.getType(), AllRecipeTypes.EMPTYING.getType(), AllRecipeTypes.CRUSHING.getType(),
			AllRecipeTypes.MIXING.getType(), AllRecipeTypes.COMPACTING.getType(),
			AllRecipeTypes.SANDPAPER_POLISHING.getType(), AllRecipeTypes.CUTTING.getType());
	}

	// Create: foundation.events.CommonEvents
	private static void onLoadWorld(LevelEvent.Load event) {
		TORQUE_PROPAGATOR.onLoadWorld(event.getLevel());
		REDSTONE_LINK_NETWORK_HANDLER.onLoadWorld(event.getLevel()); // L3
	}

	private static void onUnloadWorld(LevelEvent.Unload event) {
		TORQUE_PROPAGATOR.onUnloadWorld(event.getLevel());
		REDSTONE_LINK_NETWORK_HANDLER.onUnloadWorld(event.getLevel()); // L3
		CobbleGenOptimisation.invalidateWorld(event.getLevel());
	}

	public static Identifier asResource(String path) {
		return Identifier.fromNamespaceAndPath(ID, path);
	}

}
