package com.simibubi.create.impl.contraption.storage;

import java.util.Optional;

import com.mojang.serialization.MapCodec;
import com.simibubi.create.AllMountedStorageTypes;
import com.simibubi.create.api.contraption.storage.item.simple.SimpleMountedStorage;
import com.simibubi.create.foundation.item.LegacyItemHandlerAdapter;

import net.neoforged.neoforge.items.IItemHandler;
import net.neoforged.neoforge.items.IItemHandlerModifiable;
import net.neoforged.neoforge.items.ItemStackHandler;
import net.neoforged.neoforge.transfer.item.ItemStacksResourceHandler;

/**
 * A fallback mounted storage impl that will try to be used when no type is
 * registered for a block. This requires that the mounted block provide an item handler
 * whose class is exactly {@link ItemStackHandler}.
 */
public class FallbackMountedStorage extends SimpleMountedStorage {
	public static final MapCodec<FallbackMountedStorage> CODEC = SimpleMountedStorage.codec(FallbackMountedStorage::new);

	public FallbackMountedStorage(IItemHandler handler) {
		super(AllMountedStorageTypes.FALLBACK.get(), handler);
	}

	@Override
	protected Optional<IItemHandlerModifiable> validate(IItemHandler handler) {
		return super.validate(handler).filter(FallbackMountedStorage::isValid);
	}

	public static boolean isValid(IItemHandler handler) {
		// Port: blocks expose the transfer API, so "a plain ItemStackHandler" becomes "a plain ItemStacksResourceHandler"
		// seen through the adapter; any other class may hold state that a copy would lose
		if (handler instanceof LegacyItemHandlerAdapter adapter)
			return adapter.getWrapped().getClass() == ItemStacksResourceHandler.class;
		return handler.getClass() == ItemStackHandler.class;
	}
}
