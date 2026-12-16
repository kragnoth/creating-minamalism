package com.simibubi.create.content.equipment.armor;

import org.lwjgl.glfw.GLFW;

import com.mojang.blaze3d.platform.InputConstants;
import com.simibubi.create.Create;

import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import net.neoforged.neoforge.client.event.RegisterKeyMappingsEvent;
import net.neoforged.neoforge.client.network.ClientPacketDistributor;
import net.neoforged.neoforge.client.settings.KeyConflictContext;

/** Port addition: the "Toggle diving boot weights" key (Controls > Movement, default B). */
@EventBusSubscriber(modid = Create.ID, value = Dist.CLIENT)
public final class DivingBootsKeyClient {
	public static final KeyMapping TOGGLE_BOOTS = new KeyMapping("key.create.toggle_diving_boots",
		KeyConflictContext.IN_GAME, InputConstants.Type.KEYSYM, GLFW.GLFW_KEY_B, KeyMapping.Category.MOVEMENT);

	@SubscribeEvent
	public static void register(RegisterKeyMappingsEvent event) {
		event.register(TOGGLE_BOOTS);
	}

	@SubscribeEvent
	public static void onClientTick(ClientTickEvent.Post event) {
		Minecraft mc = Minecraft.getInstance();
		while (TOGGLE_BOOTS.consumeClick()) {
			if (mc.player != null && DivingBootsItem.isWornBy(mc.player))
				ClientPacketDistributor.sendToServer(ToggleDivingBootsPacket.INSTANCE);
		}
	}
}
