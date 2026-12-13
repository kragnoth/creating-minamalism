package com.simibubi.create.foundation.utility;

import com.simibubi.create.content.processing.burner.BlazeBurnerBlock;
import com.simibubi.create.content.processing.burner.BlazeBurnerBlock.HeatLevel;

import org.jspecify.annotations.Nullable;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.tags.BlockTags;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.LevelEvent;
import net.minecraft.world.level.block.CampfireBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.Property;
import net.minecraft.world.phys.BlockHitResult;

/** The parts of Create's BlockHelper used by the port. */
public class BlockHelper {

	/** Copies every property the target state also has from {@code fromState}. */
	public static BlockState copyProperties(BlockState fromState, BlockState toState) {
		for (Property<?> property : fromState.getProperties())
			toState = copyProperty(property, fromState, toState);
		return toState;
	}

	private static <T extends Comparable<T>> BlockState copyProperty(Property<T> property, BlockState fromState,
		BlockState toState) {
		if (fromState.hasProperty(property) && toState.hasProperty(property))
			return toState.setValue(property, fromState.getValue(property));
		return toState;
	}

	/** Create's isNotUnheated: an unlit campfire or an unlit blaze burner does not heat what is above it. */
	public static boolean isNotUnheated(BlockState state) {
		if (state.is(BlockTags.CAMPFIRES) && state.hasProperty(CampfireBlock.LIT))
			return state.getValue(CampfireBlock.LIT);
		if (state.hasProperty(BlazeBurnerBlock.HEAT_LEVEL))
			return state.getValue(BlazeBurnerBlock.HEAT_LEVEL) != HeatLevel.NONE;
		return true;
	}

	/** Create's BlockHelper.extinguishFire: puts out fire on the given face, as a player punching it would. */
	public static boolean extinguishFire(Level world, @Nullable Player player, BlockPos pos, Direction dir) {
		pos = pos.relative(dir);
		if (world.getBlockState(pos)
			.getBlock() == Blocks.FIRE) {
			world.levelEvent(player, LevelEvent.SOUND_EXTINGUISH_FIRE, pos, 0);
			world.removeBlock(pos, false);
			return true;
		} else {
			return false;
		}
	}

	/**
	 * Create's BlockHelper.invokeUse: a block's item use, then its empty-hand use (main hand only). 26.1.2:
	 * {@code useItemOn} returns {@code InteractionResult}; {@code TRY_WITH_EMPTY_HAND} replaces
	 * {@code PASS_TO_DEFAULT_BLOCK_INTERACTION}.
	 */
	public static InteractionResult invokeUse(BlockState state, Level level, Player player, InteractionHand hand,
		BlockHitResult ray) {
		InteractionResult itemResult = state.useItemOn(player.getItemInHand(hand), level, player, hand, ray);
		if (itemResult.consumesAction())
			return itemResult;

		if (itemResult == InteractionResult.TRY_WITH_EMPTY_HAND && hand == InteractionHand.MAIN_HAND) {
			InteractionResult result = state.useWithoutItem(level, player, ray);
			if (result.consumesAction())
				return result;
		}

		return InteractionResult.PASS;
	}

	private BlockHelper() {}

}
