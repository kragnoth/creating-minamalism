package com.simibubi.create.content.kinetics.simpleRelays;

import static com.simibubi.create.content.kinetics.base.RotatedPillarKineticBlock.AXIS;

import java.util.List;
import java.util.function.Predicate;

import com.simibubi.create.AllShapes;
import com.simibubi.create.content.kinetics.base.DirectionalKineticBlock;
import com.simibubi.create.content.kinetics.base.HorizontalKineticBlock;
import com.simibubi.create.content.kinetics.base.IRotate;
import com.simibubi.create.foundation.placement.IPlacementHelper;
import com.simibubi.create.foundation.placement.PlacementHelpers;
import com.simibubi.create.foundation.placement.PlacementOffset;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.Direction.Axis;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;

/**
 * Port of Create's CogwheelBlockItem: clicking an existing cogwheel with a cogwheel
 * places the new one in a meshing position (same axis next to a small cog, diagonal for
 * small/large, perpendicular for large/large). Sneak to place normally.
 * <p>
 * The helpers are registered with {@link PlacementHelpers} (as in Create), so the client shows their ghost preview.
 * Clicking a machine with a built-in small cog (press, mixer, millstone, ...) places the cogwheel around it, meshing
 * with the built-in cog (Create's "integrated cog" helpers; a large cog goes on the diagonal).
 */
public class CogwheelBlockItem extends BlockItem {

	boolean large;

	private static final int placementHelperId = PlacementHelpers.register(new SmallCogHelper());
	private static final int largePlacementHelperId = PlacementHelpers.register(new LargeCogHelper());
	private static final int integratedSmallCogHelperId = PlacementHelpers.register(new IntegratedSmallCogHelper());
	private static final int integratedLargeCogHelperId = PlacementHelpers.register(new IntegratedLargeCogHelper());

	private final IPlacementHelper placementHelper;
	private final IPlacementHelper integratedCogHelper;

	public CogwheelBlockItem(CogWheelBlock block, Properties builder) {
		super(block, builder);
		large = block.isLarge;
		placementHelper = PlacementHelpers.get(large ? largePlacementHelperId : placementHelperId);
		integratedCogHelper = PlacementHelpers.get(large ? integratedLargeCogHelperId : integratedSmallCogHelperId);
	}

	@Override
	public InteractionResult onItemUseFirst(ItemStack stack, UseOnContext context) {
		Level world = context.getLevel();
		BlockPos pos = context.getClickedPos();
		BlockState state = world.getBlockState(pos);

		Player player = context.getPlayer();
		BlockHitResult ray = new BlockHitResult(context.getClickLocation(), context.getClickedFace(), pos, true);
		if (placementHelper.matchesState(state) && player != null && !player.isShiftKeyDown()) {
			InteractionResult result = placementHelper.getOffset(player, world, state, pos, ray)
				.placeInWorld(world, this, player, context.getHand(), ray);
			if (result != InteractionResult.PASS)
				return result;
		}

		if (integratedCogHelper.matchesState(state) && player != null && !player.isShiftKeyDown()) {
			InteractionResult result = integratedCogHelper.getOffset(player, world, state, pos, ray)
				.placeInWorld(world, this, player, context.getHand(), ray);
			if (result != InteractionResult.PASS)
				return result;
		}

		return super.onItemUseFirst(stack, context);
	}

	private static class SmallCogHelper extends DiagonalCogHelper {

		@Override
		public Predicate<ItemStack> getItemPredicate() {
			return ((Predicate<ItemStack>) ICogWheel::isSmallCogItem).and(ICogWheel::isDedicatedCogItem);
		}

		@Override
		public PlacementOffset getOffset(Player player, Level world, BlockState state, BlockPos pos,
			BlockHitResult ray) {
			if (hitOnShaft(state, pos, ray))
				return PlacementOffset.fail();

			if (!ICogWheel.isLargeCog(state)) {
				Axis axis = ((IRotate) state.getBlock()).getRotationAxis(state);
				List<Direction> directions = IPlacementHelper.orderedByDistanceExceptAxis(pos, ray.getLocation(), axis);

				for (Direction dir : directions) {
					BlockPos newPos = pos.relative(dir);

					if (!CogWheelBlock.isValidCogwheelPosition(false, world, newPos, axis))
						continue;

					if (!world.getBlockState(newPos)
						.canBeReplaced())
						continue;

					return PlacementOffset.success(newPos, s -> s.setValue(AXIS, axis));

				}

				return PlacementOffset.fail();
			}

			return super.getOffset(player, world, state, pos, ray);
		}
	}

	private static class LargeCogHelper extends DiagonalCogHelper {

		@Override
		public Predicate<ItemStack> getItemPredicate() {
			return ((Predicate<ItemStack>) ICogWheel::isLargeCogItem).and(ICogWheel::isDedicatedCogItem);
		}

		@Override
		public PlacementOffset getOffset(Player player, Level world, BlockState state, BlockPos pos,
			BlockHitResult ray) {
			if (hitOnShaft(state, pos, ray))
				return PlacementOffset.fail();

			if (ICogWheel.isLargeCog(state)) {
				Axis axis = ((IRotate) state.getBlock()).getRotationAxis(state);
				Direction side = IPlacementHelper.orderedByDistanceOnlyAxis(pos, ray.getLocation(), axis)
					.get(0);
				List<Direction> directions = IPlacementHelper.orderedByDistanceExceptAxis(pos, ray.getLocation(), axis);
				for (Direction dir : directions) {
					BlockPos newPos = pos.relative(dir)
						.relative(side);

					if (!CogWheelBlock.isValidCogwheelPosition(true, world, newPos, dir.getAxis()))
						continue;

					if (!world.getBlockState(newPos)
						.canBeReplaced())
						continue;

					return PlacementOffset.success(newPos, s -> s.setValue(AXIS, dir.getAxis()));
				}

				return PlacementOffset.fail();
			}

			return super.getOffset(player, world, state, pos, ray);
		}
	}

	/** Create: the rotation axis of a machine with a built-in cog (facing / axis property, else vertical). */
	private static Axis integratedCogAxis(BlockState state) {
		if (state.hasProperty(HorizontalKineticBlock.HORIZONTAL_FACING))
			return state.getValue(HorizontalKineticBlock.HORIZONTAL_FACING)
				.getAxis();
		if (state.hasProperty(DirectionalKineticBlock.FACING))
			return state.getValue(DirectionalKineticBlock.FACING)
				.getAxis();
		if (state.hasProperty(AXIS))
			return state.getValue(AXIS);
		return Axis.Y;
	}

	/** Machines with a built-in small cog that is not a cogwheel block (Create: !isDedicatedCogWheel && isSmallCog). */
	private static boolean isIntegratedCog(BlockState state) {
		return !ICogWheel.isDedicatedCogWheel(state.getBlock()) && ICogWheel.isSmallCog(state);
	}

	/** Create's IntegratedSmallCogHelper: a small cogwheel next to the machine, meshing with its built-in cog. */
	private static class IntegratedSmallCogHelper implements IPlacementHelper {

		@Override
		public Predicate<ItemStack> getItemPredicate() {
			return ((Predicate<ItemStack>) ICogWheel::isSmallCogItem).and(ICogWheel::isDedicatedCogItem);
		}

		@Override
		public Predicate<BlockState> getStatePredicate() {
			return CogwheelBlockItem::isIntegratedCog;
		}

		@Override
		public PlacementOffset getOffset(Player player, Level world, BlockState state, BlockPos pos,
			BlockHitResult ray) {
			Direction face = ray.getDirection();
			Axis newAxis = integratedCogAxis(state);
			if (face.getAxis() == newAxis)
				return PlacementOffset.fail();

			for (Direction dir : IPlacementHelper.orderedByDistanceExceptAxis(pos, ray.getLocation(), newAxis)) {
				BlockPos newPos = pos.relative(dir);
				if (!world.getBlockState(newPos)
					.canBeReplaced())
					continue;
				if (!CogWheelBlock.isValidCogwheelPosition(false, world, newPos, newAxis))
					return PlacementOffset.fail();
				return PlacementOffset.success(newPos, s -> s.setValue(AXIS, newAxis));
			}
			return PlacementOffset.fail();
		}
	}

	/** Create's IntegratedLargeCogHelper: a large cogwheel on the diagonal in front of the clicked face. */
	private static class IntegratedLargeCogHelper implements IPlacementHelper {

		@Override
		public Predicate<ItemStack> getItemPredicate() {
			return ((Predicate<ItemStack>) ICogWheel::isLargeCogItem).and(ICogWheel::isDedicatedCogItem);
		}

		@Override
		public Predicate<BlockState> getStatePredicate() {
			return CogwheelBlockItem::isIntegratedCog;
		}

		@Override
		public PlacementOffset getOffset(Player player, Level world, BlockState state, BlockPos pos,
			BlockHitResult ray) {
			Direction face = ray.getDirection();
			Axis newAxis = integratedCogAxis(state);
			if (face.getAxis() == newAxis)
				return PlacementOffset.fail();

			for (Direction dir : IPlacementHelper.orderedByDistanceExceptAxis(pos, ray.getLocation(), face.getAxis(),
				newAxis)) {
				BlockPos newPos = pos.relative(face)
					.relative(dir);
				if (!world.getBlockState(newPos)
					.canBeReplaced())
					continue;
				// Create checks with large = false here too
				if (!CogWheelBlock.isValidCogwheelPosition(false, world, newPos, newAxis))
					return PlacementOffset.fail();
				return PlacementOffset.success(newPos, s -> s.setValue(AXIS, newAxis));
			}
			return PlacementOffset.fail();
		}
	}

	public abstract static class DiagonalCogHelper implements IPlacementHelper {

		@Override
		public Predicate<BlockState> getStatePredicate() {
			return s -> ICogWheel.isSmallCog(s) || ICogWheel.isLargeCog(s);
		}

		@Override
		public PlacementOffset getOffset(Player player, Level world, BlockState state, BlockPos pos,
			BlockHitResult ray) {
			// diagonal gears of different size
			Axis axis = ((IRotate) state.getBlock()).getRotationAxis(state);
			Direction closest = IPlacementHelper.orderedByDistanceExceptAxis(pos, ray.getLocation(), axis)
				.get(0);
			List<Direction> directions = IPlacementHelper.orderedByDistanceExceptAxis(pos, ray.getLocation(), axis,
				d -> d.getAxis() != closest.getAxis());

			for (Direction dir : directions) {
				BlockPos newPos = pos.relative(dir)
					.relative(closest);
				if (!world.getBlockState(newPos)
					.canBeReplaced())
					continue;

				if (!CogWheelBlock.isValidCogwheelPosition(ICogWheel.isLargeCog(state), world, newPos, axis))
					continue;

				return PlacementOffset.success(newPos, s -> s.setValue(AXIS, axis));
			}

			return PlacementOffset.fail();
		}

		protected boolean hitOnShaft(BlockState state, BlockPos pos, BlockHitResult ray) {
			// Create: ray.getLocation().subtract(ray.getLocation().align(axes)) - hit position inside the block
			Vec3 local = ray.getLocation()
				.subtract(Vec3.atLowerCornerOf(pos));
			return AllShapes.SIX_VOXEL_POLE.get(((IRotate) state.getBlock()).getRotationAxis(state))
				.bounds()
				.inflate(0.001)
				.contains(local);
		}
	}

}
