package com.simibubi.create.content.kinetics.fan.processing;

import java.util.ArrayList;
import java.util.List;

import com.simibubi.create.api.registry.CreateBuiltInRegistries;
import com.simibubi.create.content.kinetics.belt.behaviour.TransportedItemStackHandlerBehaviour.TransportedResult;
import com.simibubi.create.content.kinetics.belt.transport.TransportedItemStack;
import com.simibubi.create.infrastructure.config.AllConfigs;

import net.minecraft.nbt.CompoundTag;
import net.minecraft.resources.Identifier;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;

/**
 * Port of Create's FanProcessing for item entities (the belt / depot variant waits for Create's transported item
 * behaviour). Progress lives in the entity's persistent data under {@code CreateData.Processing} as in Create.
 * 26.1.2: CompoundTag getters return Optionals / take defaults.
 */
public class FanProcessing {

	public static boolean canProcess(ItemEntity entity, FanProcessingType type) {
		CompoundTag createData = entity.getPersistentData()
			.getCompound("CreateData")
			.orElse(null);
		if (createData != null) {
			CompoundTag processing = createData.getCompound("Processing")
				.orElse(null);
			if (processing != null) {
				if (AllFanProcessingTypes.parseLegacy(processing.getStringOr("Type", "")) != type)
					return type.canProcess(entity.getItem(), entity.level());
				int time = processing.getIntOr("Time", 0);
				if (time >= 0)
					return true;
				if (time == -1)
					return false;
			}
		}
		return type.canProcess(entity.getItem(), entity.level());
	}

	public static boolean applyProcessing(ItemEntity entity, FanProcessingType type) {
		if (decrementProcessingTime(entity, type) != 0)
			return false;
		List<ItemStack> stacks = type.process(entity.getItem(), entity.level());
		if (stacks == null)
			return false;
		if (stacks.isEmpty()) {
			entity.discard();
			return false;
		}
		entity.setItem(stacks.remove(0));
		for (ItemStack additional : stacks) {
			ItemEntity entityIn = new ItemEntity(entity.level(), entity.getX(), entity.getY(), entity.getZ(), additional);
			entityIn.setDeltaMovement(entity.getDeltaMovement());
			entity.level()
				.addFreshEntity(entityIn);
		}
		return true;
	}

	private static int decrementProcessingTime(ItemEntity entity, FanProcessingType type) {
		CompoundTag nbt = entity.getPersistentData();
		CompoundTag createData = child(nbt, "CreateData");
		CompoundTag processing = child(createData, "Processing");

		if (!processing.contains("Type")
			|| AllFanProcessingTypes.parseLegacy(processing.getStringOr("Type", "")) != type) {
			Identifier key = CreateBuiltInRegistries.FAN_PROCESSING_TYPE.getKey(type);
			if (key == null)
				throw new IllegalArgumentException("Could not get id for FanProcessingType " + type + "!");

			processing.putString("Type", key.toString());
			int timeModifierForStackSize = ((entity.getItem()
				.getCount() - 1) / 16) + 1;
			int processingTime = (int) (AllConfigs.fanProcessingTime() * timeModifierForStackSize) + 1;
			processing.putInt("Time", processingTime);
		}

		int value = processing.getIntOr("Time", 0) - 1;
		processing.putInt("Time", value);
		return value;
	}

	private static CompoundTag child(CompoundTag parent, String key) {
		CompoundTag child = parent.getCompound(key)
			.orElse(null);
		if (child == null) {
			child = new CompoundTag();
			parent.put(key, child);
		}
		return child;
	}

	/** Create: fan processing of an item on a belt or depot (phase J). */
	public static TransportedResult applyProcessing(TransportedItemStack transported, Level world,
		FanProcessingType type) {
		TransportedResult ignore = TransportedResult.doNothing();
		if (transported.processedBy != type) {
			transported.processedBy = type;
			int timeModifierForStackSize = ((transported.stack.getCount() - 1) / 16) + 1;
			int processingTime = (int) (AllConfigs.fanProcessingTime() * timeModifierForStackSize) + 1;
			transported.processingTime = processingTime;
			if (!type.canProcess(transported.stack, world))
				transported.processingTime = -1;
			return ignore;
		}
		if (transported.processingTime == -1)
			return ignore;
		if (transported.processingTime-- > 0)
			return ignore;

		List<ItemStack> stacks = type.process(transported.stack, world);
		if (stacks == null)
			return ignore;

		List<TransportedItemStack> transportedStacks = new ArrayList<>();
		for (ItemStack additional : stacks) {
			TransportedItemStack newTransported = transported.getSimilar();
			newTransported.stack = additional.copy();
			transportedStacks.add(newTransported);
		}
		return TransportedResult.convertTo(transportedStacks);
	}

}
