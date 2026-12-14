package com.simibubi.create.content.kinetics.drill;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Map.Entry;

import org.jspecify.annotations.Nullable;

import com.simibubi.create.foundation.fluid.FluidHelper;

import com.simibubi.create.foundation.utility.Iterate;
import com.simibubi.create.foundation.lib.data.Pair;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelAccessor;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.material.FluidState;
import net.neoforged.neoforge.fluids.FluidInteractionRegistry;
import net.neoforged.neoforge.fluids.FluidInteractionRegistry.FluidInteraction;
import net.neoforged.neoforge.fluids.FluidInteractionRegistry.HasFluidInteraction;
import net.neoforged.neoforge.fluids.FluidInteractionRegistry.InteractionInformation;
import net.neoforged.neoforge.fluids.FluidType;

/**
 * Port of Create 6.0.10's cobblestone generator optimisation: works out what a fluid interaction would place at the
 * drill's target by running NeoForge's registered interactions against a {@link CobbleGenLevel} that only records
 * block writes, so the drill can hand out the drops without the real block ever being broken and regenerated.
 * <p>
 * Port change: Create reads NeoForge's private {@code FluidInteractionRegistry.INTERACTIONS} through a mixin accessor;
 * the port has no mixins, so it reads the field once by reflection. If that fails (field renamed) the optimisation is
 * simply off and drills break the block normally.
 */
public class CobbleGenOptimisation {

	private static @Nullable Map<FluidType, List<InteractionInformation>> interactions;
	private static boolean interactionsLookedUp;

	@SuppressWarnings("unchecked")
	private static Map<FluidType, List<InteractionInformation>> interactions() {
		if (!interactionsLookedUp) {
			interactionsLookedUp = true;
			try {
				java.lang.reflect.Field field = FluidInteractionRegistry.class.getDeclaredField("INTERACTIONS");
				field.setAccessible(true);
				interactions = (Map<FluidType, List<InteractionInformation>>) field.get(null);
			} catch (ReflectiveOperationException | RuntimeException e) {
				interactions = null;
			}
		}
		return interactions == null ? Map.of() : interactions;
	}

	static CobbleGenLevel cachedLevel;

	public record CobbleGenBlockConfiguration(List<BlockState> statesAroundDrill) {
	}

	@Nullable
	public static CobbleGenBlockConfiguration getConfig(LevelAccessor level, BlockPos drillPos,
		Direction drillDirection) {
		List<BlockState> list = new ArrayList<>();
		for (Direction side : Iterate.directions) {
			BlockPos relative = drillPos.relative(drillDirection)
				.relative(side);
			if (level instanceof Level l && !l.isLoaded(relative))
				return null;
			list.add(level.getBlockState(relative));
		}
		return new CobbleGenBlockConfiguration(list);
	}

	public static BlockState determineOutput(ServerLevel level, BlockPos pos, CobbleGenBlockConfiguration config) {
		Map<FluidType, List<InteractionInformation>> interactions = interactions();
		Map<FluidType, Pair<Direction, FluidState>> presentFluidTypes = new HashMap<>();

		for (int i = 0; i < Iterate.directions.length; i++) {
			if (config.statesAroundDrill.size() <= i)
				break;
			FluidState fluidState = config.statesAroundDrill.get(i)
				.getFluidState();
			FluidType fluidType = fluidState.getFluidType();
			if (!fluidType.isAir() && interactions.get(fluidType) != null)
				presentFluidTypes.put(fluidType, Pair.of(Iterate.directions[i], fluidState));
		}

		FluidInteraction interaction = null;
		Pair<Direction, FluidState> affected = null;

		Search: for (Entry<FluidType, Pair<Direction, FluidState>> type : presentFluidTypes.entrySet()) {
			List<InteractionInformation> list = interactions.get(type.getKey());
			FluidState state = FluidHelper.convertToFlowing(type.getValue()
				.getSecond()
				.getType())
				.defaultFluidState();

			if (list == null)
				continue;
			for (Direction d : Iterate.horizontalDirections) {
				for (InteractionInformation information : list) {
					if (d == type.getValue()
						.getFirst())
						continue;
					BlockPos relative = pos.relative(d);
					HasFluidInteraction predicate = information.predicate();
					if (!predicate.test(level, pos, relative, state))
						continue;
					interaction = information.interaction();
					affected = Pair.of(d, state);
					break Search;
				}
			}
		}

		ServerLevel owLevel = level.getServer().getLevel(Level.OVERWORLD);
		if (owLevel == null)
			owLevel = level;

		if (cachedLevel == null || cachedLevel.getLevel() != owLevel)
			cachedLevel = new CobbleGenLevel(level);

		BlockState result = Blocks.AIR.defaultBlockState();
		if (interaction == null)
			return result;

		interaction.interact(cachedLevel, pos, pos.relative(affected.getFirst()), affected.getSecond());
		BlockState output = cachedLevel.blocksAdded.getOrDefault(pos, result);
		cachedLevel.clear();

		return output;
	}

	public static void invalidateWorld(LevelAccessor world) {
		if (cachedLevel != null && cachedLevel.getLevel() == world)
			cachedLevel = null;
	}

}
