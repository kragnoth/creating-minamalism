package com.simibubi.create.content.contraptions;

import org.jspecify.annotations.Nullable;

import com.google.common.collect.ImmutableMap;
import com.simibubi.create.api.contraption.storage.item.MountedItemStorage;

import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.structure.templatesystem.StructureTemplate.StructureBlockInfo;

/**
 * Pass-through stand-in for Create's MountedStorageManager (C1a), with the calls {@link Contraption} makes.
 * <p>
 * Create mounts the item / fluid storage of moved blocks (chests, vaults, tanks...) so actors can fill them and
 * players can open them while the contraption moves. Not ported yet: here a moved block keeps its inventory inside its
 * saved block entity data and gets it back when the contraption disassembles; actors drop what they collect into the
 * world; right-clicking a container on a moving contraption does nothing. Create's {@code MountedItemStorage} /
 * {@code MountedFluidStorage} API and the {@code moveItemsToStorage} config come with the real manager.
 */
public class MountedStorageManager {

	public void initialize() {}

	public void addBlock(Level level, BlockState state, BlockPos globalPos, BlockPos localPos,
		@Nullable BlockEntity be) {}

	public void read(CompoundTag nbt, HolderLookup.Provider registries, boolean clientPacket, Contraption contraption) {}

	public void write(CompoundTag nbt, HolderLookup.Provider registries, boolean clientPacket) {}

	public void unmount(Level level, StructureBlockInfo info, BlockPos globalPos, @Nullable BlockEntity be) {}

	public void tick(AbstractContraptionEntity entity) {}

	/**
	 * Create: every mounted item storage by local position. Kept with Create's erased signature (returns
	 * {@code ImmutableMap}) because addons mixin into contraption removal and call it (Sophisticated Core does).
	 * Nothing is mounted, so it is always empty.
	 */
	public ImmutableMap<BlockPos, MountedItemStorage> getAllItemStorages() {
		return ImmutableMap.of();
	}

	/** Create: opens the mounted inventory at {@code localPos}. Nothing is mounted, so it never handles the click. */
	public boolean handlePlayerStorageInteraction(Contraption contraption, Player player, BlockPos localPos) {
		return false;
	}

}
