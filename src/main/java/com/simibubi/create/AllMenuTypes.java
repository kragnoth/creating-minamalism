package com.simibubi.create;

import java.util.function.Supplier;

import com.simibubi.create.content.logistics.filter.AttributeFilterMenu;
import com.simibubi.create.content.logistics.filter.FilterMenu;

import net.minecraft.core.registries.Registries;
import net.minecraft.world.inventory.MenuType;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.common.extensions.IMenuTypeExtension;
import net.neoforged.neoforge.registries.DeferredRegister;

/**
 * The parts of Create's AllMenuTypes ported so far. Ids match Create's. Screens are bound client-side in
 * {@code CreateClient} (RegisterMenuScreensEvent) instead of through Registrate.
 */
public class AllMenuTypes {

	public static final DeferredRegister<MenuType<?>> MENU_TYPES =
		DeferredRegister.create(Registries.MENU, Create.ID);

	public static final Supplier<MenuType<FilterMenu>> FILTER = MENU_TYPES.register("filter",
		() -> IMenuTypeExtension.create((id, inv, buf) -> new FilterMenu(AllMenuTypes.FILTER.get(), id, inv, buf)));

	public static final Supplier<MenuType<AttributeFilterMenu>> ATTRIBUTE_FILTER = MENU_TYPES.register(
		"attribute_filter", () -> IMenuTypeExtension.create(
			(id, inv, buf) -> new AttributeFilterMenu(AllMenuTypes.ATTRIBUTE_FILTER.get(), id, inv, buf)));

	public static void register(IEventBus modEventBus) {
		MENU_TYPES.register(modEventBus);
	}

}
