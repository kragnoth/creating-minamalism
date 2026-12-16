package com.simibubi.create.content.fluids.hosePulley;

import java.util.function.Supplier;

import com.simibubi.create.content.fluids.transfer.FluidDrainingBehaviour;
import com.simibubi.create.content.fluids.transfer.FluidFillingBehaviour;
import com.simibubi.create.foundation.fluid.FluidHelper;

import net.minecraft.core.BlockPos;
import net.minecraft.world.level.material.Fluid;
import net.neoforged.neoforge.fluids.FluidStack;
import net.neoforged.neoforge.transfer.ResourceHandler;
import net.neoforged.neoforge.transfer.fluid.FluidResource;
import net.neoforged.neoforge.transfer.transaction.SnapshotJournal;
import net.neoforged.neoforge.transfer.transaction.TransactionContext;

/**
 * Create's HosePulleyFluidHandler (an {@code IFluidHandler} over a 1500 mB {@code SmartFluidTank}) on the transfer API.
 * <p>
 * Same rules as Create: filling past 1000 mB deposits a source block at the hose end, draining below 1000 mB pulls
 * the next source block into the internal tank, and while the tank is empty the handler shows the fluid it could pull.
 * Insertions and extractions change only the journaled {@link #tank} and the pending world actions; the world is
 * changed in {@link Journal#onRootCommit}, so simulations (pumps probe every tick) leave the world alone. At most one
 * block is deposited or pulled per transaction, as Create does once per {@code fill} / {@code drain} call.
 */
public class HosePulleyFluidHandler implements ResourceHandler<FluidResource> {

	static final int CAPACITY = 1500;
	static final int BLOCK = 1000;

	private final FluidFillingBehaviour filler;
	private final FluidDrainingBehaviour drainer;
	private final Supplier<BlockPos> rootPosGetter;
	private final Supplier<Boolean> predicate;
	private final Runnable onChanged;

	FluidStack tank = FluidStack.EMPTY;
	/** Fluid to place at the hose end on commit (null: none). */
	Fluid pendingDeposit;
	/** Pull a block from the world on commit. */
	boolean pendingPull;
	private final Journal journal = new Journal();

	public HosePulleyFluidHandler(FluidFillingBehaviour filler, FluidDrainingBehaviour drainer,
		Supplier<BlockPos> rootPosGetter, Supplier<Boolean> predicate, Runnable onChanged) {
		this.filler = filler;
		this.drainer = drainer;
		this.rootPosGetter = rootPosGetter;
		this.predicate = predicate;
		this.onChanged = onChanged;
	}

	public FluidStack getTank() {
		return tank;
	}

	public void setTank(FluidStack stack) {
		tank = stack;
	}

	/**
	 * Create: getFluidInTank shows the drainable world fluid while the tank is empty.
	 * <p>
	 * Create's pumps probe with {@code drain(1, SIMULATE)} of any fluid, and that probe's {@code pullNext} call is what
	 * starts the drainer's search (until then {@code getDrainableFluid} is empty). Pipes on the transfer API only
	 * extract a resource they can see, so the probe happens here: no search, no visible fluid, no extraction.
	 */
	private FluidStack visible() {
		if (!tank.isEmpty() || pendingPull)
			return tank;
		BlockPos pos = rootPosGetter.get();
		FluidStack drainable = drainer.getDrainableFluid(pos);
		if (drainable.isEmpty() && predicate.get())
			drainer.pullNext(pos, true);
		return drainable;
	}

	@Override
	public int size() {
		return 1;
	}

	@Override
	public FluidResource getResource(int index) {
		return FluidResource.of(visible());
	}

	@Override
	public long getAmountAsLong(int index) {
		return visible().getAmount();
	}

	@Override
	public long getCapacityAsLong(int index, FluidResource resource) {
		return CAPACITY;
	}

	@Override
	public boolean isValid(int index, FluidResource resource) {
		return FluidHelper.hasBlockState(resource.getFluid());
	}

	@Override
	public int insert(int index, FluidResource resource, int amount, TransactionContext transaction) {
		if (resource.isEmpty() || amount <= 0)
			return 0;
		if (!tank.isEmpty() && !resource.matches(tank))
			return 0;
		if (!FluidHelper.hasBlockState(resource.getFluid()))
			return 0;

		int held = tank.getAmount();
		boolean deposit = pendingDeposit == null && predicate.get() && held + amount >= BLOCK
			&& filler.tryDeposit(resource.getFluid(), rootPosGetter.get(), true);
		int room = CAPACITY - held + (deposit ? BLOCK : 0);
		int accepted = Math.min(amount, room);
		if (accepted <= 0)
			return 0;

		journal.updateSnapshots(transaction);
		int after = held + accepted - (deposit ? BLOCK : 0);
		tank = after <= 0 ? FluidStack.EMPTY : resource.toStack(after);
		if (deposit)
			pendingDeposit = resource.getFluid();
		return accepted;
	}

	@Override
	public int extract(int index, FluidResource resource, int amount, TransactionContext transaction) {
		if (resource.isEmpty() || amount <= 0)
			return 0;
		if (!tank.isEmpty() && !resource.matches(tank))
			return 0;
		if (tank.getAmount() >= BLOCK || pendingPull)
			return drainTank(amount, transaction);

		// Create's order: pullNext runs even when nothing is drainable yet (it starts and advances the search)
		BlockPos pos = rootPosGetter.get();
		FluidStack returned = drainer.getDrainableFluid(pos);
		if (!predicate.get() || !drainer.pullNext(pos, true))
			return drainTank(amount, transaction);
		if (returned.isEmpty() || !tank.isEmpty() && !FluidStack.isSameFluidSameComponents(tank, returned))
			return drainTank(amount, transaction);
		if (!resource.matches(returned))
			return 0;

		journal.updateSnapshots(transaction);
		int available = BLOCK + tank.getAmount();
		int drained = Math.min(amount, available);
		tank = available - drained <= 0 ? FluidStack.EMPTY : returned.copyWithAmount(available - drained);
		pendingPull = true;
		return drained;
	}

	private int drainTank(int amount, TransactionContext transaction) {
		int drained = Math.min(amount, tank.getAmount());
		if (drained <= 0)
			return 0;
		journal.updateSnapshots(transaction);
		tank = tank.getAmount() - drained <= 0 ? FluidStack.EMPTY : tank.copyWithAmount(tank.getAmount() - drained);
		return drained;
	}

	private record State(FluidStack tank, Fluid pendingDeposit, boolean pendingPull) {
	}

	private class Journal extends SnapshotJournal<State> {

		@Override
		protected State createSnapshot() {
			return new State(tank.copy(), pendingDeposit, pendingPull);
		}

		@Override
		protected void revertToSnapshot(State snapshot) {
			tank = snapshot.tank();
			pendingDeposit = snapshot.pendingDeposit();
			pendingPull = snapshot.pendingPull();
		}

		@Override
		protected void onRootCommit(State originalState) {
			BlockPos pos = rootPosGetter.get();
			if (pendingDeposit != null) {
				Fluid fluid = pendingDeposit;
				pendingDeposit = null;
				if (filler.tryDeposit(fluid, pos, false))
					drainer.counterpartActed();
			}
			if (pendingPull) {
				pendingPull = false;
				if (drainer.pullNext(pos, false))
					filler.counterpartActed();
			}
			onChanged.run();
		}
	}
}
