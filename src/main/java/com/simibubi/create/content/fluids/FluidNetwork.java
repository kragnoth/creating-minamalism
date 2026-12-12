package com.simibubi.create.content.fluids;

import java.lang.ref.WeakReference;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Iterator;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.function.Supplier;

import org.jspecify.annotations.Nullable;

import com.simibubi.create.content.fluids.PipeConnection.Flow;
import com.simibubi.create.foundation.blockEntity.behaviour.BlockEntityBehaviour;
import com.simibubi.create.foundation.lib.data.Pair;
import com.simibubi.create.foundation.lib.math.BlockFace;
import com.simibubi.create.foundation.utility.Iterate;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.level.Level;
import net.neoforged.neoforge.fluids.FluidStack;
import net.neoforged.neoforge.transfer.ResourceHandler;
import net.neoforged.neoforge.transfer.fluid.FluidResource;
import net.neoforged.neoforge.transfer.transaction.Transaction;

/**
 * Port of Create's FluidNetwork (layer III): starting at a pipe end facing a fluid source, walks the completed
 * flows to find every endpoint the fluid reaches, then moves up to {@code transferSpeed} mB per tick from the source
 * into those endpoints, split evenly.
 * <p>
 * 26.1.2: Create drains and fills twice (SIMULATE to find out how much fits, then EXECUTE). Here both passes are one
 * transaction each: the first is never committed and only measures, the second moves exactly that amount and is
 * committed. Inserting into the same handler twice (several pipe ends into one tank) is accounted for by the
 * transaction itself, so Create's per-handler accumulation is not needed.
 */
public class FluidNetwork {

	private static final int CYCLES_PER_TICK = 16;

	Level world;
	BlockFace start;

	Supplier<@Nullable ResourceHandler<FluidResource>> sourceSupplier;
	@Nullable ResourceHandler<FluidResource> source = null;
	int transferSpeed;

	int pauseBeforePropagation;
	List<BlockFace> queued;
	Set<Pair<BlockFace, PipeConnection>> frontier;
	Set<BlockPos> visited;
	FluidStack fluid;
	List<Pair<BlockFace, FlowSource>> targets;
	Map<BlockPos, WeakReference<FluidTransportBehaviour>> cache;

	public FluidNetwork(Level world, BlockFace location,
		Supplier<@Nullable ResourceHandler<FluidResource>> sourceSupplier) {
		this.world = world;
		this.start = location;
		this.sourceSupplier = sourceSupplier;
		this.fluid = FluidStack.EMPTY;
		this.frontier = new HashSet<>();
		this.visited = new HashSet<>();
		this.targets = new ArrayList<>();
		this.cache = new HashMap<>();
		this.queued = new ArrayList<>();
		reset();
	}

	public void tick() {
		if (pauseBeforePropagation > 0) {
			pauseBeforePropagation--;
			return;
		}

		for (int cycle = 0; cycle < CYCLES_PER_TICK; cycle++) {
			boolean shouldContinue = false;
			for (Iterator<BlockFace> iterator = queued.iterator(); iterator.hasNext();) {
				BlockFace blockFace = iterator.next();
				if (!isPresent(blockFace))
					continue;
				PipeConnection pipeConnection = get(blockFace);
				if (pipeConnection != null) {
					if (blockFace.equals(start))
						transferSpeed = (int) Math.max(1, pipeConnection.pressure.get(true) / 2f);
					frontier.add(Pair.of(blockFace, pipeConnection));
				}
				iterator.remove();
			}

			for (Iterator<Pair<BlockFace, PipeConnection>> iterator = frontier.iterator(); iterator.hasNext();) {
				Pair<BlockFace, PipeConnection> pair = iterator.next();
				BlockFace blockFace = pair.getFirst();
				PipeConnection pipeConnection = pair.getSecond();

				if (!pipeConnection.hasFlow())
					continue;

				Flow flow = pipeConnection.flow.get();
				if (!fluid.isEmpty() && !FluidStack.isSameFluidSameComponents(flow.fluid, fluid)) {
					iterator.remove();
					continue;
				}
				if (!flow.inbound) {
					if (pipeConnection.comparePressure() >= 0)
						iterator.remove();
					continue;
				}
				if (!flow.complete)
					continue;

				if (fluid.isEmpty())
					fluid = flow.fluid;

				boolean canRemove = true;
				for (Direction side : Iterate.directions) {
					if (side == blockFace.getFace())
						continue;
					BlockFace adjacentLocation = new BlockFace(blockFace.getPos(), side);
					PipeConnection adjacent = get(adjacentLocation);
					if (adjacent == null)
						continue;
					if (!adjacent.hasFlow()) {
						// Branch could potentially still appear
						if (adjacent.hasPressure() && adjacent.pressure.getSecond() > 0)
							canRemove = false;
						continue;
					}
					Flow outFlow = adjacent.flow.get();
					if (outFlow.inbound) {
						if (adjacent.comparePressure() > 0)
							canRemove = false;
						continue;
					}
					if (!outFlow.complete) {
						canRemove = false;
						continue;
					}

					// Give pipe end a chance to init connections
					if (adjacent.source.isEmpty() && !adjacent.determineSource(world, blockFace.getPos())) {
						canRemove = false;
						continue;
					}

					if (adjacent.source.isPresent() && adjacent.source.get()
						.isEndpoint()) {
						targets.add(Pair.of(adjacentLocation, adjacent.source.get()));
						continue;
					}

					if (visited.add(adjacentLocation.getConnectedPos())) {
						queued.add(adjacentLocation.getOpposite());
						shouldContinue = true;
					}
				}
				if (canRemove)
					iterator.remove();
			}
			if (!shouldContinue)
				break;
		}

		if (source == null)
			source = sourceSupplier.get();
		if (source == null)
			return;

		if (targets.isEmpty())
			return;
		for (Pair<BlockFace, FlowSource> pair : targets) {
			if (pair.getSecond() != null && world.getGameTime() % 40 != 0)
				continue;
			PipeConnection pipeConnection = get(pair.getFirst());
			if (pipeConnection == null)
				continue;
			pipeConnection.source.ifPresent(fs -> {
				if (fs.isEndpoint())
					pair.setSecond(fs);
			});
		}

		// Refresh the source handler: capability caches hand out the current one
		source = sourceSupplier.get();
		if (source == null)
			return;

		int measured = transfer(transferSpeed, false);
		if (measured > 0)
			transfer(measured, true);
	}

	/**
	 * Moves up to {@code amount} of the network's fluid from the source into the targets, in one transaction.
	 *
	 * @return how much went into the targets (committed only if {@code commit})
	 */
	private int transfer(int amount, boolean commit) {
		ResourceHandler<FluidResource> sourceCap = source;
		if (sourceCap == null || amount <= 0 || fluid.isEmpty())
			return 0;
		FluidResource resource = FluidResource.of(fluid);

		try (Transaction transaction = Transaction.openRoot()) {
			int extracted = sourceCap.extract(resource, amount, transaction);
			if (extracted <= 0)
				return 0;

			int remaining = extracted;
			List<Pair<BlockFace, FlowSource>> availableOutputs = new ArrayList<>(targets);
			while (!availableOutputs.isEmpty() && remaining > 0) {
				int dividedTransfer = remaining / availableOutputs.size();
				int remainder = remaining % availableOutputs.size();

				for (Iterator<Pair<BlockFace, FlowSource>> iterator = availableOutputs.iterator(); iterator.hasNext();) {
					Pair<BlockFace, FlowSource> pair = iterator.next();
					int toTransfer = dividedTransfer;
					if (remainder > 0) {
						toTransfer++;
						remainder--;
					}

					if (remaining <= 0)
						break;
					FlowSource target = pair.getSecond();
					ResourceHandler<FluidResource> targetHandler = target == null ? null : target.provideHandler();
					if (targetHandler == null) {
						iterator.remove();
						continue;
					}

					int fill = toTransfer <= 0 ? 0 : targetHandler.insert(resource, toTransfer, transaction);
					remaining -= fill;
					if (fill < toTransfer)
						iterator.remove();
				}
			}

			int moved = extracted - remaining;
			if (moved <= 0)
				return 0;
			if (commit) {
				if (remaining > 0)
					return 0; // should not happen: the measuring pass decided the amount
				transaction.commit();
			}
			return moved;
		}
	}

	public void reset() {
		frontier.clear();
		visited.clear();
		targets.clear();
		queued.clear();
		fluid = FluidStack.EMPTY;
		queued.add(start);
		pauseBeforePropagation = 2;
	}

	private @Nullable PipeConnection get(BlockFace location) {
		BlockPos pos = location.getPos();
		FluidTransportBehaviour fluidTransfer = getFluidTransfer(pos);
		if (fluidTransfer == null)
			return null;
		return fluidTransfer.getConnection(location.getFace());
	}

	private boolean isPresent(BlockFace location) {
		return world.isLoaded(location.getPos());
	}

	private @Nullable FluidTransportBehaviour getFluidTransfer(BlockPos pos) {
		WeakReference<FluidTransportBehaviour> weakReference = cache.get(pos);
		FluidTransportBehaviour behaviour = weakReference != null ? weakReference.get() : null;
		if (behaviour != null && behaviour.blockEntity.isRemoved())
			behaviour = null;
		if (behaviour == null) {
			behaviour = BlockEntityBehaviour.get(world, pos, FluidTransportBehaviour.TYPE);
			if (behaviour != null)
				cache.put(pos, new WeakReference<>(behaviour));
		}
		return behaviour;
	}

}
