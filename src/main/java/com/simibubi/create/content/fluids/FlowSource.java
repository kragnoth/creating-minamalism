package com.simibubi.create.content.fluids;

import java.lang.ref.WeakReference;
import java.util.function.Predicate;

import org.jspecify.annotations.Nullable;

import com.simibubi.create.foundation.blockEntity.behaviour.BlockEntityBehaviour;
import com.simibubi.create.foundation.lib.math.BlockFace;

import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.neoforged.neoforge.capabilities.BlockCapabilityCache;
import net.neoforged.neoforge.capabilities.Capabilities;
import net.neoforged.neoforge.fluids.FluidStack;
import net.neoforged.neoforge.transfer.ResourceHandler;
import net.neoforged.neoforge.transfer.fluid.FluidResource;
import net.neoforged.neoforge.transfer.transaction.Transaction;

/**
 * Port of Create's FlowSource: what is on the other side of a pipe connection (a fluid handler, another pipe, an
 * open end, or nothing).
 * <p>
 * 26.1.2: handlers are transfer API {@code ResourceHandler<FluidResource>}s, cached with NeoForge's
 * {@link BlockCapabilityCache} on the server (Create's {@code ICapabilityProvider} wrapper is not needed);
 * {@link #provideFluid} simulates a 1 mB extraction in a transaction that is never committed.
 */
public abstract class FlowSource {

	BlockFace location;

	public FlowSource(BlockFace location) {
		this.location = location;
	}

	public FluidStack provideFluid(Predicate<FluidStack> extractionPredicate) {
		ResourceHandler<FluidResource> tank = provideHandler();
		if (tank == null)
			return FluidStack.EMPTY;
		for (int i = 0; i < tank.size(); i++) {
			FluidResource contained = tank.getResource(i);
			if (contained.isEmpty())
				continue;
			FluidStack candidate = contained.toStack(1);
			if (!extractionPredicate.test(candidate))
				continue;
			try (Transaction transaction = Transaction.openRoot()) {
				if (tank.extract(i, contained, 1, transaction) == 1)
					return candidate;
			}
		}
		return FluidStack.EMPTY;
	}

	// Layer III. PFIs need active attention to prevent them from disengaging early
	public void keepAlive() {}

	public abstract boolean isEndpoint();

	public void manageSource(Level world, BlockEntity networkBE) {}

	public void whileFlowPresent(Level world, boolean pulling) {}

	public @Nullable ResourceHandler<FluidResource> provideHandler() {
		return null;
	}

	public static class FluidHandler extends FlowSource {
		@Nullable BlockCapabilityCache<ResourceHandler<FluidResource>, @Nullable Direction> fluidHandlerCache;

		public FluidHandler(BlockFace location) {
			super(location);
		}

		@Override
		public void manageSource(Level level, BlockEntity networkBE) {
			if (fluidHandlerCache != null || !(level instanceof ServerLevel serverLevel))
				return;
			BlockEntity blockEntity = level.getBlockEntity(location.getConnectedPos());
			if (blockEntity == null)
				return;
			fluidHandlerCache = BlockCapabilityCache.create(Capabilities.Fluid.BLOCK, serverLevel,
				blockEntity.getBlockPos(), location.getOppositeFace(), () -> !networkBE.isRemoved(),
				() -> fluidHandlerCache = null);
		}

		@Override
		public @Nullable ResourceHandler<FluidResource> provideHandler() {
			return fluidHandlerCache == null ? null : fluidHandlerCache.getCapability();
		}

		@Override
		public boolean isEndpoint() {
			return true;
		}
	}

	public static class OtherPipe extends FlowSource {
		@Nullable WeakReference<FluidTransportBehaviour> cached;

		public OtherPipe(BlockFace location) {
			super(location);
		}

		@Override
		public void manageSource(Level world, BlockEntity networkBE) {
			if (cached != null && cached.get() != null && !cached.get().blockEntity.isRemoved())
				return;
			cached = null;
			FluidTransportBehaviour fluidTransportBehaviour =
				BlockEntityBehaviour.get(world, location.getConnectedPos(), FluidTransportBehaviour.TYPE);
			if (fluidTransportBehaviour != null)
				cached = new WeakReference<>(fluidTransportBehaviour);
		}

		@Override
		public FluidStack provideFluid(Predicate<FluidStack> extractionPredicate) {
			if (cached == null || cached.get() == null)
				return FluidStack.EMPTY;
			FluidTransportBehaviour behaviour = cached.get();
			FluidStack providedOutwardFluid = behaviour.getProvidedOutwardFluid(location.getOppositeFace());
			return extractionPredicate.test(providedOutwardFluid) ? providedOutwardFluid : FluidStack.EMPTY;
		}

		@Override
		public boolean isEndpoint() {
			return false;
		}

	}

	public static class Blocked extends FlowSource {

		public Blocked(BlockFace location) {
			super(location);
		}

		@Override
		public boolean isEndpoint() {
			return false;
		}

	}

}
