package com.simibubi.create;

import java.util.function.Supplier;

import com.simibubi.create.content.contraptions.ControlledContraptionEntity;
import com.simibubi.create.content.contraptions.glue.SuperGlueEntity;

import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MobCategory;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.registries.DeferredRegister;

/**
 * The parts of Create's AllEntityTypes ported so far. Ids and settings match Create's (tracking range, update
 * interval, velocity updates, fire immunity). Renderers are bound in {@code CreateClient}.
 */
public class AllEntityTypes {

	public static final DeferredRegister.Entities ENTITY_TYPES = DeferredRegister.createEntities(Create.ID);

	public static final Supplier<EntityType<SuperGlueEntity>> SUPER_GLUE =
		ENTITY_TYPES.registerEntityType("super_glue", SuperGlueEntity::new, MobCategory.MISC, b -> b
			.clientTrackingRange(10)
			.updateInterval(Integer.MAX_VALUE)
			.setShouldReceiveVelocityUpdates(false)
			.fireImmune());

	/** Create: "stationary_contraption" (range 20, update interval 40, no velocity updates, fire immune, 1x1). */
	public static final Supplier<EntityType<ControlledContraptionEntity>> CONTROLLED_CONTRAPTION =
		ENTITY_TYPES.registerEntityType("stationary_contraption", ControlledContraptionEntity::new, MobCategory.MISC,
			b -> b.clientTrackingRange(20)
				.updateInterval(40)
				.setShouldReceiveVelocityUpdates(false)
				.fireImmune()
				.sized(1, 1));

	public static void register(IEventBus modEventBus) {
		ENTITY_TYPES.register(modEventBus);
	}

}
