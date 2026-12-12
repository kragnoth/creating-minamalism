package com.simibubi.create.foundation.fluid;

import com.mojang.datafixers.util.Pair;
import com.simibubi.create.content.fluids.transfer.GenericItemEmptying;
import com.simibubi.create.content.fluids.transfer.GenericItemFilling;
import com.simibubi.create.foundation.blockEntity.SmartBlockEntity;
import com.simibubi.create.foundation.blockEntity.behaviour.fluid.SmartFluidTankBehaviour;

import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.tags.FluidTags;
import net.minecraft.tags.TagKey;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.material.Fluid;
import net.minecraft.world.level.material.FluidState;
import net.minecraft.world.level.material.Fluids;
import net.neoforged.neoforge.capabilities.Capabilities;
import net.neoforged.neoforge.common.SoundActions;
import net.neoforged.neoforge.fluids.BaseFlowingFluid;
import net.neoforged.neoforge.fluids.FluidStack;
import net.neoforged.neoforge.transfer.ResourceHandler;
import net.neoforged.neoforge.transfer.access.ItemAccess;
import net.neoforged.neoforge.transfer.fluid.FluidResource;
import net.neoforged.neoforge.transfer.transaction.Transaction;

/**
 * The parts of Create's FluidHelper the port uses, on NeoForge's transfer API.
 * <p>
 * Port changes: {@link #fill} / {@link #drain} replace {@code IFluidHandler.fill / drain} with SIMULATE / EXECUTE
 * (a root transaction that is committed or not). {@link #tryFillItemFromBE} fills through
 * {@link GenericItemFilling}.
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

	public static boolean isWater(Fluid fluid) {
		return convertToStill(fluid) == Fluids.WATER;
	}

	public static boolean isLava(Fluid fluid) {
		return convertToStill(fluid) == Fluids.LAVA;
	}

	@SuppressWarnings("deprecation")
	public static boolean isTag(Fluid fluid, TagKey<Fluid> tag) {
		return fluid.is(tag);
	}

	public static boolean isTag(FluidState fluid, TagKey<Fluid> tag) {
		return fluid.is(tag);
	}

	public static boolean isTag(FluidStack fluid, TagKey<Fluid> tag) {
		return isTag(fluid.getFluid(), tag);
	}

	public static SoundEvent getFillSound(FluidStack fluid) {
		SoundEvent soundevent = fluid.getFluid()
			.getFluidType()
			.getSound(fluid, SoundActions.BUCKET_FILL);
		if (soundevent == null)
			soundevent = isTag(fluid, FluidTags.LAVA) ? SoundEvents.BUCKET_FILL_LAVA : SoundEvents.BUCKET_FILL;
		return soundevent;
	}

	public static SoundEvent getEmptySound(FluidStack fluid) {
		SoundEvent soundevent = fluid.getFluid()
			.getFluidType()
			.getSound(fluid, SoundActions.BUCKET_EMPTY);
		if (soundevent == null)
			soundevent = isTag(fluid, FluidTags.LAVA) ? SoundEvents.BUCKET_EMPTY_LAVA : SoundEvents.BUCKET_EMPTY;
		return soundevent;
	}

	public static boolean hasBlockState(Fluid fluid) {
		BlockState blockState = fluid.defaultFluidState()
			.createLegacyBlock();
		return blockState != null && blockState != Blocks.AIR.defaultBlockState();
	}

	public static FluidStack copyStackWithAmount(FluidStack fs, int amount) {
		if (amount <= 0 || fs.isEmpty())
			return FluidStack.EMPTY;
		return fs.copyWithAmount(amount);
	}

	public static Fluid convertToFlowing(Fluid fluid) {
		if (fluid == Fluids.WATER)
			return Fluids.FLOWING_WATER;
		if (fluid == Fluids.LAVA)
			return Fluids.FLOWING_LAVA;
		if (fluid instanceof BaseFlowingFluid flowing)
			return flowing.getFlowing();
		return fluid;
	}

	public static Fluid convertToStill(Fluid fluid) {
		if (fluid == Fluids.FLOWING_WATER)
			return Fluids.WATER;
		if (fluid == Fluids.FLOWING_LAVA)
			return Fluids.LAVA;
		if (fluid instanceof BaseFlowingFluid flowing)
			return flowing.getSource();
		return fluid;
	}

	/**
	 * Create's FluidHelper.tryFillItemFromBE: fills the held item from the block entity's fluid capability
	 * ({@link GenericItemFilling}, so buckets, bottles and fluid container items).
	 */
	public static boolean tryFillItemFromBE(Level world, Player player, InteractionHand handIn, ItemStack heldItem,
		SmartBlockEntity be) {
		if (!GenericItemFilling.canItemBeFilled(world, heldItem))
			return false;

		ResourceHandler<FluidResource> capability =
			world.getCapability(Capabilities.Fluid.BLOCK, be.getBlockPos(), null);
		if (capability == null)
			return false;

		for (int i = 0; i < capability.size(); i++) {
			FluidResource resource = capability.getResource(i);
			if (resource.isEmpty())
				continue;
			FluidStack fluid = resource.toStack(capability.getAmountAsInt(i));
			int requiredAmountForItem =
				GenericItemFilling.getRequiredAmountForItem(world, heldItem.copyWithCount(1), fluid.copy());
			if (requiredAmountForItem == -1)
				continue;
			if (requiredAmountForItem > fluid.getAmount())
				continue;

			if (world.isClientSide())
				return true;

			if (player.isCreative())
				heldItem = heldItem.copy();
			ItemStack out = GenericItemFilling.fillItem(world, requiredAmountForItem, heldItem, fluid.copy());

			FluidStack copy = fluid.copyWithAmount(requiredAmountForItem);
			drain(capability, copy, false);

			if (!player.isCreative())
				player.getInventory()
					.placeItemBackInInventory(out);
			be.notifyUpdate();
			return true;
		}

		return false;
	}

}
