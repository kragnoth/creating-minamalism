package com.simibubi.create.content.kinetics.deployer;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import java.util.function.Predicate;

import org.apache.commons.lang3.tuple.Pair;

import com.simibubi.create.api.behaviour.movement.MovementBehaviour;
import com.simibubi.create.content.contraptions.AbstractContraptionEntity;
import com.simibubi.create.content.contraptions.behaviour.MovementContext;
import com.simibubi.create.content.kinetics.deployer.DeployerBlockEntity.Mode;
import com.simibubi.create.content.logistics.filter.FilterItemStack;
import com.simibubi.create.foundation.lib.nbt.NBTHelper;

import net.minecraft.core.BlockPos;
import net.minecraft.core.UUIDUtil;
import net.minecraft.nbt.NbtOps;
import net.minecraft.nbt.Tag;
import net.minecraft.resources.RegistryOps;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.ItemStackWithSlot;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

import net.neoforged.neoforge.items.IItemHandler;

/**
 * Create's DeployerMovementBehaviour (C2d): a deployer on a contraption punches / uses the blocks it passes, taking
 * the item its filter allows from the contraption's mounted storage and putting what it gets back into it.
 * <p>
 * Port changes:
 * <ul>
 * <li>Schematic printing (a schematic in the filter), train carriages, minecart contraptions and the
 * self-deploying-tracks advancement are not ported (their classes aren't), so those branches are gone.</li>
 * <li>The fake player's inventory is kept in {@code blockEntityData} "Inventory" as the {@link ItemStackWithSlot}
 * list {@link DeployerBlockEntity} writes in 26.1.2 (Create kept {@code Inventory.save}'s raw list). Item codecs use
 * registry ops, like {@link MovementContext#getFilterFromBE}.</li>
 * <li>The contraption's storage is Create's legacy {@code IItemHandler} ({@code getAllItems()}), so the single-item
 * extraction is a small loop here instead of {@code ItemHelper.extract} (which takes the transfer API).</li>
 * <li>Rendering is {@link DeployerMovementRenderBehaviour} (R1b); no Flywheel visual.</li>
 * </ul>
 * The {@code context.data} keys ("Timer", "HeldItem") and the stall logic are Create's.
 */
public class DeployerMovementBehaviour implements MovementBehaviour {

	@Override
	public Vec3 getActiveAreaOffset(MovementContext context) {
		return Vec3.atLowerCornerOf(context.state.getValue(DeployerBlock.FACING)
			.getUnitVec3i())
			.scale(2);
	}

	@Override
	public void visitNewPosition(MovementContext context, BlockPos pos) {
		if (context.world.isClientSide())
			return;

		tryGrabbingItem(context);
		DeployerFakePlayer player = getPlayer(context);
		Mode mode = getMode(context);
		if (mode == Mode.USE && !DeployerHandler.shouldActivate(player.getMainHandItem(), context.world, pos, null))
			return;

		activate(context, pos, player, mode);
		tryDisposeOfExcess(context);
		context.stall = player.blockBreakingProgress != null;
	}

	public void activate(MovementContext context, BlockPos pos, DeployerFakePlayer player, Mode mode) {
		player.placedTracks = false;

		Vec3 facingVec = Vec3.atLowerCornerOf(context.state.getValue(DeployerBlock.FACING)
			.getUnitVec3i());
		facingVec = context.rotation.apply(facingVec);
		Vec3 vec = context.position.subtract(facingVec.scale(2));

		float xRot = AbstractContraptionEntity.pitchFromVector(facingVec) - 90;
		if (Math.abs(xRot) > 89) {
			// Create also turns this start vector by an oriented / carriage contraption's yaw (not ported)
			facingVec = context.rotation.apply(new Vec3(0, 0, 1));
		}

		player.setYRot(AbstractContraptionEntity.yawFromVector(facingVec));
		player.setXRot(xRot);

		DeployerHandler.activate(player, vec, pos, facingVec, mode);
	}

	@Override
	public void tick(MovementContext context) {
		if (context.world.isClientSide())
			return;
		if (!context.stall)
			return;

		DeployerFakePlayer player = getPlayer(context);
		Mode mode = getMode(context);

		Pair<BlockPos, Float> blockBreakingProgress = player.blockBreakingProgress;
		if (blockBreakingProgress != null) {
			int timer = context.data.getIntOr("Timer", 0);
			if (timer < 20) {
				timer++;
				context.data.putInt("Timer", timer);
				return;
			}

			context.data.remove("Timer");
			activate(context, blockBreakingProgress.getKey(), player, mode);
			tryDisposeOfExcess(context);
		}

		context.stall = player.blockBreakingProgress != null;
	}

	@Override
	public void cancelStall(MovementContext context) {
		if (context.world.isClientSide())
			return;

		MovementBehaviour.super.cancelStall(context);
		DeployerFakePlayer player = getPlayer(context);
		if (player == null)
			return;
		if (player.blockBreakingProgress == null)
			return;
		context.world.destroyBlockProgress(player.getId(), player.blockBreakingProgress.getKey(), -1);
		player.blockBreakingProgress = null;
	}

	@Override
	public void stopMoving(MovementContext context) {
		if (context.world.isClientSide())
			return;

		DeployerFakePlayer player = getPlayer(context);
		if (player == null)
			return;

		cancelStall(context);
		saveInventory(context, player.getInventory());
		player.discard();
	}

	private void tryGrabbingItem(MovementContext context) {
		DeployerFakePlayer player = getPlayer(context);
		if (player == null)
			return;
		if (player.getMainHandItem()
			.isEmpty()) {
			FilterItemStack filter = context.getFilterFromBE();
			ItemStack held = extractOne(context.contraption.getStorage()
				.getAllItems(), stack -> filter.test(context.world, stack));
			player.setItemInHand(InteractionHand.MAIN_HAND, held);
		}
	}

	/** Create's {@code ItemHelper.extract(inv, test, 1, false)} on the legacy handler: one matching item. */
	private static ItemStack extractOne(IItemHandler inv, Predicate<ItemStack> test) {
		for (int slot = 0; slot < inv.getSlots(); slot++) {
			ItemStack inSlot = inv.getStackInSlot(slot);
			if (inSlot.isEmpty() || !test.test(inSlot))
				continue;
			ItemStack extracted = inv.extractItem(slot, 1, false);
			if (!extracted.isEmpty())
				return extracted;
		}
		return ItemStack.EMPTY;
	}

	private void tryDisposeOfExcess(MovementContext context) {
		DeployerFakePlayer player = getPlayer(context);
		if (player == null)
			return;
		Inventory inv = player.getInventory();
		FilterItemStack filter = context.getFilterFromBE();

		// Create walks inv.armor / offhand / items; 26.1.2 exposes them as one slot range
		for (int i = 0; i < inv.getContainerSize(); ++i) {
			ItemStack itemstack = inv.getItem(i);
			if (itemstack.isEmpty())
				continue;

			if (i == inv.getSelectedSlot() && filter.test(context.world, itemstack))
				continue;

			collectOrDropItem(context, itemstack);
			inv.setItem(i, ItemStack.EMPTY);
		}
	}

	@Override
	public void writeExtraData(MovementContext context) {
		DeployerFakePlayer player = getPlayer(context);
		if (player == null)
			return;
		context.data.store("HeldItem", ItemStack.OPTIONAL_CODEC, ops(context.world), player.getMainHandItem());
	}

	private DeployerFakePlayer getPlayer(MovementContext context) {
		if (!(context.temporaryData instanceof DeployerFakePlayer) && context.world instanceof ServerLevel serverLevel) {
			UUID owner = context.blockEntityData.read("Owner", UUIDUtil.CODEC)
				.orElse(null);
			DeployerFakePlayer deployerFakePlayer = new DeployerFakePlayer(serverLevel, owner);
			loadInventory(context, deployerFakePlayer.getInventory());
			context.data.read("HeldItem", ItemStack.OPTIONAL_CODEC, ops(context.world))
				.ifPresent(stack -> deployerFakePlayer.setItemInHand(InteractionHand.MAIN_HAND, stack));
			context.blockEntityData.remove("Inventory");
			context.temporaryData = deployerFakePlayer;
		}
		return (DeployerFakePlayer) context.temporaryData;
	}

	/** The deployer block entity's "Inventory" (slot list) into the fake player, as DeployerBlockEntity loads it. */
	private static void loadInventory(MovementContext context, Inventory inventory) {
		List<ItemStackWithSlot> slots = context.blockEntityData
			.read("Inventory", ItemStackWithSlot.CODEC.listOf(), ops(context.world))
			.orElse(List.of());
		inventory.clearContent();
		for (ItemStackWithSlot slot : slots)
			if (slot.isValidInContainer(inventory.getContainerSize()))
				inventory.setItem(slot.slot(), slot.stack());
	}

	/** The fake player's inventory back into "Inventory", read by the deployer block entity after disassembly. */
	private static void saveInventory(MovementContext context, Inventory inventory) {
		List<ItemStackWithSlot> slots = new ArrayList<>();
		for (int i = 0; i < inventory.getContainerSize(); i++) {
			ItemStack stack = inventory.getItem(i);
			if (!stack.isEmpty())
				slots.add(new ItemStackWithSlot(i, stack));
		}
		context.blockEntityData.store("Inventory", ItemStackWithSlot.CODEC.listOf(), ops(context.world), slots);
	}

	private static RegistryOps<Tag> ops(Level level) {
		return level.registryAccess()
			.createSerializationContext(NbtOps.INSTANCE);
	}

	private Mode getMode(MovementContext context) {
		return NBTHelper.readEnum(context.blockEntityData, "Mode", Mode.class);
	}

	@Override
	public boolean disableBlockEntityRendering() {
		return true;
	}
}
