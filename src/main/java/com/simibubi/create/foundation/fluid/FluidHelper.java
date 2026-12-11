package com.simibubi.create.foundation.fluid;

import com.mojang.datafixers.util.Pair;
import com.simibubi.create.content.fluids.transfer.GenericItemEmptying;
import com.simibubi.create.foundation.blockEntity.SmartBlockEntity;
import com.simibubi.create.foundation.blockEntity.behaviour.fluid.SmartFluidTankBehaviour;

import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.neoforged.neoforge.capabilities.Capabilities;
import net.neoforged.neoforge.fluids.FluidStack;
import net.neoforged.neoforge.transfer.ResourceHandler;
import net.neoforged.neoforge.transfer.access.ItemAccess;
import net.neoforged.neoforge.transfer.fluid.FluidResource;
import net.neoforged.neoforge.transfer.transaction.Transaction;

/**
 * The parts of Create's FluidHelper the port uses, on NeoForge's transfer API.
 * <p>
 * Port changes: {@link #fill} / {@link #drain} replace {@code IFluidHandler.fill / drain} with SIMULATE / EXECUTE
 * (a root transaction that is committed or not). {@code tryFillItemFromBE} is not here: filling items from a
 * block entity goes through NeoForge's {@code FluidUtil.interactWithFluidHandler} until Create's
 * {@code GenericItemFilling} is ported.
 */
public class FluidHelper {

	/** Create's FluidHelper.tryEmptyItemIntoBE: empties the held item into the block entity's fluid capability. */
	public static boolean tryEmptyItemIntoBE(Level level, Player player, InteractionHand hand, ItemStack heldItem,
		SmartBlockEntity be) {
		if (!GenericItemEmptying.canItemBeEmptied(level, heldItem))
			return false;

		Pair<FluidStack, ItemStack> emptyingResult = GenericItemEmptying.emptyItem(level, heldItem, true);
		ResourceHandler<FluidResource> capability =
			level.getCapability(Capabilities.Fluid.BLOCK, be.getBlockPos(), null);
		FluidStack fluidStack = emptyingResult.getFirst();

		if (capability == null || fluidStack.isEmpty() || fluidStack.getAmount() != fill(capability, fluidStack, true))
			return false;
		if (level.isClientSide())
			return true;

		ItemStack copyOfHeld = heldItem.copy();
		emptyingResult = GenericItemEmptying.emptyItem(level, copyOfHeld, false);
		fill(capability, fluidStack, false);

		if (!player.isCreative()) {
			if (copyOfHeld.isEmpty())
				player.setItemInHand(hand, emptyingResult.getSecond());
			else {
				player.setItemInHand(hand, copyOfHeld);
				player.getInventory()
					.placeItemBackInInventory(emptyingResult.getSecond());
			}
		}
		return true;
	}

	/**
	 * Fills {@code fluid} into a handler, respecting its insertion rules (Create's {@code IFluidHandler.fill}), and
	 * returns the amount that went in.
	 */
	public static int fill(ResourceHandler<FluidResource> handler, FluidStack fluid, boolean simulate) {
		if (fluid.isEmpty())
			return 0;
		try (Transaction transaction = Transaction.openRoot()) {
			int filled = handler.insert(FluidResource.of(fluid), fluid.getAmount(), transaction);
			if (!simulate)
				transaction.commit();
			return filled;
		}
	}

	/**
	 * Create's {@code InternalFluidHandler.forceFill}: fills a block entity's own tanks even where outside insertion
	 * is forbidden (machine outputs). Only for the owner's tanks; outside handlers go through {@link #fill}.
	 */
	public static int forceFill(SmartFluidTankBehaviour.Tanks tanks, FluidStack fluid, boolean simulate) {
		if (fluid.isEmpty())
			return 0;
		try (Transaction transaction = Transaction.openRoot()) {
			int filled = tanks.forceInsert(FluidResource.of(fluid), fluid.getAmount(), transaction);
			if (!simulate)
				transaction.commit();
			return filled;
		}
	}

	/** Drains up to {@code fluid.getAmount()} of exactly that fluid and returns the amount taken. */
	public static int drain(ResourceHandler<FluidResource> handler, FluidStack fluid, boolean simulate) {
		if (fluid.isEmpty())
			return 0;
		try (Transaction transaction = Transaction.openRoot()) {
			int drained = handler.extract(FluidResource.of(fluid), fluid.getAmount(), transaction);
			if (!simulate)
				transaction.commit();
			return drained;
		}
	}

	/**
	 * Whether the item holds or can hold fluid (Create's {@code canItemBeEmptied || canItemBeFilled}): it exposes
	 * {@code Capabilities.Fluid.ITEM}. Checked on a copy, so nothing is changed.
	 */
	public static boolean isFluidContainer(ItemStack stack) {
		if (stack.isEmpty())
			return false;
		ItemStack copy = stack.copyWithCount(1);
		return copy.getCapability(Capabilities.Fluid.ITEM, ItemAccess.forStack(copy)) != null;
	}

}
