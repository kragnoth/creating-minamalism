package com.simibubi.create.api.boiler;

import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.function.Function;

import org.jspecify.annotations.Nullable;

import com.simibubi.create.content.fluids.tank.BoilerHeaters;

import net.minecraft.core.BlockPos;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;

/**
 * A BoilerHeater provides heat to boilers.
 * Boilers will query blocks for heaters through the registry, usually with {@link #findHeat(Level, BlockPos, BlockState) findHeat}.
 * Heaters can provide a heat level by returning any positive integer from their {@link #getHeat(Level, BlockPos, BlockState) getHeat} method.
 * Returning any negative number counts as no heat - {@link #NO_HEAT} is provided for convenience.
 * <p>
 * Returning {@link #PASSIVE_HEAT} is special - passive heat can be used to provide a small amount of heat, highly limiting
 * in its abilities. This is usually used for free sources of heat, such as fire or magma blocks.
 * <p>
 * Port of Create's BoilerHeater. 26.1.2 / port changes: {@link #REGISTRY} is the small {@link Registry} below (a plain
 * block map plus providers, same {@code register} / {@code registerProvider} / {@code get} calls) instead of Create's
 * {@code SimpleRegistry}, which would drag in its impl and tag-invalidation listeners. Providers are asked on every
 * lookup without caching, so tag providers follow datapack reloads.
 */
@FunctionalInterface
public interface BoilerHeater {
	int PASSIVE_HEAT = 0;
	int NO_HEAT = -1;

	/**
	 * The heater used by common passively-heating blocks. Automatically provides
	 * heat for any block in the {@code create:passive_boiler_heaters} block tag.
	 */
	BoilerHeater PASSIVE = BoilerHeaters::passive;
	/**
	 * The heater used by Blaze Burners. Addons can register this to their own blocks if they use the same functionality.
	 */
	BoilerHeater BLAZE_BURNER = BoilerHeaters::blazeBurner;

	Registry REGISTRY = new Registry();

	/**
	 * Gets the heat at the given location. If a heater is present, queries it for heat. If not, returns {@link #NO_HEAT}.
	 */
	static float findHeat(Level level, BlockPos pos, BlockState state) {
		BoilerHeater heater = REGISTRY.get(state);
		return heater != null ? heater.getHeat(level, pos, state) : NO_HEAT;
	}

	/**
	 * @return the amount of heat to provide.
	 * @see #NO_HEAT
	 * @see #PASSIVE_HEAT
	 */
	float getHeat(Level level, BlockPos pos, BlockState state);

	/** Port replacement for Create's {@code SimpleRegistry<Block, BoilerHeater>}: direct entries win over providers. */
	final class Registry {
		private final Map<Block, BoilerHeater> map = new ConcurrentHashMap<>();
		private final List<Function<Block, @Nullable BoilerHeater>> providers = new CopyOnWriteArrayList<>();

		public void register(Block block, BoilerHeater heater) {
			if (map.putIfAbsent(block, heater) != null)
				throw new IllegalArgumentException("Boiler heater already registered for " + block);
		}

		/** Create's {@code registerProvider}; newest provider is asked first, as in Create. */
		public void registerProvider(Function<Block, @Nullable BoilerHeater> provider) {
			providers.add(0, provider);
		}

		public @Nullable BoilerHeater get(Block block) {
			BoilerHeater heater = map.get(block);
			if (heater != null)
				return heater;
			for (Function<Block, @Nullable BoilerHeater> provider : providers) {
				heater = provider.apply(block);
				if (heater != null)
					return heater;
			}
			return null;
		}

		public @Nullable BoilerHeater get(BlockState state) {
			return get(state.getBlock());
		}
	}
}
