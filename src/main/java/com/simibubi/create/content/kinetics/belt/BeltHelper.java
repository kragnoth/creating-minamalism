package com.simibubi.create.content.kinetics.belt;

import java.util.Map;

import it.unimi.dsi.fastutil.objects.Object2BooleanOpenHashMap;
import org.jspecify.annotations.Nullable;

import com.simibubi.create.Create;
import com.simibubi.create.foundation.lib.math.VecHelper;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.Vec3i;
import net.minecraft.core.registries.Registries;
import net.minecraft.tags.TagKey;
import net.minecraft.util.Mth;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelAccessor;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.capabilities.Capabilities;
import net.neoforged.neoforge.transfer.access.ItemAccess;

/**
 * Port of Create's BeltHelper (same API).
 * 26.1.2: fluid containers are detected through the transfer API's {@code Capabilities.Fluid.ITEM}.
 */
public class BeltHelper {

	/** Create: AllTags.AllItemTags.UPRIGHT_ON_BELT / NOT_UPRIGHT_ON_BELT. */
	public static final TagKey<Item> UPRIGHT_ON_BELT = TagKey.create(Registries.ITEM, Create.asResource("upright_on_belt"));
	public static final TagKey<Item> NOT_UPRIGHT_ON_BELT =
		TagKey.create(Registries.ITEM, Create.asResource("not_upright_on_belt"));

	public static final Map<Item, Boolean> uprightCache = new Object2BooleanOpenHashMap<>();

	public static boolean isItemUpright(ItemStack stack) {
		// ItemAccess.forStack throws on empty stacks (e.g. an unreadable saved item).
		if (stack.isEmpty())
			return false;
		return uprightCache.computeIfAbsent(stack.getItem(), item -> {
			boolean isFluidHandler = stack.getCapability(Capabilities.Fluid.ITEM, ItemAccess.forStack(stack)) != null;
			boolean useUpright = stack.is(UPRIGHT_ON_BELT);
			boolean forceDisableUpright = !stack.is(NOT_UPRIGHT_ON_BELT);

			return (isFluidHandler || useUpright) && forceDisableUpright;
		});
	}

	/** Create clears this on tag reload; call from a TagsUpdatedEvent listener. */
	public static void clearUprightCache() {
		uprightCache.clear();
	}

	public static @Nullable BeltBlockEntity getSegmentBE(LevelAccessor world, BlockPos pos) {
		if (world instanceof Level l && !l.isLoaded(pos))
			return null;
		return world.getBlockEntity(pos) instanceof BeltBlockEntity belt ? belt : null;
	}

	public static @Nullable BeltBlockEntity getControllerBE(LevelAccessor world, BlockPos pos) {
		BeltBlockEntity segment = getSegmentBE(world, pos);
		if (segment == null)
			return null;
		BlockPos controllerPos = segment.controller;
		if (controllerPos == null)
			return null;
		return getSegmentBE(world, controllerPos);
	}

	public static @Nullable BeltBlockEntity getBeltForOffset(BeltBlockEntity controller, float offset) {
		return getBeltAtSegment(controller, (int) Math.floor(offset));
	}

	public static @Nullable BeltBlockEntity getBeltAtSegment(BeltBlockEntity controller, int segment) {
		BlockPos pos = getPositionForOffset(controller, segment);
		return controller.getLevel()
			.getBlockEntity(pos) instanceof BeltBlockEntity belt ? belt : null;
	}

	public static BlockPos getPositionForOffset(BeltBlockEntity controller, int offset) {
		BlockPos pos = controller.getBlockPos();
		Vec3i vec = controller.getBeltFacing()
			.getUnitVec3i();
		BeltSlope slope = controller.getBlockState()
			.getValue(BeltBlock.SLOPE);
		int verticality = slope == BeltSlope.DOWNWARD ? -1 : slope == BeltSlope.UPWARD ? 1 : 0;

		return pos.offset(offset * vec.getX(), Mth.clamp(offset, 0, controller.beltLength - 1) * verticality,
			offset * vec.getZ());
	}

	public static Vec3 getVectorForOffset(BeltBlockEntity controller, float offset) {
		BeltSlope slope = controller.getBlockState()
			.getValue(BeltBlock.SLOPE);
		int verticality = slope == BeltSlope.DOWNWARD ? -1 : slope == BeltSlope.UPWARD ? 1 : 0;
		float verticalMovement = verticality;
		if (offset < .5)
			verticalMovement = 0;
		verticalMovement = verticalMovement * (Math.min(offset, controller.beltLength - .5f) - .5f);
		Vec3 vec = VecHelper.getCenterOf(controller.getBlockPos());
		Vec3 horizontalMovement = Vec3.atLowerCornerOf(controller.getBeltFacing()
			.getUnitVec3i())
			.scale(offset - .5f);

		if (slope == BeltSlope.VERTICAL)
			horizontalMovement = Vec3.ZERO;

		return vec.add(horizontalMovement)
			.add(0, verticalMovement, 0);
	}

	public static Vec3 getBeltVector(BlockState state) {
		BeltSlope slope = state.getValue(BeltBlock.SLOPE);
		int verticality = slope == BeltSlope.DOWNWARD ? -1 : slope == BeltSlope.UPWARD ? 1 : 0;
		Direction facing = state.getValue(BeltBlock.HORIZONTAL_FACING);
		if (slope == BeltSlope.VERTICAL)
			return new Vec3(0, facing.getAxisDirection()
				.getStep(), 0);
		return new Vec3(0, verticality, 0).add(Vec3.atLowerCornerOf(facing.getUnitVec3i()));
	}

}
