package com.simibubi.create.content.logistics.vault;

import java.util.ArrayList;
import java.util.List;

import org.jspecify.annotations.Nullable;

import com.simibubi.create.AllBlockEntityTypes;
import com.simibubi.create.api.connectivity.ConnectivityHandler;
import com.simibubi.create.foundation.blockEntity.IMultiBlockEntityContainer;
import com.simibubi.create.foundation.blockEntity.SmartBlockEntity;
import com.simibubi.create.foundation.blockEntity.behaviour.BlockEntityBehaviour;
import com.simibubi.create.foundation.item.ItemHelper;
import com.simibubi.create.infrastructure.config.AllConfigs;

import net.minecraft.core.BlockPos;
import net.minecraft.core.BlockPos.MutableBlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.Direction.Axis;
import net.minecraft.core.SectionPos;
import net.minecraft.world.Clearable;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import net.neoforged.neoforge.capabilities.Capabilities;
import net.neoforged.neoforge.capabilities.RegisterCapabilitiesEvent;
import net.neoforged.neoforge.transfer.CombinedResourceHandler;
import net.neoforged.neoforge.transfer.EmptyResourceHandler;
import net.neoforged.neoforge.transfer.ResourceHandler;
import net.neoforged.neoforge.transfer.item.ItemResource;
import net.neoforged.neoforge.transfer.item.ItemStacksResourceHandler;

/**
 * Port of Create's ItemVaultBlockEntity (multiblock item storage, up to 3x3 wide, any length).
 * <p>
 * Port changes for 26.1.2: every block keeps its own {@code vaultCapacity}-slot {@link ItemStacksResourceHandler}
 * (Create's ItemStackHandler); the controller exposes them as one {@link CombinedResourceHandler} (Create's
 * SameSizeCombinedInvWrapper) on {@code Capabilities.Item.BLOCK} for every block of the multiblock. ValueInput /
 * ValueOutput saving (same keys: Size, Length, Controller, LastKnownPos, Inventory). Not ported: contraption mounted
 * storage, the packager inventory identifier, item version tracking.
 */
public class ItemVaultBlockEntity extends SmartBlockEntity implements IMultiBlockEntityContainer.Inventory, Clearable {

	/** One block's slots; tells the comparators and the chunk when it changes. */
	protected class VaultInventory extends ItemStacksResourceHandler {
		VaultInventory(int slots) {
			super(slots);
		}

		@Override
		protected void onContentsChanged(int index, ItemStack previousContents) {
			super.onContentsChanged(index, previousContents);
			if (level == null)
				return;
			updateComparators();
			level.blockEntityChanged(worldPosition);
		}

		void clear() {
			for (int i = 0; i < size(); i++)
				if (!getResource(i).isEmpty())
					set(i, ItemResource.EMPTY, 0);
		}
	}

	/** The controller's combined view of all member inventories; null until first asked for. */
	protected @Nullable ResourceHandler<ItemResource> itemCapability = null;

	protected VaultInventory inventory;
	protected @Nullable BlockPos controller;
	protected @Nullable BlockPos lastKnownPos;
	protected boolean updateConnectivity;
	protected int radius;
	protected int length;

	public ItemVaultBlockEntity(BlockEntityType<?> type, BlockPos pos, BlockState state) {
		super(type, pos, state);
		inventory = new VaultInventory(AllConfigs.vaultCapacity());
		radius = 1;
		length = 1;
	}

	public static void registerCapabilities(RegisterCapabilitiesEvent event) {
		event.registerBlockEntity(Capabilities.Item.BLOCK, AllBlockEntityTypes.ITEM_VAULT.get(),
			(be, context) -> be.getItemHandler());
	}

	@Override
	public void addBehaviours(List<BlockEntityBehaviour> behaviours) {}

	protected void updateConnectivity() {
		updateConnectivity = false;
		if (level.isClientSide())
			return;
		if (!isController())
			return;
		ConnectivityHandler.formMulti(this);
	}

	protected void updateComparators() {
		ItemVaultBlockEntity controllerBE = getControllerBE();
		if (controllerBE == null)
			return;

		level.blockEntityChanged(controllerBE.worldPosition);

		BlockPos pos = controllerBE.getBlockPos();

		int radius = controllerBE.radius;
		int length = controllerBE.length;

		Axis axis = controllerBE.getMainConnectionAxis();

		int zMax = (axis == Axis.X ? radius : length);
		int xMax = (axis == Axis.Z ? radius : length);

		// Mutable position we'll use for the blocks we poke updates at.
		MutableBlockPos updatePos = new MutableBlockPos();
		// Mutable position we'll set to be the vault block next to the update position.
		MutableBlockPos provokingPos = new MutableBlockPos();

		for (int y = 0; y < radius; y++) {
			for (int z = 0; z < zMax; z++) {
				for (int x = 0; x < xMax; x++) {
					// Emulate the effect of this line, but only for blocks along the surface of the vault:
					// level.updateNeighbourForOutputSignal(pos.offset(x, y, z), getBlockState().getBlock());
					// That method pokes all 6 directions in order. We want to preserve the update order
					// but skip the wasted work of checking other blocks that are part of this vault.

					var sectionX = SectionPos.blockToSectionCoord(pos.getX() + x);
					var sectionZ = SectionPos.blockToSectionCoord(pos.getZ() + z);
					if (!level.hasChunk(sectionX, sectionZ)) {
						continue;
					}
					provokingPos.setWithOffset(pos, x, y, z);

					// Technically all this work is wasted for the inner blocks of a long 3x3 vault, but
					// this is fast enough and relatively simple.
					Block provokingBlock = level.getBlockState(provokingPos).getBlock();

					// The 6 calls below should match the order of Direction.values().
					if (y == 0) {
						updateComaratorsInner(level, provokingBlock, provokingPos, updatePos, Direction.DOWN);
					}
					if (y == radius - 1) {
						updateComaratorsInner(level, provokingBlock, provokingPos, updatePos, Direction.UP);
					}
					if (z == 0) {
						updateComaratorsInner(level, provokingBlock, provokingPos, updatePos, Direction.NORTH);
					}
					if (z == zMax - 1) {
						updateComaratorsInner(level, provokingBlock, provokingPos, updatePos, Direction.SOUTH);
					}
					if (x == 0) {
						updateComaratorsInner(level, provokingBlock, provokingPos, updatePos, Direction.WEST);
					}
					if (x == xMax - 1) {
						updateComaratorsInner(level, provokingBlock, provokingPos, updatePos, Direction.EAST);
					}
				}
			}
		}
	}

	/**
	 * See {@link Level#updateNeighbourForOutputSignal(BlockPos, Block)}.
	 */
	private static void updateComaratorsInner(Level level, Block provokingBlock, BlockPos provokingPos, MutableBlockPos updatePos, Direction direction) {
		updatePos.setWithOffset(provokingPos, direction);

		var sectionX = SectionPos.blockToSectionCoord(updatePos.getX());
		var sectionZ = SectionPos.blockToSectionCoord(updatePos.getZ());
		if (!level.hasChunk(sectionX, sectionZ)) {
			return;
		}

		BlockState blockstate = level.getBlockState(updatePos);
		blockstate.onNeighborChange(level, updatePos, provokingPos);
		if (blockstate.isRedstoneConductor(level, updatePos)) {
			updatePos.move(direction);
			blockstate = level.getBlockState(updatePos);
			if (blockstate.getWeakChanges(level, updatePos)) {
				level.neighborChanged(blockstate, updatePos, provokingBlock, provokingPos, false);
			}
		}
	}

	@Override
	public void tick() {
		super.tick();

		if (lastKnownPos == null)
			lastKnownPos = getBlockPos();
		else if (!lastKnownPos.equals(worldPosition) && worldPosition != null) {
			onPositionChanged();
			return;
		}

		if (updateConnectivity)
			updateConnectivity();
	}

	@Override
	public @Nullable BlockPos getLastKnownPos() {
		return lastKnownPos;
	}

	@Override
	public boolean isController() {
		return controller == null || worldPosition.getX() == controller.getX()
			&& worldPosition.getY() == controller.getY() && worldPosition.getZ() == controller.getZ();
	}

	private void onPositionChanged() {
		removeController(true);
		lastKnownPos = worldPosition;
	}

	@SuppressWarnings("unchecked")
	@Override
	public ItemVaultBlockEntity getControllerBE() {
		if (isController())
			return this;
		BlockEntity blockEntity = level.getBlockEntity(controller);
		if (blockEntity instanceof ItemVaultBlockEntity)
			return (ItemVaultBlockEntity) blockEntity;
		return null;
	}

	public void removeController(boolean keepContents) {
		if (level.isClientSide())
			return;
		updateConnectivity = true;
		controller = null;
		radius = 1;
		length = 1;

		BlockState state = getBlockState();
		if (ItemVaultBlock.isVault(state)) {
			state = state.setValue(ItemVaultBlock.LARGE, false);
			getLevel().setBlock(worldPosition, state,
				Block.UPDATE_CLIENTS | Block.UPDATE_INVISIBLE | Block.UPDATE_KNOWN_SHAPE);
		}

		itemCapability = null;
		invalidateCapabilities();
		setChanged();
		sendData();
	}

	@Override
	public void setController(BlockPos controller) {
		if (level.isClientSide())
			return;
		if (controller.equals(this.controller))
			return;
		this.controller = controller;
		itemCapability = null;
		invalidateCapabilities();
		setChanged();
		sendData();
	}

	@Override
	public BlockPos getController() {
		return isController() ? worldPosition : controller;
	}

	@Override
	protected void read(ValueInput compound, boolean clientPacket) {
		super.read(compound, clientPacket);

		BlockPos controllerBefore = controller;
		int prevSize = radius;
		int prevLength = length;

		updateConnectivity = compound.getBooleanOr("Uninitialized", false);

		lastKnownPos = compound.read("LastKnownPos", BlockPos.CODEC)
			.orElse(null);
		controller = compound.read("Controller", BlockPos.CODEC)
			.orElse(null);

		if (isController()) {
			radius = compound.getIntOr("Size", 1);
			length = compound.getIntOr("Length", 1);
		}

		if (!clientPacket) {
			inventory.deserialize(compound.childOrEmpty("Inventory"));
			return;
		}

		boolean changeOfController =
			controllerBefore == null ? controller != null : !controllerBefore.equals(controller);
		if (hasLevel() && (changeOfController || prevSize != radius || prevLength != length))
			level.setBlocksDirty(getBlockPos(), Blocks.AIR.defaultBlockState(), getBlockState());
	}

	@Override
	protected void write(ValueOutput compound, boolean clientPacket) {
		if (updateConnectivity)
			compound.putBoolean("Uninitialized", true);
		if (lastKnownPos != null)
			compound.store("LastKnownPos", BlockPos.CODEC, lastKnownPos);
		if (!isController())
			compound.store("Controller", BlockPos.CODEC, controller);
		if (isController()) {
			compound.putInt("Size", radius);
			compound.putInt("Length", length);
		}

		super.write(compound, clientPacket);

		if (!clientPacket) {
			compound.putString("StorageType", "CombinedInv");
			inventory.serialize(compound.child("Inventory"));
		}
	}

	@Override
	public void clearContent() {
		inventory.clear();
	}

	/** Drops this block's own share when it is broken; the rest of the multiblock keeps its share. */
	@Override
	public void preRemoveSideEffects(BlockPos pos, BlockState state) {
		super.preRemoveSideEffects(pos, state);
		if (level == null || level.isClientSide())
			return;
		ItemHelper.dropContents(level, pos, inventory);
		inventory.clear();
		level.removeBlockEntity(pos);
		ConnectivityHandler.splitMulti(this);
	}

	public ResourceHandler<ItemResource> getInventoryOfBlock() {
		return inventory;
	}

	/** The shared inventory of the whole multiblock (the controller's), as every block's capability. */
	public @Nullable ResourceHandler<ItemResource> getItemHandler() {
		ItemVaultBlockEntity controllerBE = getControllerBE();
		return controllerBE == null ? null : controllerBE.combinedHandler();
	}

	public void applyInventoryToBlock(ResourceHandler<ItemResource> handler) {
		for (int i = 0; i < inventory.size(); i++) {
			ItemResource resource = i < handler.size() ? handler.getResource(i) : ItemResource.EMPTY;
			int amount = i < handler.size() ? handler.getAmountAsInt(i) : 0;
			inventory.set(i, resource, amount);
		}
	}

	/** Controller only: member inventories in Create's order, combined (built once, reset when the shape changes). */
	private ResourceHandler<ItemResource> combinedHandler() {
		if (itemCapability != null)
			return itemCapability;

		boolean alongZ = ItemVaultBlock.getVaultBlockAxis(getBlockState()) == Axis.Z;
		List<ResourceHandler<ItemResource>> invs = new ArrayList<>(length * radius * radius);
		for (int yOffset = 0; yOffset < length; yOffset++) {
			for (int xOffset = 0; xOffset < radius; xOffset++) {
				for (int zOffset = 0; zOffset < radius; zOffset++) {
					BlockPos vaultPos = alongZ ? worldPosition.offset(xOffset, zOffset, yOffset)
						: worldPosition.offset(yOffset, xOffset, zOffset);
					ItemVaultBlockEntity vaultAt =
						ConnectivityHandler.partAt(AllBlockEntityTypes.ITEM_VAULT.get(), level, vaultPos);
					invs.add(vaultAt != null ? vaultAt.inventory : EmptyResourceHandler.instance());
				}
			}
		}
		itemCapability = new CombinedResourceHandler<>(invs);
		return itemCapability;
	}

	public static int getMaxLength(int radius) {
		return radius * 3;
	}

	@Override
	public void preventConnectivityUpdate() {
		updateConnectivity = false;
	}

	@Override
	public void notifyMultiUpdated() {
		BlockState state = this.getBlockState();
		if (ItemVaultBlock.isVault(state)) { // safety
			level.setBlock(getBlockPos(), state.setValue(ItemVaultBlock.LARGE, radius > 2),
				Block.UPDATE_CLIENTS | Block.UPDATE_INVISIBLE);
		}
		itemCapability = null;
		// every member block must re-ask for the (rebuilt) shared handler
		boolean alongZ = ItemVaultBlock.getVaultBlockAxis(state) == Axis.Z;
		for (int y = 0; y < length; y++)
			for (int x = 0; x < radius; x++)
				for (int z = 0; z < radius; z++)
					level.invalidateCapabilities(alongZ ? worldPosition.offset(x, z, y) : worldPosition.offset(y, x, z));
		setChanged();
	}

	@Override
	public Direction.Axis getMainConnectionAxis() {
		return getMainAxisOf(this);
	}

	@Override
	public int getMaxLength(Direction.Axis longAxis, int width) {
		if (longAxis == Direction.Axis.Y)
			return getMaxWidth();
		return getMaxLength(width);
	}

	@Override
	public int getMaxWidth() {
		return 3;
	}

	@Override
	public int getHeight() {
		return length;
	}

	@Override
	public int getWidth() {
		return radius;
	}

	@Override
	public void setHeight(int height) {
		this.length = height;
	}

	@Override
	public void setWidth(int width) {
		this.radius = width;
	}

	@Override
	public boolean hasInventory() {
		return true;
	}
}
