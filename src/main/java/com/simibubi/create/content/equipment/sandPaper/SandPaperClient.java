package com.simibubi.create.content.equipment.sandPaper;

import com.simibubi.create.Create;

import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.RegisterItemModelsEvent;

/** Registers the {@code create:sand_paper} item model type (see {@link SandPaperItemModel}). */
@EventBusSubscriber(modid = Create.ID, value = Dist.CLIENT)
public class SandPaperClient {

	@SubscribeEvent
	static void registerItemModels(RegisterItemModelsEvent event) {
		event.register(Create.asResource("sand_paper"), SandPaperItemModel.Unbaked.MAP_CODEC);
	}

}
