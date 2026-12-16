package com.simibubi.create;

import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.item.enchantment.Enchantment;

/**
 * Create's enchantment keys. Enchantments are data-driven ({@code data/create/enchantment/*.json}); Create generates
 * them with a bootstrap, the port ships the generated JSON. Only Capacity (backtanks) is ported; Potato Recovery
 * comes with the potato cannon.
 */
public class AllEnchantments {
	public static final ResourceKey<Enchantment> CAPACITY = key("capacity");

	private static ResourceKey<Enchantment> key(String name) {
		return ResourceKey.create(Registries.ENCHANTMENT, Create.asResource(name));
	}
}
