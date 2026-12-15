package com.simibubi.create.impl.contraption.storage;

import org.jspecify.annotations.Nullable;

import com.simibubi.create.AllMountedStorageTypes;
import com.simibubi.create.AllTags.AllBlockTags;
import com.simibubi.create.Create;
import com.simibubi.create.api.contraption.storage.item.MountedItemStorage;
import com.simibubi.create.api.contraption.storage.item.MountedItemStorageType;
import com.simibubi.create.api.registry.SimpleRegistry;
import com.simibubi.create.infrastructure.config.AllConfigs;

import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.EntityBlock;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;

import net.neoforged.neoforge.transfer.ResourceHandler;
import net.neoforged.neoforge.transfer.item.ItemResource;
import net.neoforged.neoforge.transfer.item.ItemStacksResourceHandler;

/**
 * Port addition (C2a, not in Create): the storage type for {@link SnapshotMountedStorage}, and the provider that
 * offers it for other mods' storage blocks.
 * <p>
 * How it stays out of everyone's way ({@link SimpleRegistry} rules):
 * <ul>
 * <li>It is a provider, never a direct registration, so a mod that registers its own storage type for its blocks
 * (e.g. Sophisticated's own Create compat, whenever it exists) always wins, with no change needed here. Never
 * directly register another mod's blocks: a second direct registration of a block throws at their startup.</li>
 * <li>It is registered before Create's tag providers (chest / simple), and providers are asked newest first, so
 * those tags win too; Create's fallback is asked after it, but a block this provider takes whose inventory is a
 * plain one is handed to the fallback type in {@link #mount} (same result as Create).</li>
 * <li>Only blocks with a block entity from namespaces other than {@code minecraft} and {@code create}: vanilla
 * and Create blocks keep Create's rules exactly (Create deliberately doesn't mount e.g. deployers or depots).</li>
 * <li>Skips blocks in Create's {@code fallback_mounted_storage_blacklist} tag (datapacks can add misbehaving
 * blocks there), and the config switch {@code mountAnyStorage} turns it off (restart / reload to apply).</li>
 * </ul>
 */
public class SnapshotMountedStorageType extends MountedItemStorageType<MountedItemStorage> {

	public SnapshotMountedStorageType() {
		super(SnapshotMountedStorage.CODEC);
	}

	@Override
	@Nullable
	public MountedItemStorage mount(Level level, BlockState state, BlockPos pos, @Nullable BlockEntity be) {
		if (be == null)
			return null;

		CompoundTag data;
		try {
			data = be.saveWithFullMetadata(level.registryAccess());
		} catch (RuntimeException e) {
			Create.LOGGER.warn("Snapshot storage: could not save {} at {}", state, pos, e);
			return null;
		}

		SnapshotMountedStorage storage = new SnapshotMountedStorage(state, pos, data);
		ResourceHandler<ItemResource> inventory = storage.resolve(level);
		if (inventory == null)
			return null; // no item inventory from a detached copy: the block just rides along, as before

		// a plain inventory is what Create's fallback handles: give it the same treatment as in Create
		if (inventory.getClass() == ItemStacksResourceHandler.class)
			return AllMountedStorageTypes.FALLBACK.get()
				.mount(level, state, pos, be);

		return storage;
	}

	/** Offers this type for other mods' storage blocks (see the class doc for the rules). */
	public static SimpleRegistry.Provider<Block, MountedItemStorageType<?>> provider() {
		return block -> {
			if (!AllConfigs.mountAnyStorage())
				return null;
			if (!(block instanceof EntityBlock))
				return null;
			String namespace = BuiltInRegistries.BLOCK.getKey(block)
				.getNamespace();
			if (namespace.equals("minecraft") || namespace.equals(Create.ID))
				return null;
			if (block.builtInRegistryHolder()
				.is(AllBlockTags.FALLBACK_MOUNTED_STORAGE_BLACKLIST.tag))
				return null;
			return AllMountedStorageTypes.SNAPSHOT.get();
		};
	}
}
