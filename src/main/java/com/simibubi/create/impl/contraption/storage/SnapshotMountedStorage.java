package com.simibubi.create.impl.contraption.storage;

import org.jspecify.annotations.Nullable;

import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import com.simibubi.create.AllMountedStorageTypes;
import com.simibubi.create.Create;
import com.simibubi.create.api.contraption.storage.item.MountedItemStorage;
import com.simibubi.create.foundation.item.LegacyItemHandlerAdapter;

import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.MinecraftServer;
import net.minecraft.util.ProblemReporter;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.TagValueInput;

import net.neoforged.neoforge.capabilities.Capabilities;
import net.neoforged.neoforge.items.IItemHandlerModifiable;
import net.neoforged.neoforge.server.ServerLifecycleHooks;
import net.neoforged.neoforge.transfer.ResourceHandler;
import net.neoforged.neoforge.transfer.item.ItemResource;

/**
 * Port addition (C2a, not in Create): mounted storage for another mod's storage block that Create's own types don't
 * take (Create's fallback only accepts plain inventories, because copying a custom one into a plain handler could
 * lose its state).
 * <p>
 * Instead of copying slots, this keeps the block entity itself: on mount its full data is saved, a detached copy is
 * loaded from it, and the copy's own item capability (asked through NeoForge with the copy as the block entity) is
 * the inventory: the mod's own slot limits (e.g. stack upgrades), filters and insert rules apply. On disassembly the
 * copy's full data is written into the placed block entity, so upgrades and settings survive. Saved in the
 * contraption as the block entity's own data (its own format: no 99-per-stack codec limit).
 * <p>
 * Server only (not a SyncedMountedStorage, so it's never sent to clients). If the block gives no item capability (or a
 * 0-slot one) from a detached copy, even after one {@code onLoad()} retry for block entities that build their inventory
 * there (Sophisticated's placed backpacks), {@link SnapshotMountedStorageType#mount} doesn't mount it and the block
 * rides along as before.
 */
public class SnapshotMountedStorage extends MountedItemStorage {

	public static final MapCodec<SnapshotMountedStorage> CODEC = RecordCodecBuilder.mapCodec(i -> i.group(
		BlockState.CODEC.fieldOf("state")
			.forGetter(s -> s.state),
		BlockPos.CODEC.fieldOf("origin")
			.forGetter(s -> s.origin),
		CompoundTag.CODEC.fieldOf("data")
			.forGetter(SnapshotMountedStorage::currentData)
	).apply(i, SnapshotMountedStorage::new));

	private final BlockState state;
	private final BlockPos origin;
	private CompoundTag data;

	// built on first use (server side), from data
	private @Nullable BlockEntity copy;
	private @Nullable IItemHandlerModifiable handler;
	private boolean failed;

	protected SnapshotMountedStorage(BlockState state, BlockPos origin, CompoundTag data) {
		super(AllMountedStorageTypes.SNAPSHOT.get());
		this.state = state;
		this.origin = origin.immutable();
		this.data = data;
	}

	/** The detached copy's inventory, or null if it has none (or we're not on a server). */
	@Nullable
	ResourceHandler<ItemResource> resolve(@Nullable Level level) {
		if (failed)
			return null;
		if (copy == null) {
			MinecraftServer server = ServerLifecycleHooks.getCurrentServer();
			if (level == null && server != null)
				level = server.overworld();
			if (level == null) // client: this storage is never used there
				return null;
			try {
				copy = BlockEntity.loadStatic(origin, state, data, level.registryAccess());
			} catch (RuntimeException e) {
				Create.LOGGER.warn("Snapshot storage: could not load a copy of {} from its data", state, e);
				copy = null;
			}
			if (copy == null) {
				failed = true;
				return null;
			}
			ResourceHandler<ItemResource> resources = query(level);
			if (resources != null && resources.size() == 0) {
				// Some block entities only build their inventory in onLoad(), which a detached copy never gets
				// (Sophisticated's placed backpacks). Retry once after onLoad() with no world attached; a mod whose
				// onLoad() needs a world throws here and the block simply isn't mounted.
				try {
					copy.onLoad();
					resources = query(level);
				} catch (RuntimeException e) {
					Create.LOGGER.debug("Snapshot storage: {} needs a world to load its inventory", state, e);
					resources = null;
				}
			}
			if (resources == null || resources.size() == 0) { // no inventory: not storage
				failed = true;
				return null;
			}
			handler = LegacyItemHandlerAdapter.of(resources);
		}
		return handler == null ? null : ((LegacyItemHandlerAdapter) handler).getWrapped();
	}

	@Nullable
	private ResourceHandler<ItemResource> query(Level level) {
		try {
			return Capabilities.Item.BLOCK.getCapability(level, origin, state, copy, null);
		} catch (RuntimeException e) {
			Create.LOGGER.warn("Snapshot storage: {} gave no inventory from a detached copy", state, e);
			return null;
		}
	}

	private IItemHandlerModifiable handler() {
		if (handler == null)
			resolve(null);
		return handler != null ? handler : EmptyHandler.INSTANCE;
	}

	/** The block entity's data as it is now (the copy's, once it has been used). */
	private CompoundTag currentData() {
		if (copy != null) {
			MinecraftServer server = ServerLifecycleHooks.getCurrentServer();
			if (server != null)
				data = copy.saveWithFullMetadata(server.registryAccess());
		}
		return data;
	}

	@Override
	public void unmount(Level level, BlockState state, BlockPos pos, @Nullable BlockEntity be) {
		if (be == null || copy == null)
			return; // never used: the block entity data the contraption restored is already current
		CompoundTag tag = copy.saveWithFullMetadata(level.registryAccess());
		be.loadWithComponents(TagValueInput.create(ProblemReporter.DISCARDING, level.registryAccess(), tag));
		be.setChanged();
	}

	// ---- inventory: the mod's own handler (through the legacy adapter, like every port storage)

	@Override
	public int getSlots() {
		return handler().getSlots();
	}

	@Override
	public ItemStack getStackInSlot(int slot) {
		return handler().getStackInSlot(slot);
	}

	@Override
	public void setStackInSlot(int slot, ItemStack stack) {
		handler().setStackInSlot(slot, stack);
	}

	@Override
	public ItemStack insertItem(int slot, ItemStack stack, boolean simulate) {
		return handler().insertItem(slot, stack, simulate);
	}

	@Override
	public ItemStack extractItem(int slot, int amount, boolean simulate) {
		return handler().extractItem(slot, amount, simulate);
	}

	@Override
	public int getSlotLimit(int slot) {
		return handler().getSlotLimit(slot);
	}

	@Override
	public boolean isItemValid(int slot, ItemStack stack) {
		return handler().isItemValid(slot, stack);
	}

	/** Zero slots, for a storage that couldn't resolve (never mounted in that case, but safe either way). */
	private enum EmptyHandler implements IItemHandlerModifiable {
		INSTANCE;

		@Override
		public void setStackInSlot(int slot, ItemStack stack) {}

		@Override
		public int getSlots() {
			return 0;
		}

		@Override
		public ItemStack getStackInSlot(int slot) {
			return ItemStack.EMPTY;
		}

		@Override
		public ItemStack insertItem(int slot, ItemStack stack, boolean simulate) {
			return stack;
		}

		@Override
		public ItemStack extractItem(int slot, int amount, boolean simulate) {
			return ItemStack.EMPTY;
		}

		@Override
		public int getSlotLimit(int slot) {
			return 0;
		}

		@Override
		public boolean isItemValid(int slot, ItemStack stack) {
			return false;
		}
	}

}
