package com.simibubi.create.content.kinetics.slip;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Deque;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

import org.jspecify.annotations.Nullable;

import com.simibubi.create.content.kinetics.KineticNetwork;
import com.simibubi.create.content.kinetics.RotationPropagator;
import com.simibubi.create.content.kinetics.base.KineticBlockEntity;
import com.simibubi.create.infrastructure.config.AllConfigs;

import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.RandomSource;
import net.minecraft.world.phys.Vec3;

/**
 * Gear tooth skipping (NOT in Create; README "Planned additions", config {@code kinetics.gearSlipping}).
 * <p>
 * When a network's stress is above its capacity but at most {@code gearSlipThreshold} times it, the network
 * does not overstress. Instead the first gear mesh going out from the strongest source slips: blocks between
 * that source and the mesh ("upstream") keep full speed, everything else turns at {@code capacity / stress}
 * of its normal speed, and the blocks on both sides of the slipping mesh smoke and grind. A network whose
 * strongest source reaches every block through shafts alone has nothing to slip and overstresses as usual.
 * <p>
 * Designed so code written for Create's rules keeps working:
 * <ul>
 * <li>It uses Create's own overstress mechanism: {@code getSpeed()} (effective speed) changes, while
 * {@code getTheoreticalSpeed()}, which propagation, speed conflicts and stress use, never does. Slipping
 * therefore cannot cause propagation conflicts, broken blocks or re-propagation.</li>
 * <li>No feedback loop: stress is always counted at theoretical speed, so slowing down does not lower
 * stress and cannot toggle the slip off and on (no oscillation, no hysteresis needed).</li>
 * <li>Changes are announced exactly like overstress changes ({@code onSpeedChanged} + {@code sendData}), so
 * machines, gauges and renderers react without knowing about slipping.</li>
 * <li>State is saved and synced with each block entity and recomputed whenever the network re-syncs.</li>
 * <li>Off (config) = {@link #update} only clears state; the network behaves exactly like Create's.</li>
 * </ul>
 * Rule for future ports: use {@code getSpeed()} for how fast something works, {@code getTheoreticalSpeed()}
 * for anything about network structure (as Create already does).
 */
public class GearSlipping {

	/** Called by {@link KineticNetwork#sync()} before the members are updated with the new stress values. */
	public static void update(KineticNetwork network, float capacity, float stress) {
		boolean canSlip = AllConfigs.gearSlipping() && !AllConfigs.disableStress() && capacity > 0
			&& stress > capacity && stress <= capacity * AllConfigs.gearSlipThreshold();

		Set<KineticBlockEntity> upstream = null;
		Set<KineticBlockEntity> emitters = null;
		if (canSlip) {
			KineticBlockEntity strongest = strongestSource(network);
			if (strongest != null) {
				upstream = new HashSet<>();
				emitters = new HashSet<>();
				findUpstream(network, strongest, upstream, emitters);
				if (emitters.isEmpty()) {
					upstream = null; // nothing meshes: cannot slip
					emitters = null;
				}
			}
		}

		if (upstream == null) {
			network.slipping = false;
			for (KineticBlockEntity be : network.members.keySet())
				be.setSlipState(1, false, false);
			return;
		}

		network.slipping = true;

		float factor = capacity / stress;
		for (KineticBlockEntity be : network.members.keySet())
			be.setSlipState(upstream.contains(be) ? 1 : factor, emitters.contains(be), true);
	}

	private static @Nullable KineticBlockEntity strongestSource(KineticNetwork network) {
		KineticBlockEntity strongest = null;
		float best = 0;
		for (KineticBlockEntity source : network.sources.keySet()) {
			if (source.getLevel() == null || source.getLevel()
				.getBlockEntity(source.getBlockPos()) != source)
				continue;
			float capacity = network.getActualCapacityOf(source);
			if (strongest == null || capacity > best) {
				strongest = source;
				best = capacity;
			}
		}
		return strongest;
	}

	/**
	 * Everything reachable from {@code source} without crossing a gear mesh is upstream. The blocks on both
	 * sides of each mesh leaving the upstream part become emitters.
	 */
	private static void findUpstream(KineticNetwork network, KineticBlockEntity source,
		Set<KineticBlockEntity> upstream, Set<KineticBlockEntity> emitters) {
		Deque<KineticBlockEntity> frontier = new ArrayDeque<>();
		upstream.add(source);
		frontier.add(source);
		List<KineticBlockEntity[]> meshes = new ArrayList<>();

		while (!frontier.isEmpty()) {
			KineticBlockEntity current = frontier.poll();
			for (KineticBlockEntity neighbour : RotationPropagator.getConnectedNeighboursOf(current)) {
				if (!network.members.containsKey(neighbour) || upstream.contains(neighbour))
					continue;
				if (RotationPropagator.isMeshConnection(current, neighbour)) {
					meshes.add(new KineticBlockEntity[] { current, neighbour });
					continue;
				}
				upstream.add(neighbour);
				frontier.add(neighbour);
			}
		}

		// A mesh only slips if it really leaves the upstream part (the far side may be reachable by shaft too)
		for (KineticBlockEntity[] mesh : meshes) {
			if (upstream.contains(mesh[1]))
				continue;
			emitters.add(mesh[0]);
			emitters.add(mesh[1]);
		}
	}

	/** Server tick of a block next to a slipping mesh: heavy smoke and grinding teeth. */
	public static void tickEmitter(KineticBlockEntity be) {
		if (!(be.getLevel() instanceof ServerLevel level) || be.getTheoreticalSpeed() == 0)
			return;
		RandomSource random = level.getRandom();
		long time = level.getGameTime() + be.getBlockPos()
			.asLong();
		Vec3 c = Vec3.atCenterOf(be.getBlockPos());

		if (time % 4 == 0)
			level.sendParticles(ParticleTypes.LARGE_SMOKE, c.x, c.y + .3, c.z, 2, .25, .2, .25, 0.01);
		if (time % 10 == 0)
			level.sendParticles(ParticleTypes.CAMPFIRE_COSY_SMOKE, c.x, c.y + .4, c.z, 1, .2, .1, .2, 0.01);
		if (time % 16 == 0)
			level.playSound(null, be.getBlockPos(), SoundEvents.GRINDSTONE_USE, SoundSource.BLOCKS, .35f,
				.6f + random.nextFloat() * .3f);
	}

}
