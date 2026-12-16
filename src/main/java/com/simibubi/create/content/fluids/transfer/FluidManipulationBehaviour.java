package com.simibubi.create.content.fluids.transfer;

import java.io.Serial;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.function.BiConsumer;
import java.util.function.Predicate;

import com.google.common.base.Predicates;
import com.simibubi.create.Create;

import net.minecraft.core.registries.Registries;
import net.minecraft.tags.TagKey;
import com.simibubi.create.foundation.blockEntity.SmartBlockEntity;
import com.simibubi.create.foundation.blockEntity.behaviour.BlockEntityBehaviour;
import com.simibubi.create.foundation.fluid.FluidHelper;
import com.simibubi.create.infrastructure.config.AllConfigs;

import com.simibubi.create.content.fluids.FluidFX;
import com.simibubi.create.foundation.lib.math.VecHelper;
import com.simibubi.create.foundation.utility.Iterate;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.Direction.Axis;
import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.levelgen.structure.BoundingBox;
import net.minecraft.world.level.material.Fluid;
import net.minecraft.world.level.material.FluidState;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import net.minecraft.world.phys.Vec3;

import net.neoforged.neoforge.fluids.FluidStack;

public abstract class FluidManipulationBehaviour extends BlockEntityBehaviour {
	/** Create: AllFluidTags.BOTTOMLESS_ALLOW / BOTTOMLESS_DENY (create:bottomless/allow, create:bottomless/deny). */
	public static final TagKey<Fluid> BOTTOMLESS_ALLOW = TagKey.create(Registries.FLUID, Create.asResource("bottomless/allow"));
	public static final TagKey<Fluid> BOTTOMLESS_DENY = TagKey.create(Registries.FLUID, Create.asResource("bottomless/deny"));

	public record BlockPosEntry(BlockPos pos, int distance) {
	}

	public static class ChunkNotLoadedException extends Exception {
		@Serial
		private static final long serialVersionUID = 1L;
	}

	BoundingBox affectedArea;
	BlockPos rootPos;
	boolean infinite;
	protected boolean counterpartActed;

	// Search
	static final int searchedPerTick = 1024;
	static final int validationTimerMin = 160;
	List<BlockPosEntry> frontier;
	Set<BlockPos> visited;

	int revalidateIn;

	public FluidManipulationBehaviour(SmartBlockEntity be) {
		super(be);
		setValidationTimer();
		infinite = false;
		visited = new HashSet<>();
		frontier = new ArrayList<>();
	}

	public boolean isInfinite() {
		return infinite;
	}

	public void counterpartActed() {
		counterpartActed = true;
	}

	protected int validationTimer() {
		int maxBlocks = maxBlocks();
		// Allow enough time for the server's infinite block threshold to be reached
		return maxBlocks < 0 ? validationTimerMin : Math.max(validationTimerMin, maxBlocks / searchedPerTick + 1);
	}

	protected int setValidationTimer() {
		return revalidateIn = validationTimer();
	}

	protected int setLongValidationTimer() {
		return revalidateIn = validationTimer() * 2;
	}

	protected int maxRange() {
		return AllConfigs.hosePulleyRange();
	}

	protected int maxBlocks() {
		return AllConfigs.hosePulleyBlockThreshold();
	}

	protected boolean fillInfinite() {
		return AllConfigs.fillInfinite();
	}

	public void reset() {
		if (affectedArea != null)
			scheduleUpdatesInAffectedArea();
		affectedArea = null;
		setValidationTimer();
		frontier.clear();
		visited.clear();
		infinite = false;
	}

	@Override
	public void destroy() {
		reset();
		super.destroy();
	}

	protected void scheduleUpdatesInAffectedArea() {
		Level world = getWorld();
		BlockPos
			.betweenClosedStream(
				new BlockPos(affectedArea.minX() - 1, affectedArea.minY() - 1, affectedArea.minZ() - 1),
				new BlockPos(affectedArea.maxX() + 1, affectedArea.maxY() + 1, affectedArea.maxZ() + 1))
			.forEach(pos -> {
				FluidState nextFluidState = world.getFluidState(pos);
				if (nextFluidState.isEmpty())
					return;
				world.scheduleTick(pos, nextFluidState.getType(), world.getRandom()
					.nextInt(5));
			});
	}

	protected int comparePositions(BlockPosEntry e1, BlockPosEntry e2) {
		Vec3 centerOfRoot = VecHelper.getCenterOf(rootPos);
		BlockPos pos2 = e2.pos;
		BlockPos pos1 = e1.pos;
		if (pos1.getY() != pos2.getY())
			return Integer.compare(pos2.getY(), pos1.getY());
		int compareDistance = Integer.compare(e2.distance, e1.distance);
		if (compareDistance != 0)
			return compareDistance;
		return Double.compare(VecHelper.getCenterOf(pos2)
				.distanceToSqr(centerOfRoot),
			VecHelper.getCenterOf(pos1)
				.distanceToSqr(centerOfRoot));
	}

	protected Fluid search(Fluid fluid, List<BlockPosEntry> frontier, Set<BlockPos> visited,
						   BiConsumer<BlockPos, Integer> add, boolean searchDownward) throws ChunkNotLoadedException {
		Level world = getWorld();
		int maxBlocks = maxBlocks();
		int maxRange = maxRange();
		int maxRangeSq = maxRange * maxRange;
		int i;

		for (i = 0; i < searchedPerTick && !frontier.isEmpty()
			&& (visited.size() <= maxBlocks || !canDrainInfinitely(fluid)); i++) {
			BlockPosEntry entry = frontier.remove(0);
			BlockPos currentPos = entry.pos;
			if (visited.contains(currentPos))
				continue;
			visited.add(currentPos);

			if (!world.isLoaded(currentPos))
				throw new ChunkNotLoadedException();

			FluidState fluidState = world.getFluidState(currentPos);
			if (fluidState.isEmpty())
				continue;

			Fluid currentFluid = FluidHelper.convertToStill(fluidState.getType());
			if (fluid == null)
				fluid = currentFluid;
			if (!currentFluid.isSame(fluid))
				continue;

			add.accept(currentPos, entry.distance);

			for (Direction side : Iterate.directions) {
				if (!searchDownward && side == Direction.DOWN)
					continue;

				BlockPos offsetPos = currentPos.relative(side);
				if (!world.isLoaded(offsetPos))
					throw new ChunkNotLoadedException();
				if (visited.contains(offsetPos))
					continue;
				if (offsetPos.distSqr(rootPos) > maxRangeSq)
					continue;

				FluidState nextFluidState = world.getFluidState(offsetPos);
				if (nextFluidState.isEmpty())
					continue;
				Fluid nextFluid = nextFluidState.getType();
				if (nextFluid == FluidHelper.convertToFlowing(nextFluid) && side == Direction.UP
					&& !VecHelper.onSameAxis(rootPos, offsetPos, Axis.Y))
					continue;

				frontier.add(new BlockPosEntry(offsetPos, entry.distance + 1));
			}
		}

		return fluid;
	}

	/**
	 * Port change from Create (owner request): at most one sound per {@link #SOUND_INTERVAL} ticks per behaviour (Create
	 * plays one per block moved, constant on big or bottomless sources), and no particles when draining (Create
	 * splashes on every block sucked up). Filling keeps its splash.
	 */
	static final int SOUND_INTERVAL = 40;
	private long lastSoundTick = Long.MIN_VALUE;

	protected void playEffect(Level world, BlockPos pos, Fluid fluid, boolean fillSound) {
		if (fluid == null)
			return;

		BlockPos splooshPos = pos == null ? blockEntity.getBlockPos() : pos;
		FluidStack stack = new FluidStack(fluid, 1);

		long now = world.getGameTime();
		if (now - lastSoundTick >= SOUND_INTERVAL) {
			lastSoundTick = now;
			SoundEvent soundevent = fillSound ? FluidHelper.getFillSound(stack) : FluidHelper.getEmptySound(stack);
			world.playSound(null, splooshPos, soundevent, SoundSource.BLOCKS, 0.3F, 1.0F);
		}
		if (fillSound)
			return; // draining: no particles
		// Create: FluidSplashPacket to clients within 10 blocks (FluidFX.splash); port: vanilla particle packet
		if (world instanceof ServerLevel serverLevel) {
			ParticleOptions particle = FluidFX.getFluidParticle(stack);
			Vec3 center = VecHelper.getCenterOf(splooshPos);
			serverLevel.sendParticles(particle, center.x, center.y, center.z, 20, .25, .25, .25, 0);
		}
	}

	protected boolean canDrainInfinitely(Fluid fluid) {
		if (fluid == null)
			return false;
		return maxBlocks() != -1 && AllConfigs.bottomlessFluidMode()
			.test(fluid);
	}

	@Override
	public void write(ValueOutput nbt, boolean clientPacket) {
		if (infinite)
			nbt.putBoolean("Infinite", true);
		if (rootPos != null)
			nbt.store("LastPos", BlockPos.CODEC, rootPos);
		if (affectedArea != null) {
			nbt.store("AffectedAreaFrom", BlockPos.CODEC,
				new BlockPos(affectedArea.minX(), affectedArea.minY(), affectedArea.minZ()));
			nbt.store("AffectedAreaTo", BlockPos.CODEC,
				new BlockPos(affectedArea.maxX(), affectedArea.maxY(), affectedArea.maxZ()));
		}
		super.write(nbt, clientPacket);
	}

	@Override
	public void read(ValueInput nbt, boolean clientPacket) {
		infinite = nbt.getBooleanOr("Infinite", false);
		rootPos = nbt.read("LastPos", BlockPos.CODEC).orElse(null);
		BlockPos from = nbt.read("AffectedAreaFrom", BlockPos.CODEC).orElse(null);
		BlockPos to = nbt.read("AffectedAreaTo", BlockPos.CODEC).orElse(null);
		affectedArea = from != null && to != null ? BoundingBox.fromCorners(from, to) : null;
		super.read(nbt, clientPacket);
	}

	public enum BottomlessFluidMode implements Predicate<Fluid> {
		ALLOW_ALL(Predicates.alwaysTrue()),
		DENY_ALL(Predicates.alwaysFalse()),
		ALLOW_BY_TAG(f -> f.is(BOTTOMLESS_ALLOW)),
		DENY_BY_TAG(f -> !f.is(BOTTOMLESS_DENY));

		private final Predicate<Fluid> predicate;

		BottomlessFluidMode(Predicate<Fluid> predicate) {
			this.predicate = predicate;
		}

		@Override
		public boolean test(Fluid fluid) {
			return predicate.test(fluid);
		}
	}
}
