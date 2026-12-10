package com.simibubi.create.content.kinetics.belt.transport;

import java.util.Random;

import org.jspecify.annotations.Nullable;

import com.simibubi.create.api.registry.CreateBuiltInRegistries;
import com.simibubi.create.content.kinetics.belt.BeltHelper;
import com.simibubi.create.content.kinetics.fan.processing.AllFanProcessingTypes;
import com.simibubi.create.content.kinetics.fan.processing.FanProcessingType;

import net.minecraft.core.Direction;
import net.minecraft.resources.Identifier;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;

/**
 * Port of Create's TransportedItemStack: an item stack moving across a belt or sitting on a depot, with its position,
 * side offset, angle and fan processing progress.
 * <p>
 * 26.1.2: {@code serializeNBT} / {@code read} became {@link #write(ValueOutput)} / {@link #read(ValueInput)} with
 * the same keys. Package items are not ported.
 */
public class TransportedItemStack implements Comparable<TransportedItemStack> {

	private static Random R = new Random();

	public ItemStack stack;
	public float beltPosition;
	public float sideOffset;
	public int angle;
	public int insertedAt;
	public Direction insertedFrom;
	public boolean locked;
	public boolean lockedExternally;

	public float prevBeltPosition;
	public float prevSideOffset;

	public @Nullable FanProcessingType processedBy;
	public int processingTime;

	public TransportedItemStack(ItemStack stack) {
		this.stack = stack;
		boolean centered = BeltHelper.isItemUpright(stack);
		angle = centered ? 180 : R.nextInt(360);
		sideOffset = prevSideOffset = getTargetSideOffset();
		insertedFrom = Direction.UP;
	}

	public float getTargetSideOffset() {
		return (angle - 180) / (360 * 3f);
	}

	@Override
	public int compareTo(TransportedItemStack o) {
		return beltPosition < o.beltPosition ? 1 : beltPosition > o.beltPosition ? -1 : 0;
	}

	public TransportedItemStack getSimilar() {
		TransportedItemStack copy = new TransportedItemStack(stack.copy());
		copy.beltPosition = beltPosition;
		copy.insertedAt = insertedAt;
		copy.insertedFrom = insertedFrom;
		copy.prevBeltPosition = prevBeltPosition;
		copy.prevSideOffset = prevSideOffset;
		copy.processedBy = processedBy;
		copy.processingTime = processingTime;
		return copy;
	}

	public TransportedItemStack copy() {
		TransportedItemStack copy = getSimilar();
		copy.angle = angle;
		copy.sideOffset = sideOffset;
		return copy;
	}

	/** Create: serializeNBT. */
	public void write(ValueOutput nbt) {
		if (!stack.isEmpty())
			nbt.store("Item", ItemStack.CODEC, stack);
		nbt.putFloat("Pos", beltPosition);
		nbt.putFloat("PrevPos", prevBeltPosition);
		nbt.putFloat("Offset", sideOffset);
		nbt.putFloat("PrevOffset", prevSideOffset);
		nbt.putInt("InSegment", insertedAt);
		nbt.putInt("Angle", angle);
		nbt.putInt("InDirection", insertedFrom.get3DDataValue());

		if (processedBy != null) {
			Identifier key = CreateBuiltInRegistries.FAN_PROCESSING_TYPE.getKey(processedBy);
			if (key == null)
				throw new IllegalArgumentException("Could not get id for FanProcessingType " + processedBy + "!");

			nbt.putString("FanProcessingType", key.toString());
			nbt.putInt("FanProcessingTime", processingTime);
		}

		if (locked)
			nbt.putBoolean("Locked", locked);
		if (lockedExternally)
			nbt.putBoolean("LockedExternally", lockedExternally);
	}

	public static TransportedItemStack read(ValueInput nbt) {
		TransportedItemStack stack = new TransportedItemStack(nbt.read("Item", ItemStack.CODEC)
			.orElse(ItemStack.EMPTY));
		stack.beltPosition = nbt.getFloatOr("Pos", 0);
		stack.prevBeltPosition = nbt.getFloatOr("PrevPos", 0);
		stack.sideOffset = nbt.getFloatOr("Offset", 0);
		stack.prevSideOffset = nbt.getFloatOr("PrevOffset", 0);
		stack.insertedAt = nbt.getIntOr("InSegment", 0);
		stack.angle = nbt.getIntOr("Angle", 0);
		stack.insertedFrom = Direction.from3DDataValue(nbt.getIntOr("InDirection", 0));
		stack.locked = nbt.getBooleanOr("Locked", false);
		stack.lockedExternally = nbt.getBooleanOr("LockedExternally", false);

		String type = nbt.getStringOr("FanProcessingType", "");
		if (!type.isEmpty()) {
			stack.processedBy = AllFanProcessingTypes.parseLegacy(type);
			stack.processingTime = nbt.getIntOr("FanProcessingTime", 0);
		}

		return stack;
	}

	public void clearFanProcessingData() {
		processedBy = null;
		processingTime = 0;
	}
}
