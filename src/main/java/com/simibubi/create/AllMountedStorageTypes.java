package com.simibubi.create;

import java.util.function.Supplier;

import com.simibubi.create.AllTags.AllBlockTags;
import com.simibubi.create.api.contraption.storage.fluid.MountedFluidStorageType;
import com.simibubi.create.api.contraption.storage.item.MountedItemStorageType;
import com.simibubi.create.api.contraption.storage.item.chest.ChestMountedStorageType;
import com.simibubi.create.api.contraption.storage.item.simple.SimpleMountedStorageType;
import com.simibubi.create.api.registry.CreateRegistries;
import com.simibubi.create.api.registry.SimpleRegistry;
import com.simibubi.create.impl.contraption.storage.FallbackMountedStorageType;

import net.minecraft.world.level.block.Block;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;

import com.simibubi.create.content.logistics.vault.ItemVaultMountedStorageType;
import com.simibubi.create.impl.contraption.storage.SnapshotMountedStorageType;
import com.simibubi.create.content.logistics.depot.storage.DepotMountedStorageType;
import com.simibubi.create.content.fluids.tank.storage.FluidTankMountedStorageType;
import com.simibubi.create.content.contraptions.behaviour.dispenser.storage.DispenserMountedStorageType;
import net.minecraft.world.level.block.Blocks;
/**
 * Port of Create's AllMountedStorageTypes: the mounted storage types ported so far (C1s1: simple, chest, fallback).
 * Create registers these through Registrate ({@code REGISTRATE.mountedItemStorage(...)}); here they are plain
 * {@link DeferredRegister} entries on {@link CreateRegistries#MOUNTED_ITEM_STORAGE_TYPE} /
 * {@link CreateRegistries#MOUNTED_FLUID_STORAGE_TYPE}, and the block associations are made in
 * {@link #registerDefaults()} (common setup). Types for blocks not ported yet (toolbox, creative crate / tank, depot,
 * dispenser, fluid tank) come with those blocks; the vault type comes with C2v. Other mods register their own types
 * with a DeferredRegister on the same registry keys and associate blocks through
 * {@link MountedItemStorageType#REGISTRY} / {@link MountedFluidStorageType#REGISTRY}.
 */
public class AllMountedStorageTypes {
	public static final DeferredRegister<MountedItemStorageType<?>> ITEM_REGISTER =
		DeferredRegister.create(CreateRegistries.MOUNTED_ITEM_STORAGE_TYPE, Create.ID);
	public static final DeferredRegister<MountedFluidStorageType<?>> FLUID_REGISTER =
		DeferredRegister.create(CreateRegistries.MOUNTED_FLUID_STORAGE_TYPE, Create.ID);

	// fallback is special: its provider is registered with the registry itself, so it is always queried last
	public static final DeferredHolder<MountedItemStorageType<?>, FallbackMountedStorageType> FALLBACK =
		simpleItem("fallback", FallbackMountedStorageType::new);

	// these are for external blocks, associations by block tag are made in registerDefaults()
	public static final DeferredHolder<MountedItemStorageType<?>, SimpleMountedStorageType.Impl> SIMPLE =
		simpleItem("simple", SimpleMountedStorageType.Impl::new);
	public static final DeferredHolder<MountedItemStorageType<?>, ChestMountedStorageType> CHEST =
		simpleItem("chest", ChestMountedStorageType::new);
	public static final DeferredHolder<MountedFluidStorageType<?>, FluidTankMountedStorageType> FLUID_TANK = // C2t
		simpleFluid("fluid_tank", FluidTankMountedStorageType::new);
	public static final DeferredHolder<MountedItemStorageType<?>, DepotMountedStorageType> DEPOT = // C2f
		simpleItem("depot", DepotMountedStorageType::new);

	public static final DeferredHolder<MountedItemStorageType<?>, ItemVaultMountedStorageType> VAULT = // C2v
		simpleItem("vault", ItemVaultMountedStorageType::new);
	public static final DeferredHolder<MountedItemStorageType<?>, DispenserMountedStorageType> DISPENSER = // C2m
		simpleItem("dispenser", DispenserMountedStorageType::new);
	// C2a port addition (not in Create): other mods' storage blocks, see SnapshotMountedStorageType
	public static final DeferredHolder<MountedItemStorageType<?>, SnapshotMountedStorageType> SNAPSHOT =
		simpleItem("snapshot", SnapshotMountedStorageType::new);
	private static <T extends MountedItemStorageType<?>> DeferredHolder<MountedItemStorageType<?>, T> simpleItem(
		String name, Supplier<T> supplier) {
		return ITEM_REGISTER.register(name, supplier);
	}

	@SuppressWarnings("unused")
	private static <T extends MountedFluidStorageType<?>> DeferredHolder<MountedFluidStorageType<?>, T> simpleFluid(
		String name, Supplier<T> supplier) {
		return FLUID_REGISTER.register(name, supplier);
	}

	public static void register(IEventBus modEventBus) {
		ITEM_REGISTER.register(modEventBus);
		FLUID_REGISTER.register(modEventBus);
	}

	/** Associate blocks with their storage types. Call at common setup, after the registries are filled. */
	public static void registerDefaults() {
		SimpleRegistry<Block, MountedItemStorageType<?>> items = MountedItemStorageType.REGISTRY;
		// C2a: registered first so Create's tag providers (newer, asked first) keep priority over it
		items.registerProvider(SnapshotMountedStorageType.provider());
		items.registerProvider(SimpleRegistry.Provider.forBlockTag(AllBlockTags.SIMPLE_MOUNTED_STORAGE.tag, SIMPLE.get()));
		items.registerProvider(SimpleRegistry.Provider.forBlockTag(AllBlockTags.CHEST_MOUNTED_STORAGE.tag, CHEST.get()));
		items.register(AllBlocks.ITEM_VAULT.get(), VAULT.get()); // C2v (Create: AllBlocks mountedItemStorage)
		items.register(Blocks.DISPENSER, DISPENSER.get()); // C2m
		items.register(Blocks.DROPPER, DISPENSER.get()); // C2m
		MountedFluidStorageType.REGISTRY.register(AllBlocks.FLUID_TANK.get(), FLUID_TANK.get()); // C2t
		items.register(AllBlocks.DEPOT.get(), DEPOT.get()); // C2f (Create: AllBlocks mountedItemStorage)
	}
}
