package com.simibubi.create.content.processing.basin;

import java.util.HashMap;
import java.util.Map;

import com.simibubi.create.api.behaviour.movement.MovementBehaviour;
import com.simibubi.create.content.contraptions.behaviour.MovementContext;

import net.minecraft.core.Direction;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.util.ProblemReporter;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.storage.TagValueInput;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.TagValueOutput;
import net.minecraft.world.phys.Vec3;

import net.neoforged.neoforge.items.ItemStackHandler;

/**
 * Port of Create's BasinMovementBehaviour: a basin on a contraption that is turned upside down dumps its items.
 * <p>
 * Port changes: the basin's inventories live in {@code context.blockEntityData} as the {@code ValueOutput} children
 * {@code InputItems} / {@code OutputItems} that {@code BasinBlockEntity} writes in 26.1.2, so they are read and written
 * through {@code TagValueInput} / {@code TagValueOutput} instead of {@code ItemStackHandler.deserializeNBT}; the
 * handler size comes from the stored {@code Size}. The client copy is refreshed with
 * {@code BasinBlockEntity.readOnlyItems} (added by this stage's apply.py).
 */
public class BasinMovementBehaviour implements MovementBehaviour {
	public Map<String, ItemStackHandler> getOrReadInventory(MovementContext context) {
		Map<String, ItemStackHandler> map = new HashMap<>();
		map.put("InputItems", new ItemStackHandler(9));
		map.put("OutputItems", new ItemStackHandler(8));
		ValueInput input =
			TagValueInput.create(ProblemReporter.DISCARDING, context.world.registryAccess(), context.blockEntityData);
		map.forEach((s, h) -> h.deserialize(input.childOrEmpty(s)));
		return map;
	}

	@Override
	public void tick(MovementContext context) {
		MovementBehaviour.super.tick(context);
		if (context.temporaryData == null || (boolean) context.temporaryData) {
			Vec3 facingVec = context.rotation.apply(Vec3.atLowerCornerOf(Direction.UP.getUnitVec3i()));
			facingVec.normalize();
			if (Direction.getApproximateNearest(facingVec.x, facingVec.y, facingVec.z) == Direction.DOWN)
				dump(context, facingVec);
		}
	}

	private void dump(MovementContext context, Vec3 facingVec) {
		getOrReadInventory(context).forEach((key, itemStackHandler) -> {
			for (int i = 0; i < itemStackHandler.getSlots(); i++) {
				if (itemStackHandler.getStackInSlot(i)
					.isEmpty())
					continue;
				ItemEntity itemEntity = new ItemEntity(context.world, context.position.x, context.position.y,
					context.position.z, itemStackHandler.getStackInSlot(i));
				itemEntity.setDeltaMovement(facingVec.scale(.05));
				context.world.addFreshEntity(itemEntity);
				itemStackHandler.setStackInSlot(i, ItemStack.EMPTY);
			}
			TagValueOutput output =
				TagValueOutput.createWithContext(ProblemReporter.DISCARDING, context.world.registryAccess());
			itemStackHandler.serialize(output);
			CompoundTag tag = output.buildResult();
			context.blockEntityData.put(key, tag);
		});
		// FIXME (Create): why are we setting client-side data here?
		if (context.contraption.entity.level().isClientSide()) {
			BlockEntity blockEntity = context.contraption.getBlockEntityClientSide(context.localPos);
			if (blockEntity instanceof BasinBlockEntity basin)
				basin.readOnlyItems(context.blockEntityData, context.world.registryAccess());
		}
		context.temporaryData = false; // did already dump, so can't anymore
	}
}
