package com.simibubi.create.api.contraption.storage.item;

import org.jspecify.annotations.Nullable;

import net.minecraft.core.BlockPos;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;

import net.neoforged.neoforge.items.IItemHandlerModifiable;

/**
 * Placeholder for Create's mounted item storage API (C1a), under Create's name and package, so addons that mixin into
 * contraptions (Sophisticated Core iterates {@code MountedStorageManager.getAllItemStorages()} when one is removed)
 * link. Nothing is mounted yet, so no instance ever exists. C1b replaces this with Create's full class
 * (type, codecs, menus).
 */
public abstract class MountedItemStorage implements IItemHandlerModifiable {

	/** Un-mount this storage back into the world. */
	public abstract void unmount(Level level, BlockState state, BlockPos pos, @Nullable BlockEntity be);

}
