package com.simibubi.create;

import java.util.ArrayList;
import java.util.List;

import org.jspecify.annotations.Nullable;

import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.block.dispatch.BlockStateModelPart;
import net.minecraft.resources.Identifier;
import net.neoforged.neoforge.client.event.ModelEvent;
import net.neoforged.neoforge.client.model.standalone.SimpleUnbakedStandaloneModel;
import net.neoforged.neoforge.client.model.standalone.StandaloneModelKey;

/**
 * Port of Create's AllPartialModels (Flywheel PartialModel) onto NeoForge standalone
 * models. Each partial is baked as a single {@link BlockStateModelPart} and looked up
 * from the ModelManager at render time.
 */
public class AllPartialModels {

	private static final List<Partial> ALL = new ArrayList<>();

	public static final Partial SHAFT_HALF = block("shaft_half");

	private static Partial block(String path) {
		Partial partial = new Partial(Create.asResource("block/" + path));
		ALL.add(partial);
		return partial;
	}

	public static void register(ModelEvent.RegisterStandalone event) {
		for (Partial partial : ALL)
			event.register(partial.key, SimpleUnbakedStandaloneModel.simpleModelWrapper(partial.modelId));
	}

	public static final class Partial {
		public final Identifier modelId;
		private final StandaloneModelKey<BlockStateModelPart> key;

		private Partial(Identifier modelId) {
			this.modelId = modelId;
			this.key = new StandaloneModelKey<>(modelId::toString);
		}

		public @Nullable BlockStateModelPart get() {
			return Minecraft.getInstance()
				.getModelManager()
				.getStandaloneModel(key);
		}
	}

}
