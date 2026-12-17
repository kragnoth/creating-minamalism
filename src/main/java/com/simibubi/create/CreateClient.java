package com.simibubi.create;

import java.util.ArrayList;
import java.util.Map;

import com.simibubi.create.content.contraptions.ContraptionHandler;
import com.simibubi.create.content.contraptions.bearing.BearingRenderer;
import com.simibubi.create.content.contraptions.chassis.ChassisRangeDisplay;
import com.simibubi.create.content.contraptions.glue.SuperGlueRenderer;
import com.simibubi.create.content.contraptions.glue.SuperGlueSelectionHandler;
import com.simibubi.create.content.contraptions.render.ContraptionEntityRenderer;
import com.simibubi.create.content.decoration.encasing.CasingConnectivity;
import com.simibubi.create.content.decoration.girder.GirderWrenchBehavior;
import com.simibubi.create.content.equipment.goggles.GoggleOverlayRenderer;
import com.simibubi.create.content.fluids.drain.ItemDrainRenderer;
import com.simibubi.create.content.fluids.pipes.FluidPipeRenderer;
import com.simibubi.create.content.fluids.pipes.TransparentStraightPipeRenderer;
import com.simibubi.create.content.fluids.pump.PumpRenderer;
import com.simibubi.create.content.fluids.spout.SpoutRenderer;
import com.simibubi.create.content.fluids.tank.FluidTankRenderer;
import com.simibubi.create.content.kinetics.base.KineticBlockEntityRenderer;
import com.simibubi.create.content.kinetics.base.KineticRenderState;
import com.simibubi.create.content.kinetics.base.RotationIndicatorParticle;
import com.simibubi.create.content.kinetics.belt.BeltRenderer;
import com.simibubi.create.content.kinetics.belt.item.BeltConnectorHandler;
import com.simibubi.create.content.kinetics.crank.HandCrankRenderer;
import com.simibubi.create.content.kinetics.crusher.CrushingWheelBlockEntity;
import com.simibubi.create.content.kinetics.deployer.DeployerRenderer;
import com.simibubi.create.content.kinetics.drill.DrillRenderer;
import com.simibubi.create.content.kinetics.fan.AirFlowParticle;
import com.simibubi.create.content.kinetics.fan.EncasedFanRenderer;
import com.simibubi.create.content.kinetics.gauge.GaugeBlockEntity;
import com.simibubi.create.content.kinetics.gauge.GaugeRenderer;
import com.simibubi.create.content.kinetics.gearbox.GearboxRenderer;
import com.simibubi.create.content.kinetics.hydrodam.HydroDamHousingRenderer;
import com.simibubi.create.content.kinetics.mechanicalArm.ArmInteractionPointHandler;
import com.simibubi.create.content.kinetics.mechanicalArm.ArmRenderer;
import com.simibubi.create.content.kinetics.millstone.MillstoneRenderer;
import com.simibubi.create.content.kinetics.mixer.MechanicalMixerRenderer;
import com.simibubi.create.content.kinetics.motor.CreativeMotorRenderer;
import com.simibubi.create.content.kinetics.press.MechanicalPressRenderer;
import com.simibubi.create.content.kinetics.saw.SawRenderer;
import com.simibubi.create.content.kinetics.simpleRelays.SimpleKineticBlockEntity;
import com.simibubi.create.content.kinetics.simpleRelays.SimpleKineticBlockEntityRenderer;
import com.simibubi.create.content.kinetics.simpleRelays.encased.EncasedCogRenderer;
import com.simibubi.create.content.kinetics.simpleRelays.encased.EncasedShaftRenderer;
import com.simibubi.create.content.kinetics.speedController.SpeedControllerRenderer;
import com.simibubi.create.content.kinetics.steamEngine.PoweredShaftBlockEntity;
import com.simibubi.create.content.kinetics.steamEngine.SteamEngineRenderer;
import com.simibubi.create.content.kinetics.steamEngine.SteamJetParticle;
import com.simibubi.create.content.kinetics.transmission.SplitShaftRenderer;
import com.simibubi.create.content.kinetics.waterwheel.LargeWaterWheelBlockEntity;
import com.simibubi.create.content.kinetics.waterwheel.WaterWheelBlockEntity;
import com.simibubi.create.content.kinetics.waterwheel.WaterWheelRenderer;
import com.simibubi.create.content.logistics.chute.ChuteRenderer;
import com.simibubi.create.content.logistics.depot.DepotRenderer;
import com.simibubi.create.content.logistics.filter.AttributeFilterScreen;
import com.simibubi.create.content.logistics.filter.FilterScreen;
import com.simibubi.create.content.logistics.funnel.FunnelRenderer;
import com.simibubi.create.content.processing.basin.BasinRenderer;
import com.simibubi.create.content.processing.burner.BlazeBurnerRenderer;
import com.simibubi.create.content.processing.sequenced.SequencedAssemblyRecipe;
import com.simibubi.create.content.processing.sequenced.SequencedAssemblyRecipe.SequencedAssembly;
import com.simibubi.create.foundation.block.connected.CTSpriteShifter;
import com.simibubi.create.foundation.blockEntity.behaviour.ValueSettingsClient;
import com.simibubi.create.foundation.blockEntity.behaviour.ValueSettingsInputHandler;
import com.simibubi.create.foundation.blockEntity.behaviour.filtering.FilteringRenderer;
import com.simibubi.create.foundation.blockEntity.behaviour.scrollValue.ScrollValueRenderer;
import com.simibubi.create.foundation.item.ItemDescription;
import com.simibubi.create.foundation.item.TooltipModifier;
import com.simibubi.create.foundation.lib.animation.AnimationTickHolder;
import com.simibubi.create.foundation.lib.lang.FontHelper;
import com.simibubi.create.foundation.lib.outliner.Outliner;
import com.simibubi.create.foundation.lib.render.CachedBuffers;
import com.simibubi.create.foundation.lib.render.SpriteShifter;
import com.simibubi.create.foundation.model.TiledBlock;
import com.simibubi.create.foundation.model.TiledBlockStateModel;
import com.simibubi.create.foundation.placement.PlacementClient;
import com.simibubi.create.foundation.recipe.CreateRecipeAccess;
import com.simibubi.create.foundation.utility.ServerSpeedProvider;
import com.simibubi.create.infrastructure.config.CClient;

import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.block.FluidModel;
import net.minecraft.client.renderer.block.dispatch.BlockStateModel;
import net.minecraft.client.resources.model.sprite.Material;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.crafting.RecipeHolder;
import net.minecraft.world.level.block.state.BlockState;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.ModContainer;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.fml.common.Mod;
import net.neoforged.fml.config.ModConfig;
import net.neoforged.fml.event.lifecycle.FMLClientSetupEvent;
import net.neoforged.neoforge.client.event.ClientPlayerNetworkEvent;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import net.neoforged.neoforge.client.event.EntityRenderersEvent;
import net.neoforged.neoforge.client.event.InputEvent;
import net.neoforged.neoforge.client.event.ModelEvent;
import net.neoforged.neoforge.client.event.RecipesReceivedEvent;
import net.neoforged.neoforge.client.event.RegisterFluidModelsEvent;
import net.neoforged.neoforge.client.event.RegisterGuiLayersEvent;
import net.neoforged.neoforge.client.event.RegisterMenuScreensEvent;
import net.neoforged.neoforge.client.event.RegisterParticleProvidersEvent;
import net.neoforged.neoforge.client.event.SubmitCustomGeometryEvent;
import net.neoforged.neoforge.client.gui.VanillaGuiLayers;
import net.neoforged.neoforge.event.entity.player.ItemTooltipEvent;

import com.simibubi.create.content.contraptions.render.actor.AllMovementRenders;
import com.simibubi.create.content.equipment.armor.BacktankRenderer;
import com.simibubi.create.content.contraptions.piston.MechanicalPistonRenderer;
import com.simibubi.create.content.contraptions.pulley.PulleyRenderer;
import com.simibubi.create.content.fluids.hosePulley.HosePulleyRenderer;
import com.simibubi.create.content.decoration.slidingDoor.SlidingDoorRenderer;
@Mod(value = Create.ID, dist = Dist.CLIENT)
@EventBusSubscriber(modid = Create.ID, value = Dist.CLIENT)
public class CreateClient {

	/** Create's CreateClient.GLUE_HANDLER: super glue area selection (C1p). */
	public static final SuperGlueSelectionHandler GLUE_HANDLER = new SuperGlueSelectionHandler();

	/** Create's casing connectivity table (filled by {@link AllCTBehaviours}). */
	public static final CasingConnectivity CASING_CONNECTIVITY = new CasingConnectivity();

	public CreateClient(ModContainer modContainer) {
		modContainer.registerConfig(ModConfig.Type.CLIENT, CClient.SPEC);
		ValueSettingsInputHandler.clientHooks = ValueSettingsClient.INSTANCE;
	}

	/**
	 * Create's registrate tooltip factory ({@code Create.REGISTRATE.setTooltipModifierFactory}): every Create item gets
	 * its hold-Shift description from the {@code .tooltip.*} lang keys. Port change: {@code KineticStats} (stress /
	 * speed lines on kinetic block items) is not ported yet.
	 */
	@SubscribeEvent
	static void onClientSetup(FMLClientSetupEvent event) {
		event.enqueueWork(() -> {
			AllMovementRenders.registerDefaults(); // R1a: saw / drill moving parts on contraptions
			for (Item item : BuiltInRegistries.ITEM) {
				if (Create.ID.equals(BuiltInRegistries.ITEM.getKey(item)
					.getNamespace()) && TooltipModifier.REGISTRY.get(item) == null)
					TooltipModifier.REGISTRY.register(item,
						new ItemDescription.Modifier(item, FontHelper.Palette.STANDARD_CREATE));
			}
		});
	}

	/** 26.1.2: fluid textures are a FluidModel per fluid (Create's TintedFluidType still / flow textures). */
	@SubscribeEvent
	static void registerFluidModels(RegisterFluidModelsEvent event) {
		for (AllFluids.Placeable fluid : new AllFluids.Placeable[] { AllFluids.HONEY, AllFluids.CHOCOLATE })
			event.register(new FluidModel.Unbaked(new Material(Create.asResource("fluid/" + fluid.name + "_still")),
				new Material(Create.asResource("fluid/" + fluid.name + "_flow")), null, null), fluid.source,
				fluid.flowing);
	}

	/** Create binds screens through Registrate's MenuEntry; here through RegisterMenuScreensEvent. */
	@SubscribeEvent
	static void registerMenuScreens(RegisterMenuScreensEvent event) {
		event.register(AllMenuTypes.FILTER.get(), FilterScreen::new);
		event.register(AllMenuTypes.ATTRIBUTE_FILTER.get(), AttributeFilterScreen::new);
	}

	@SubscribeEvent
	static void registerParticles(RegisterParticleProvidersEvent event) {
		event.registerSpriteSet(AllParticleTypes.ROTATION_INDICATOR.get(), RotationIndicatorParticle.Factory::new);
		event.registerSpriteSet(AllParticleTypes.AIR_FLOW.get(), AirFlowParticle.Factory::new);
		event.registerSpriteSet(AllParticleTypes.STEAM_JET.get(), SteamJetParticle.Factory::new);
	}

	@SubscribeEvent
	static void registerGuiLayers(RegisterGuiLayersEvent event) {
		event.registerAbove(VanillaGuiLayers.CROSSHAIR, Create.asResource("goggle_info"),
			GoggleOverlayRenderer::renderOverlay);
		event.registerAbove(VanillaGuiLayers.CROSSHAIR, Create.asResource("placement_indicator"),
			PlacementClient::renderIndicator);
		event.registerAbove(VanillaGuiLayers.CROSSHAIR, Create.asResource("value_settings"),
			ValueSettingsClient.INSTANCE::render);
	}

	@SubscribeEvent
	static void onClientTick(ClientTickEvent.Post event) {
		GirderWrenchBehavior.tick();
		// C1p: Create runs these only in a world (ClientEvents checks isGameActive): no player on the title screen
		Minecraft mc = Minecraft.getInstance();
		if (mc.level != null && mc.player != null) {
			if (!mc.isPaused())
				ContraptionHandler.tick(mc.level); // C1a: Create's ClientEvents
			GLUE_HANDLER.tick();
			ChassisRangeDisplay.tick();
		}
		AnimationTickHolder.tick(Minecraft.getInstance());
		ServerSpeedProvider.clientTick(); // C0
		Outliner.getInstance().tickOutlines();
		PlacementClient.tick();
		ArmInteractionPointHandler.tick();
		BeltConnectorHandler.tick();
		ValueSettingsClient.INSTANCE.tick();
		ScrollValueRenderer.tick();
		FilteringRenderer.tick();
	}

	@SubscribeEvent
	static void onLoggingOut(ClientPlayerNetworkEvent.LoggingOut event) {
		AnimationTickHolder.reset();
	}

	@SubscribeEvent
	static void onSubmitCustomGeometry(SubmitCustomGeometryEvent event) {
		PlacementClient.submitGhost(event);
		Outliner.getInstance().submit(event);
		ScrollValueRenderer.submit(event);
		FilteringRenderer.submit(event);
	}

	/** Create's InputEvents.onClickInput (the super glue part): use / attack while holding glue. */
	@SubscribeEvent
	static void onClickInput(InputEvent.InteractionKeyMappingTriggered event) {
		Minecraft mc = Minecraft.getInstance();
		if (mc.screen != null)
			return;
		KeyMapping key = event.getKeyMapping();
		if (key == mc.options.keyUse || key == mc.options.keyAttack) {
			if (GLUE_HANDLER.onMouseInput(key == mc.options.keyAttack))
				event.setCanceled(true);
		}
	}

	@SubscribeEvent
	static void registerRenderers(EntityRenderersEvent.RegisterRenderers event) {
		event.registerEntityRenderer(AllEntityTypes.SUPER_GLUE.get(), SuperGlueRenderer::new); // C1p
		event.registerEntityRenderer(AllEntityTypes.CONTROLLED_CONTRAPTION.get(), ContraptionEntityRenderer::new); // C1a
		event.registerBlockEntityRenderer(AllBlockEntityTypes.SIMPLE_KINETIC.get(), SimpleKineticBlockEntityRenderer::new);
		event.registerBlockEntityRenderer(AllBlockEntityTypes.MOTOR.get(), CreativeMotorRenderer::new);
		event.registerBlockEntityRenderer(AllBlockEntityTypes.MECHANICAL_ARM.get(), ArmRenderer::new);
		event.registerBlockEntityRenderer(AllBlockEntityTypes.BACKTANK.get(), BacktankRenderer::new); // E1
		event.registerBlockEntityRenderer(AllBlockEntityTypes.ENCASED_SHAFT.get(), EncasedShaftRenderer::new);
		event.registerBlockEntityRenderer(AllBlockEntityTypes.ADJUSTABLE_CHAIN_GEARSHIFT.get(), EncasedShaftRenderer::new);
		event.<SimpleKineticBlockEntity, KineticRenderState>registerBlockEntityRenderer(
			AllBlockEntityTypes.ENCASED_COGWHEEL.get(), EncasedCogRenderer::small);
		event.<SimpleKineticBlockEntity, KineticRenderState>registerBlockEntityRenderer(
			AllBlockEntityTypes.ENCASED_LARGE_COGWHEEL.get(), EncasedCogRenderer::large);
		event.registerBlockEntityRenderer(AllBlockEntityTypes.MILLSTONE.get(), MillstoneRenderer::new);
		event.<CrushingWheelBlockEntity, KineticRenderState>registerBlockEntityRenderer(
			AllBlockEntityTypes.CRUSHING_WHEEL.get(), KineticBlockEntityRenderer::new);
		event.registerBlockEntityRenderer(AllBlockEntityTypes.ENCASED_FAN.get(), EncasedFanRenderer::new);
		event.<GaugeBlockEntity, KineticRenderState>registerBlockEntityRenderer(AllBlockEntityTypes.SPEEDOMETER.get(),
			GaugeRenderer::speed);
		event.<GaugeBlockEntity, KineticRenderState>registerBlockEntityRenderer(AllBlockEntityTypes.STRESSOMETER.get(),
			GaugeRenderer::stress);
		event.registerBlockEntityRenderer(AllBlockEntityTypes.HYDRO_DAM_HOUSING.get(), HydroDamHousingRenderer::new);
		event.registerBlockEntityRenderer(AllBlockEntityTypes.GEARBOX.get(), GearboxRenderer::new);
		event.registerBlockEntityRenderer(AllBlockEntityTypes.GEARSHIFT.get(), SplitShaftRenderer::new);
		event.registerBlockEntityRenderer(AllBlockEntityTypes.CLUTCH.get(), SplitShaftRenderer::new);
		event.registerBlockEntityRenderer(AllBlockEntityTypes.BELT.get(), BeltRenderer::new);
		event.registerBlockEntityRenderer(AllBlockEntityTypes.BASIN.get(), BasinRenderer::new);
		event.registerBlockEntityRenderer(AllBlockEntityTypes.DEPOT.get(), DepotRenderer::new);
		event.registerBlockEntityRenderer(AllBlockEntityTypes.MECHANICAL_PRESS.get(), MechanicalPressRenderer::new);
		event.registerBlockEntityRenderer(AllBlockEntityTypes.DEPLOYER.get(), DeployerRenderer::new);
		event.registerBlockEntityRenderer(AllBlockEntityTypes.SAW.get(), SawRenderer::new); // M2
		event.registerBlockEntityRenderer(AllBlockEntityTypes.MECHANICAL_MIXER.get(), MechanicalMixerRenderer::new);
		event.registerBlockEntityRenderer(AllBlockEntityTypes.HEATER.get(), BlazeBurnerRenderer::new);
		event.registerBlockEntityRenderer(AllBlockEntityTypes.SPOUT.get(), SpoutRenderer::new);
		event.registerBlockEntityRenderer(AllBlockEntityTypes.SLIDING_DOOR.get(), SlidingDoorRenderer::new); // D8
		event.registerBlockEntityRenderer(AllBlockEntityTypes.ITEM_DRAIN.get(), ItemDrainRenderer::new);
		event.registerBlockEntityRenderer(AllBlockEntityTypes.FLUID_PIPE.get(), FluidPipeRenderer::new);
		event.registerBlockEntityRenderer(AllBlockEntityTypes.ENCASED_FLUID_PIPE.get(), FluidPipeRenderer::new);
		event.registerBlockEntityRenderer(AllBlockEntityTypes.GLASS_FLUID_PIPE.get(),
			TransparentStraightPipeRenderer::new);
		event.registerBlockEntityRenderer(AllBlockEntityTypes.MECHANICAL_PUMP.get(), PumpRenderer::new);
		event.registerBlockEntityRenderer(AllBlockEntityTypes.HOSE_PULLEY.get(), HosePulleyRenderer::new); // F1
		event.registerBlockEntityRenderer(AllBlockEntityTypes.FLUID_TANK.get(), FluidTankRenderer::new);
		event.registerBlockEntityRenderer(AllBlockEntityTypes.FUNNEL.get(), FunnelRenderer::new);
		event.registerBlockEntityRenderer(AllBlockEntityTypes.CHUTE.get(), ChuteRenderer::new);
		event.<WaterWheelBlockEntity, KineticRenderState>registerBlockEntityRenderer(
			AllBlockEntityTypes.WATER_WHEEL.get(), WaterWheelRenderer::standard);
		event.<LargeWaterWheelBlockEntity, KineticRenderState>registerBlockEntityRenderer(
			AllBlockEntityTypes.LARGE_WATER_WHEEL.get(), WaterWheelRenderer::large);
		event.registerBlockEntityRenderer(AllBlockEntityTypes.STEAM_ENGINE.get(), SteamEngineRenderer::new);
		event.registerBlockEntityRenderer(AllBlockEntityTypes.DRILL.get(), DrillRenderer::new); // drill

		event.registerBlockEntityRenderer(AllBlockEntityTypes.HAND_CRANK.get(), HandCrankRenderer::new); // M4
		event.registerBlockEntityRenderer(AllBlockEntityTypes.ROTATION_SPEED_CONTROLLER.get(), SpeedControllerRenderer::new); // M4
		event.registerBlockEntityRenderer(AllBlockEntityTypes.SEQUENCED_GEARSHIFT.get(), SplitShaftRenderer::new); // M4
		event.registerBlockEntityRenderer(AllBlockEntityTypes.VALVE_HANDLE.get(), HandCrankRenderer::new); // M4
		event.registerBlockEntityRenderer(AllBlockEntityTypes.MECHANICAL_BEARING.get(), BearingRenderer::new); // C1a
		event.registerBlockEntityRenderer(AllBlockEntityTypes.WINDMILL_BEARING.get(), BearingRenderer::new); // C1a
		event.registerBlockEntityRenderer(AllBlockEntityTypes.MECHANICAL_PISTON.get(), MechanicalPistonRenderer::new); // C3
		event.registerBlockEntityRenderer(AllBlockEntityTypes.ROPE_PULLEY.get(), PulleyRenderer::new); // C4
		event.<PoweredShaftBlockEntity, KineticRenderState>registerBlockEntityRenderer(
			AllBlockEntityTypes.POWERED_SHAFT.get(), KineticBlockEntityRenderer::new);
	}

	@SubscribeEvent
	static void onRecipesReceived(RecipesReceivedEvent event) {
		CreateRecipeAccess.setClientRecipes(event.getRecipeMap());
	}

	@SubscribeEvent
	static void onTooltip(ItemTooltipEvent event) {
		// as Create's ClientEvents.addToItemTooltip: registered item descriptions (addons' hold-Shift summaries)
		TooltipModifier modifier = TooltipModifier.REGISTRY.get(event.getItemStack()
			.getItem());
		if (modifier != null && modifier != TooltipModifier.EMPTY)
			modifier.modify(event);

		SequencedAssembly assembly = event.getItemStack()
			.get(AllDataComponents.SEQUENCED_ASSEMBLY.get());
		if (assembly == null)
			return;
		RecipeHolder<?> holder = CreateRecipeAccess.clientByKey(assembly.id());
		if (holder != null && holder.value() instanceof SequencedAssemblyRecipe recipe)
			recipe.appendTooltip(event.getItemStack(), event.getToolTip());
	}

	/** Spread 128 px concrete sheets over the world grid (see TiledBlockStateModel). */
	@SubscribeEvent
	static void wrapTiledModels(ModelEvent.ModifyBakingResult event) {
		Map<BlockState, BlockStateModel> models = event.getBakingResult()
			.blockStateModels();
		for (BlockState state : new ArrayList<>(models.keySet())) {
			BlockStateModel model = models.get(state);
			if (state.getBlock() instanceof TiledBlock && !(model instanceof TiledBlockStateModel))
				models.put(state, new TiledBlockStateModel(model));
		}
	}

	/** Connected textures: wraps the blocks listed in {@link AllCTBehaviours} (see CTBlockStateModel). */
	@SubscribeEvent
	static void wrapConnectedTextureModels(ModelEvent.ModifyBakingResult event) {
		AllCTBehaviours.wrapModels(event.getBakingResult()
			.blockStateModels());
	}

	@SubscribeEvent
	static void onModelsBaked(ModelEvent.BakingCompleted event) {
		CachedBuffers.invalidate();
		SpriteShifter.invalidateAll();
		CTSpriteShifter.invalidateAll();
	}

	@SubscribeEvent
	static void registerStandaloneModels(ModelEvent.RegisterStandalone event) {
		AllPartialModels.register(event);
	}

}
