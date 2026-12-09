package com.simibubi.create;

import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.Rarity;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.registries.DeferredItem;
import net.neoforged.neoforge.registries.DeferredRegister;

/**
 * Item registry (block items included - Create registers those through Registrate).
 */
public class AllItems {

	public static final DeferredRegister.Items ITEMS = DeferredRegister.createItems(Create.ID);

	public static final DeferredItem<Item> ANDESITE_ALLOY = ITEMS.registerSimpleItem("andesite_alloy");

	public static final DeferredItem<BlockItem> SHAFT = ITEMS.registerSimpleBlockItem(AllBlocks.SHAFT);
	public static final DeferredItem<BlockItem> COGWHEEL = ITEMS.registerSimpleBlockItem(AllBlocks.COGWHEEL);
	public static final DeferredItem<BlockItem> LARGE_COGWHEEL = ITEMS.registerSimpleBlockItem(AllBlocks.LARGE_COGWHEEL);
	public static final DeferredItem<BlockItem> GEARBOX = ITEMS.registerSimpleBlockItem(AllBlocks.GEARBOX);
	public static final DeferredItem<BlockItem> CREATIVE_MOTOR =
		ITEMS.registerSimpleBlockItem(AllBlocks.CREATIVE_MOTOR, p -> p.rarity(Rarity.EPIC));

	public static void register(IEventBus modEventBus) {
		ITEMS.register(modEventBus);
	}

}
