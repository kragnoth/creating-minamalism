package com.simibubi.create.foundation.placement;

import java.util.Arrays;
import java.util.Comparator;
import java.util.List;
import java.util.function.Predicate;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;

/**
 * Stand-in for Catnip's {@code net.createmod.catnip.placement.IPlacementHelper}
 * (placement logic; the client ghost preview is {@code PlacementClient}).
 */
public interface IPlacementHelper {

	Predicate<ItemStack> getItemPredicate();

	Predicate<BlockState> getStatePredicate();

	PlacementOffset getOffset(Player player, Level world, BlockState state, BlockPos pos, BlockHitResult ray);

	default boolean matchesItem(ItemStack item) {
		return getItemPredicate().test(item);
	}

	default boolean matchesState(BlockState state) {
		return getStatePredicate().test(state);
	}

	/** Directions sorted by how close their face centre is to the hit location (closest first). */
	static List<Direction> orderedByDistance(BlockPos pos, Vec3 hit, Predicate<Direction> include) {
		Vec3 centerToHit = hit.subtract(Vec3.atCenterOf(pos));
		return Arrays.stream(Direction.values())
			.filter(include)
			.sorted(Comparator.comparingDouble(dir -> Vec3.atLowerCornerOf(dir.getUnitVec3i())
				.scale(.5)
				.distanceToSqr(centerToHit)))
			.toList();
	}

	static List<Direction> orderedByDistanceOnlyAxis(BlockPos pos, Vec3 hit, Direction.Axis axis) {
		return orderedByDistance(pos, hit, dir -> dir.getAxis() == axis);
	}

	static List<Direction> orderedByDistanceExceptAxis(BlockPos pos, Vec3 hit, Direction.Axis axis) {
		return orderedByDistance(pos, hit, dir -> dir.getAxis() != axis);
	}

	static List<Direction> orderedByDistanceExceptAxis(BlockPos pos, Vec3 hit, Direction.Axis axis,
		Predicate<Direction> and) {
		return orderedByDistance(pos, hit, ((Predicate<Direction>) dir -> dir.getAxis() != axis).and(and));
	}

	static List<Direction> orderedByDistanceExceptAxis(BlockPos pos, Vec3 hit, Direction.Axis first,
		Direction.Axis second) {
		return orderedByDistance(pos, hit, dir -> dir.getAxis() != first && dir.getAxis() != second);
	}

}
