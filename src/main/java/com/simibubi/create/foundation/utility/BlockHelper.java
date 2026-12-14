package com.simibubi.create.foundation.utility;

import java.util.ArrayList;
import java.util.List;
import java.util.function.Consumer;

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
import net.minecraft.server.level.ServerLevel;
import net.minecraft.stats.Stats;
import net.minecraft.tags.EnchantmentTags;
import net.minecraft.world.attribute.EnvironmentAttributes;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.enchantment.EnchantmentHelper;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.IceBlock;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.gamerules.GameRules;
import net.minecraft.world.level.material.FluidState;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.level.BlockDropsEvent;
import net.neoforged.neoforge.event.level.block.BreakBlockEvent;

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

	// M2: Create's destroyBlock / destroyBlockAs (saw, tree cutter)

	public static void destroyBlock(Level world, BlockPos pos, float effectChance) {
		destroyBlock(world, pos, effectChance, stack -> Block.popResource(world, pos, stack));
	}

	public static void destroyBlock(Level world, BlockPos pos, float effectChance,
		Consumer<ItemStack> droppedItemCallback) {
		destroyBlockAs(world, pos, null, ItemStack.EMPTY, effectChance, droppedItemCallback);
	}

	/**
	 * Create's BlockHelper.destroyBlockAs. 26.1.2: NeoForge's {@code BlockEvent.BreakEvent} is
	 * {@code BreakBlockEvent}; game rules live on the {@code ServerLevel} ({@code GameRules.BLOCK_DROPS}); the ice
	 * rule follows 26.1.2's {@code IceBlock.playerDestroy} (enchantment tag {@code PREVENTS_ICE_MELTING}, environment
	 * attribute {@code WATER_EVAPORATES} instead of silk touch / ultra-warm).
	 */
	public static void destroyBlockAs(Level level, BlockPos pos, @Nullable Player player, ItemStack usedTool,
		float effectChance, Consumer<ItemStack> droppedItemCallback) {
		FluidState fluidState = level.getFluidState(pos);
		BlockState state = level.getBlockState(pos);

		if (level.getRandom().nextFloat() < effectChance)
			level.levelEvent(LevelEvent.PARTICLES_DESTROY_BLOCK, pos, Block.getId(state));
		BlockEntity blockEntity = state.hasBlockEntity() ? level.getBlockEntity(pos) : null;

		if (player != null) {
			BreakBlockEvent event = new BreakBlockEvent(level, pos, state, player);
			NeoForge.EVENT_BUS.post(event);
			if (event.isCanceled())
				return;

			usedTool.mineBlock(level, state, pos, player);
			player.awardStat(Stats.BLOCK_MINED.get(state.getBlock()));
		}

		if (level instanceof ServerLevel serverLevel && serverLevel.getGameRules()
			.get(GameRules.BLOCK_DROPS) && !level.restoringBlockSnapshots && (player == null || !player.isCreative())) {
			List<ItemStack> drops = Block.getDrops(state, serverLevel, pos, blockEntity, player, usedTool);

			BlockDropsEvent event =
				new BlockDropsEvent(serverLevel, pos, state, blockEntity, new ArrayList<>(), player, usedTool);
			NeoForge.EVENT_BUS.post(event);
			if (!event.isCanceled()) {
				if (event.getDroppedExperience() > 0)
					state.getBlock()
						.popExperience(serverLevel, pos, event.getDroppedExperience());
			}

			for (ItemStack itemStack : drops)
				droppedItemCallback.accept(itemStack);

			// Simulating IceBlock#playerDestroy. Not calling method directly as it would drop item
			// entities as a side-effect
			if (state.getBlock() instanceof IceBlock
				&& !EnchantmentHelper.hasTag(usedTool, EnchantmentTags.PREVENTS_ICE_MELTING)) {
				if (!level.environmentAttributes()
					.getValue(EnvironmentAttributes.WATER_EVAPORATES, pos)) {
					BlockState below = level.getBlockState(pos.below());
					if (below.blocksMotion() || below.liquid())
						fluidState = IceBlock.meltsInto()
							.getFluidState();
				}
			}

			state.spawnAfterBreak(serverLevel, pos, ItemStack.EMPTY, false);
		}

		level.setBlockAndUpdate(pos, fluidState.createLegacyBlock());
	}

	private BlockHelper() {}

}
