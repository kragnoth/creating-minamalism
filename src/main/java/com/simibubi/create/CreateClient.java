package com.simibubi.create;

import com.simibubi.create.content.kinetics.base.KineticBlockEntityRenderer;
import com.simibubi.create.content.kinetics.base.KineticRenderState;
import com.simibubi.create.content.kinetics.gearbox.GearboxRenderer;
import com.simibubi.create.content.kinetics.motor.CreativeMotorRenderer;
import com.simibubi.create.content.kinetics.simpleRelays.SimpleKineticBlockEntity;

import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.fml.common.Mod;
import net.neoforged.neoforge.client.event.EntityRenderersEvent;
import net.neoforged.neoforge.client.event.ModelEvent;

@Mod(value = Create.ID, dist = Dist.CLIENT)
@EventBusSubscriber(modid = Create.ID, value = Dist.CLIENT)
public class CreateClient {

	@SubscribeEvent
	static void registerRenderers(EntityRenderersEvent.RegisterRenderers event) {
		event.<SimpleKineticBlockEntity, KineticRenderState>registerBlockEntityRenderer(AllBlockEntityTypes.SIMPLE_KINETIC.get(),
			KineticBlockEntityRenderer::new);
		event.registerBlockEntityRenderer(AllBlockEntityTypes.MOTOR.get(), CreativeMotorRenderer::new);
		event.registerBlockEntityRenderer(AllBlockEntityTypes.GEARBOX.get(), GearboxRenderer::new);
	}

	@SubscribeEvent
	static void registerStandaloneModels(ModelEvent.RegisterStandalone event) {
		AllPartialModels.register(event);
	}

}
