package com.simibubi.create.content.logistics.depot;

import java.util.ArrayList;
import java.util.List;

import com.simibubi.create.foundation.blockEntity.SmartBlockEntity;
import com.simibubi.create.foundation.blockEntity.behaviour.BlockEntityBehaviour;

import net.minecraft.core.BlockPos;
import net.minecraft.world.Containers;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;

/**
 * Minimal port of Create's DepotBlockEntity + DepotBehaviour: one main stack plus a
 * processing output buffer (results of working an item that was part of a larger stack).
 * <p>
 * Not ported yet: belts/funnels/arms feeding or emptying it, item capability, the slide-in
 * animation (TransportedItemStack), comparator output and the mounted/contraption variant.
 */
public class DepotBlockEntity extends SmartBlockEntity {

	public static final int OUTPUT_SLOTS = 8;

	private ItemStack heldItem = ItemStack.EMPTY;
	private final List<ItemStack> outputs = new ArrayList<>();

	public DepotBlockEntity(BlockEntityType<?> type, BlockPos pos, BlockState state) {
		super(type, pos, state);
	}

	public ItemStack getHeldItem() {
		return heldItem;
	}

	public void setHeldItem(ItemStack stack) {
		heldItem = stack;
	}

	public List<ItemStack> getOutputs() {
		return outputs;
	}

	public boolean isEmpty() {
		return heldItem.isEmpty() && outputs.isEmpty();
	}

	/** Adds a processing result: becomes the main item if the depot is empty, else goes to the output buffer. */
	public void addResult(ItemStack stack) {
		if (stack.isEmpty())
			return;
		if (heldItem.isEmpty()) {
			heldItem = stack;
			return;
		}
		for (ItemStack existing : outputs) {
			if (!ItemStack.isSameItemSameComponents(existing, stack))
				continue;
			int transfer = Math.min(stack.getCount(), existing.getMaxStackSize() - existing.getCount());
			existing.grow(transfer);
			stack.shrink(transfer);
			if (stack.isEmpty())
				return;
		}
		if (outputs.size() < OUTPUT_SLOTS) {
			outputs.add(stack);
			return;
		}
		Containers.dropItemStack(level, worldPosition.getX() + .5, worldPosition.getY() + 1, worldPosition.getZ() + .5,
			stack);
	}

	/** Whether {@code stack} would fit in the output buffer without being dropped. */
	public boolean hasRoomFor(ItemStack stack) {
		if (stack.isEmpty() || outputs.size() < OUTPUT_SLOTS)
			return true;
		int space = 0;
		for (ItemStack existing : outputs)
			if (ItemStack.isSameItemSameComponents(existing, stack))
				space += existing.getMaxStackSize() - existing.getCount();
		return space >= stack.getCount();
	}

	/** Removes and returns everything on the depot (main item first). */
	public List<ItemStack> takeAll() {
		List<ItemStack> all = new ArrayList<>();
		if (!heldItem.isEmpty())
			all.add(heldItem);
		all.addAll(outputs);
		heldItem = ItemStack.EMPTY;
		outputs.clear();
		return all;
	}

	@Override
	public void preRemoveSideEffects(BlockPos pos, BlockState state) {
		super.preRemoveSideEffects(pos, state);
		if (level == null)
			return;
		for (ItemStack stack : takeAll())
			Containers.dropItemStack(level, pos.getX() + .5, pos.getY() + .5, pos.getZ() + .5, stack);
	}

	@Override
	public void addBehaviours(List<BlockEntityBehaviour> behaviours) {
	}

	@Override
	protected void write(ValueOutput compound, boolean clientPacket) {
		super.write(compound, clientPacket);
		if (!heldItem.isEmpty())
			compound.store("HeldItem", ItemStack.CODEC, heldItem);
		if (!outputs.isEmpty())
			compound.store("OutputBuffer", ItemStack.CODEC.listOf(), outputs);
	}

	@Override
	protected void read(ValueInput compound, boolean clientPacket) {
		super.read(compound, clientPacket);
		heldItem = compound.read("HeldItem", ItemStack.CODEC)
			.orElse(ItemStack.EMPTY);
		outputs.clear();
		compound.read("OutputBuffer", ItemStack.CODEC.listOf())
			.ifPresent(list -> list.forEach(stack -> outputs.add(stack.copy())));
	}

}
