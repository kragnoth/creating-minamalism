package com.simibubi.create.content.processing.recipe;

import java.util.function.Consumer;

import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import net.neoforged.neoforge.transfer.item.ItemResource;
import net.neoforged.neoforge.transfer.item.ItemStacksResourceHandler;
import net.neoforged.neoforge.transfer.transaction.TransactionContext;

/**
 * Port of Create's ProcessingInventory: 32 slots where slot 0 is the input of a processing machine (the crushing
 * wheel controller) and the others hold its results, with the processing state ({@link #remainingTime},
 * {@link #recipeDuration}, {@link #appliedRecipe}).
 * <p>
 * Same rules as Create: only an empty inventory accepts an item and only into slot 0; nothing can be extracted
 * through the handler (the owner reads and writes the slots itself with {@link #getStack} / {@link #setStack});
 * {@link #callback} runs when an item has been inserted from outside (never for the owner's own writes).
 * <p>
 * 26.1.2: NeoForge's {@code ItemStackHandler} became the transfer API; {@code onContentsChanged} runs after a
 * transaction commits (and synchronously for {@link #setStack}, which is why internal writes are flagged), the
 * NBT (de)serialization became {@code ValueOutput} / {@code ValueInput} with the same extra keys
 * ({@code ProcessingTime}, {@code RecipeTime}, {@code AppliedRecipe}) next to the stacks.
 */
public class ProcessingInventory extends ItemStacksResourceHandler {

	public float remainingTime;
	public float recipeDuration;
	public boolean appliedRecipe;
	public Consumer<ItemStack> callback;
	private boolean limit;
	private boolean internalWrite;

	public ProcessingInventory(Consumer<ItemStack> callback) {
		super(32);
		this.callback = callback;
	}

	public ProcessingInventory withSlotLimit(boolean limit) {
		this.limit = limit;
		return this;
	}

	@Override
	protected int getCapacity(int index, ItemResource resource) {
		return !limit ? super.getCapacity(index, resource) : 1;
	}

	public ItemStack getStack(int index) {
		return stacks.get(index)
			.copy();
	}

	public void setStack(int index, ItemStack stack) {
		internalWrite = true;
		try {
			set(index, ItemResource.of(stack), stack.isEmpty() ? 0 : stack.getCount());
		} finally {
			internalWrite = false;
		}
	}

	public void clear() {
		for (int i = 0; i < size(); i++)
			setStack(i, ItemStack.EMPTY);
		remainingTime = 0;
		recipeDuration = 0;
		appliedRecipe = false;
	}

	public boolean isEmpty() {
		for (ItemStack stack : stacks)
			if (!stack.isEmpty())
				return false;
		return true;
	}

	@Override
	public boolean isValid(int index, ItemResource resource) {
		return index == 0 && isEmpty();
	}

	@Override
	protected void onContentsChanged(int index, ItemStack previousContents) {
		if (internalWrite || index != 0)
			return;
		if (stacks.get(0)
			.isEmpty() || !previousContents.isEmpty())
			return;
		callback.accept(getStack(0));
	}

	@Override
	public int extract(int index, ItemResource resource, int amount, TransactionContext transaction) {
		return 0;
	}

	@Override
	public int extract(ItemResource resource, int amount, TransactionContext transaction) {
		return 0;
	}

	@Override
	public void serialize(ValueOutput output) {
		super.serialize(output);
		output.putFloat("ProcessingTime", remainingTime);
		output.putFloat("RecipeTime", recipeDuration);
		output.putBoolean("AppliedRecipe", appliedRecipe);
	}

	@Override
	public void deserialize(ValueInput input) {
		remainingTime = input.getFloatOr("ProcessingTime", 0);
		recipeDuration = input.getFloatOr("RecipeTime", 0);
		appliedRecipe = input.getBooleanOr("AppliedRecipe", false);
		super.deserialize(input);
		if (isEmpty())
			appliedRecipe = false;
	}

}
