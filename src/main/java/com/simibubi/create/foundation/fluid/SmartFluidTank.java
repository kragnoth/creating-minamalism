package com.simibubi.create.foundation.fluid;

import java.util.function.Consumer;

import net.neoforged.neoforge.fluids.FluidStack;
import net.neoforged.neoforge.transfer.fluid.FluidResource;
import net.neoforged.neoforge.transfer.fluid.FluidStacksResourceHandler;
import net.neoforged.neoforge.transfer.transaction.Transaction;

/**
 * Port of Create's SmartFluidTank: one tank that reports every change of its contents to a callback.
 * <p>
 * 26.1.2: NeoForge's {@code FluidTank} became the transfer API's {@link FluidStacksResourceHandler}; this keeps
 * Create's {@code FluidTank} style helpers ({@link #getFluid}, {@link #fill}, {@link #drain}, a settable capacity)
 * on top of it, with SIMULATE / EXECUTE as a root transaction that is committed or not. The callback runs when a
 * transaction commits (and directly for {@link #setFluid}).
 */
public class SmartFluidTank extends FluidStacksResourceHandler {

	private final Consumer<FluidStack> updateCallback;

	public SmartFluidTank(int capacity, Consumer<FluidStack> updateCallback) {
		super(1, capacity);
		this.updateCallback = updateCallback;
	}

	/** The contained fluid (do not modify). */
	public FluidStack getFluid() {
		return stacks.get(0);
	}

	public int getFluidAmount() {
		return getFluid().getAmount();
	}

	public int getCapacity() {
		return capacity;
	}

	public void setCapacity(int capacity) {
		this.capacity = capacity;
	}

	public int getSpace() {
		return Math.max(0, capacity - getFluidAmount());
	}

	public boolean isEmpty() {
		return getFluid().isEmpty();
	}

	public void setFluid(FluidStack stack) {
		set(0, FluidResource.of(stack), stack.getAmount());
	}

	/** Create's {@code FluidTank.fill}: how much of {@code resource} went (or would go) in. */
	public int fill(FluidStack resource, boolean simulate) {
		if (resource.isEmpty())
			return 0;
		try (Transaction transaction = Transaction.openRoot()) {
			int filled = insert(0, FluidResource.of(resource), resource.getAmount(), transaction);
			if (!simulate)
				transaction.commit();
			return filled;
		}
	}

	/** Create's {@code FluidTank.drain(int)}: up to {@code maxDrain} of whatever the tank holds. */
	public FluidStack drain(int maxDrain, boolean simulate) {
		FluidStack contained = getFluid();
		if (contained.isEmpty() || maxDrain <= 0)
			return FluidStack.EMPTY;
		return drain(contained.copyWithAmount(maxDrain), simulate);
	}

	/** Create's {@code FluidTank.drain(FluidStack)}: up to {@code resource}'s amount of exactly that fluid. */
	public FluidStack drain(FluidStack resource, boolean simulate) {
		if (resource.isEmpty())
			return FluidStack.EMPTY;
		try (Transaction transaction = Transaction.openRoot()) {
			int drained = extract(0, FluidResource.of(resource), resource.getAmount(), transaction);
			if (!simulate)
				transaction.commit();
			return drained <= 0 ? FluidStack.EMPTY : resource.copyWithAmount(drained);
		}
	}

	@Override
	protected void onContentsChanged(int index, FluidStack previousContents) {
		super.onContentsChanged(index, previousContents);
		updateCallback.accept(getFluid());
	}

}
