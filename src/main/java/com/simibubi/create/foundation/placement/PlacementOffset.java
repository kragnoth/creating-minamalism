package com.simibubi.create.foundation.placement;

import com.simibubi.create.foundation.block.ProperWaterloggedBlock;
import java.util.function.Function;

import org.jspecify.annotations.Nullable;

import net.minecraft.core.BlockPos;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.gameevent.GameEvent;
import net.minecraft.world.phys.BlockHitResult;

/**
 * Stand-in for Catnip's {@code PlacementOffset}: where (and in what state) a helper
 * wants the held block placed, plus the actual placement.
 */
public class PlacementOffset {

	private final boolean success;
	private @Nullable BlockPos pos;
	private Function<BlockState, BlockState> stateTransform = Function.identity();

	private PlacementOffset(boolean success) {
		this.success = success;
	}

	public static PlacementOffset fail() {
		return new PlacementOffset(false);
	}

	public static PlacementOffset success() {
		return new PlacementOffset(true);
	}

	public static PlacementOffset success(BlockPos pos, Function<BlockState, BlockState> transform) {
		return success().at(pos)
			.withTransform(transform);
	}

	public PlacementOffset at(BlockPos pos) {
		this.pos = pos;
		return this;
	}

	public PlacementOffset withTransform(Function<BlockState, BlockState> transform) {
		this.stateTransform = transform;
		return this;
	}

	public boolean isSuccessful() {
		return success && pos != null;
	}

	public @Nullable BlockPos getBlockPos() {
		return pos;
	}

	public Function<BlockState, BlockState> getTransform() {
		return stateTransform;
	}

	public InteractionResult placeInWorld(Level level, BlockItem item, Player player, InteractionHand hand,
		BlockHitResult ray) {
		if (!isSuccessful())
			return InteractionResult.PASS;
		if (!player.mayBuild())
			return InteractionResult.PASS;
		if (!level.getBlockState(pos)
			.canBeReplaced())
			return InteractionResult.PASS;

		// Catnip: a waterloggable block placed into water comes out waterlogged
		BlockState state = ProperWaterloggedBlock.withWater(level, stateTransform.apply(item.getBlock()
			.defaultBlockState()), pos);
		if (!state.canSurvive(level, pos))
			return InteractionResult.FAIL;
		if (level.isClientSide())
			return InteractionResult.SUCCESS;

		ItemStack stack = player.getItemInHand(hand);
		level.setBlock(pos, state, Block.UPDATE_ALL);
		state.getBlock()
			.setPlacedBy(level, pos, state, player, stack);
		level.gameEvent(GameEvent.BLOCK_PLACE, pos, GameEvent.Context.of(player, state));

		SoundType sound = state.getSoundType();
		level.playSound(null, pos, sound.getPlaceSound(), SoundSource.BLOCKS, (sound.getVolume() + 1.0f) / 2.0f,
			sound.getPitch() * 0.8f);

		if (!player.hasInfiniteMaterials())
			stack.shrink(1);

		return InteractionResult.SUCCESS;
	}

}
