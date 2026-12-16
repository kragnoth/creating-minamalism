package com.simibubi.create.content.equipment.armor;

import com.google.common.reflect.TypeToken;
import com.simibubi.create.Create;

import net.minecraft.client.Camera;
import net.minecraft.client.DeltaTracker;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.renderer.entity.LivingEntityRenderer;
import net.minecraft.client.renderer.entity.state.LivingEntityRenderState;
import net.minecraft.client.renderer.fog.FogData;
import net.minecraft.tags.FluidTags;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.material.FogType;

import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.RegisterGuiLayersEvent;
import net.neoforged.neoforge.client.event.RenderBlockScreenEffectEvent;
import net.neoforged.neoforge.client.event.ViewportEvent;
import net.neoforged.neoforge.client.gui.VanillaGuiLayers;
import net.neoforged.neoforge.client.renderstate.RegisterRenderStateModifiersEvent;

/**
 * Port addition (not in Create): visuals for the full netherite diving set
 * ({@link NetheriteDivingHandler#wearsFullSet}).
 * <ul>
 * <li>No burning overlay on screen and no flames drawn on the wearer, since the set makes them fire immune.</li>
 * <li>With the camera in lava the lava fog is pushed far out, so the player can see the area around them. A soft
 * red fog colour and a light red screen wash show that they are in lava.</li>
 * </ul>
 * Client only; nothing here changes gameplay.
 */
@EventBusSubscriber(modid = Create.ID, value = Dist.CLIENT)
public final class NetheriteDivingClient {

	/** Visible range in lava (blocks), capped by the render distance. */
	private static final float LAVA_VIEW = 48f;
	/** Fog colour in lava (soft dark red instead of vanilla's opaque orange). */
	private static final float FOG_R = .42f, FOG_G = .10f, FOG_B = .06f;
	/** Screen wash in lava, ARGB. */
	private static final int WASH = 0x30FF3A1A;

	private static boolean protectedInLava(Camera camera) {
		Entity e = camera.entity();
		return e instanceof LivingEntity living && !living.isSpectator() && living.isEyeInFluid(FluidTags.LAVA)
			&& NetheriteDivingHandler.wearsFullSet(living);
	}

	// ---- no fire on screen or on the wearer

	@SubscribeEvent
	public static void hideFireOverlay(RenderBlockScreenEffectEvent event) {
		if (event.getOverlayType() == RenderBlockScreenEffectEvent.OverlayType.FIRE
			&& NetheriteDivingHandler.wearsFullSet(event.getPlayer()))
			event.setCanceled(true);
	}

	@SubscribeEvent
	public static void registerRenderStateModifiers(RegisterRenderStateModifiersEvent event) {
		event.registerEntityModifier(new TypeToken<LivingEntityRenderer<LivingEntity, LivingEntityRenderState, ?>>() {},
			(entity, state) -> {
				if (state.displayFireAnimation && NetheriteDivingHandler.wearsFullSet(entity))
					state.displayFireAnimation = false;
			});
	}

	// ---- see-through lava with a red tint

	@SubscribeEvent
	public static void lavaFog(ViewportEvent.RenderFog event) {
		if (event.getType() != FogType.LAVA || !protectedInLava(event.getCamera()))
			return;
		float view = Math.min(LAVA_VIEW, Minecraft.getInstance().options.getEffectiveRenderDistance() * 16f);
		FogData fog = event.getFogData();
		fog.environmentalStart = 0;
		fog.environmentalEnd = view;
		fog.skyEnd = view;
		fog.cloudEnd = view;
	}

	@SubscribeEvent
	public static void lavaFogColor(ViewportEvent.ComputeFogColor event) {
		if (!protectedInLava(event.getCamera()))
			return;
		event.setRed(FOG_R);
		event.setGreen(FOG_G);
		event.setBlue(FOG_B);
	}

	@SubscribeEvent
	public static void registerWash(RegisterGuiLayersEvent event) {
		event.registerBelow(VanillaGuiLayers.CAMERA_OVERLAYS, Create.asResource("netherite_lava_wash"),
			NetheriteDivingClient::renderWash);
	}

	private static void renderWash(GuiGraphicsExtractor g, DeltaTracker deltaTracker) {
		Minecraft mc = Minecraft.getInstance();
		if (mc.options.hideGui || !protectedInLava(mc.gameRenderer.getMainCamera()))
			return;
		g.fill(0, 0, g.guiWidth(), g.guiHeight(), WASH);
	}
}
