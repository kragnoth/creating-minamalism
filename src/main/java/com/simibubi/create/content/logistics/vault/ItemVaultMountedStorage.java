package com.simibubi.create.content.logistics.vault;

import org.jspecify.annotations.Nullable;

import com.mojang.serialization.MapCodec;
import com.simibubi.create.AllMountedStorageTypes;
import com.simibubi.create.api.contraption.storage.item.MountedItemStorageType;
import com.simibubi.create.api.contraption.storage.item.WrapperMountedItemStorage;
import com.simibubi.create.content.contraptions.Contraption;
import com.simibubi.create.foundation.codec.CreateCodecs;
import com.simibubi.create.foundation.item.LegacyItemHandlerAdapter;

import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.structure.templatesystem.StructureTemplate.StructureBlockInfo;
import net.neoforged.neoforge.items.ItemStackHandler;

public class ItemVaultMountedStorage extends WrapperMountedItemStorage<ItemStackHandler> {
	public static final MapCodec<ItemVaultMountedStorage> CODEC = CreateCodecs.ITEM_STACK_HANDLER.xmap(
		ItemVaultMountedStorage::new, storage -> storage.wrapped
	).fieldOf("value");

	protected ItemVaultMountedStorage(MountedItemStorageType<?> type, ItemStackHandler handler) {
		super(type, handler);
	}

	protected ItemVaultMountedStorage(ItemStackHandler handler) {
		this(AllMountedStorageTypes.VAULT.get(), handler);
	}

	@Override
	public void unmount(Level level, BlockState state, BlockPos pos, @Nullable BlockEntity be) {
		if (be instanceof ItemVaultBlockEntity vault) {
			// Port: the vault keeps a transfer-API ResourceHandler; write back slot by slot through the legacy
			// adapter (same result as Create's applyInventoryToBlock(IItemHandler))
			LegacyItemHandlerAdapter target = LegacyItemHandlerAdapter.of(vault.getInventoryOfBlock());
			for (int i = 0; i < target.getSlots(); i++)
				target.setStackInSlot(i, i < this.wrapped.getSlots() ? this.wrapped.getStackInSlot(i)
					.copy() : ItemStack.EMPTY);
		}
	}

	@Override
	public boolean handleInteraction(ServerPlayer player, Contraption contraption, StructureBlockInfo info) {
		// vaults should never be opened.
		return false;
	}

	public static ItemVaultMountedStorage fromVault(ItemVaultBlockEntity vault) {
		// Vault inventories have a world-affecting onContentsChanged, copy to a safe one
		return new ItemVaultMountedStorage(copyToItemStackHandler(LegacyItemHandlerAdapter.of(vault.getInventoryOfBlock())));
	}

	// Port: Create's fromLegacy(registries, nbt) read pre-6.0 (1.21.1) contraption saves; no 26.1.2 world has one
}
