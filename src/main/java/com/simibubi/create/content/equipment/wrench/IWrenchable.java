package com.simibubi.create.content.equipment.wrench;

import com.simibubi.create.content.kinetics.base.DirectionalAxisKineticBlock;
import com.simibubi.create.content.kinetics.base.DirectionalKineticBlock;
import com.simibubi.create.content.kinetics.base.HorizontalKineticBlock;
import com.simibubi.create.content.kinetics.base.KineticBlockEntity;
import com.simibubi.create.content.kinetics.base.RotatedPillarKineticBlock;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.Direction.AxisDirection;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.level.block.BreakBlockEvent;

/**
 * Port of Create's IWrenchable (API unchanged).
 * <p>
 * 26.1.2 / port changes: NeoForge's break event is {@code BreakBlockEvent}; Catnip's {@code VoxelShaper.axisAsFace}
 * is inlined; Create's {@code AllSoundEvents.WRENCH_ROTATE / WRENCH_REMOVE} play the vanilla sounds they wrap
 * (same volume and pitch), so no sound events are registered. Create's HorizontalAxisKineticBlock branch is left
 * out (no such block is ported).
 */
public interface IWrenchable {

	default InteractionResult onWrenched(BlockState state, UseOnContext context) {
		Level level = context.getLevel();
		BlockPos pos = context.getClickedPos();
		BlockState rotated = getRotatedBlockState(state, context.getClickedFace());
		if (!rotated.canSurvive(level, context.getClickedPos()))
			return InteractionResult.PASS;

		KineticBlockEntity.switchToBlockState(level, pos, updateAfterWrenched(rotated, context));

		if (level.getBlockState(pos) != state)
			playRotateSound(level, pos);

		return InteractionResult.SUCCESS;
	}

	default BlockState updateAfterWrenched(BlockState newState, UseOnContext context) {
		return Block.updateFromNeighbourShapes(newState, context.getLevel(), context.getClickedPos());
	}

	default InteractionResult onSneakWrenched(BlockState state, UseOnContext context) {
		Level world = context.getLevel();
		BlockPos pos = context.getClickedPos();
		Player player = context.getPlayer();

		if (!(world instanceof ServerLevel serverLevel))
			return InteractionResult.SUCCESS;

		if (player != null) {
			BreakBlockEvent event = new BreakBlockEvent(world, pos, world.getBlockState(pos), player);
			NeoForge.EVENT_BUS.post(event);
			if (event.isCanceled())
				return InteractionResult.SUCCESS;
		}

		if (player != null && !player.isCreative()) {
			Block.getDrops(state, serverLevel, pos, world.getBlockEntity(pos), player, context.getItemInHand())
				.forEach(itemStack -> player.getInventory()
					.placeItemBackInInventory(itemStack));
		}

		state.spawnAfterBreak(serverLevel, pos, ItemStack.EMPTY, true);
		world.destroyBlock(pos, false);
		playRemoveSound(world, pos);
		return InteractionResult.SUCCESS;
	}

	/** Create: AllSoundEvents.WRENCH_REMOVE (item pickup + netherite hit, volume .25, pitch .75 x (.5 to 1)). */
	static void playRemoveSound(Level level, BlockPos pos) {
		float pitch = (level.getRandom()
			.nextFloat() * .5f + .5f) * .75f;
		level.playSound(null, pos, SoundEvents.ITEM_PICKUP, SoundSource.BLOCKS, .25f, pitch);
		level.playSound(null, pos, SoundEvents.NETHERITE_BLOCK_HIT, SoundSource.BLOCKS, .25f, pitch);
	}

	/** Create: AllSoundEvents.WRENCH_ROTATE (wooden trapdoor close, volume .25, pitch 1.25 x (.5 to 1.5)). */
	static void playRotateSound(Level level, BlockPos pos) {
		float pitch = (level.getRandom()
			.nextFloat() + .5f) * 1.25f;
		level.playSound(null, pos, SoundEvents.WOODEN_TRAPDOOR_CLOSE, SoundSource.BLOCKS, .25f, pitch);
	}

	default BlockState getRotatedBlockState(BlockState originalState, Direction targetedFace) {
		BlockState newState = originalState;

		if (targetedFace.getAxis() == Direction.Axis.Y) {
			if (originalState.hasProperty(HorizontalKineticBlock.HORIZONTAL_FACING))
				return originalState.setValue(HorizontalKineticBlock.HORIZONTAL_FACING, originalState
					.getValue(HorizontalKineticBlock.HORIZONTAL_FACING)
					.getClockWise(targetedFace.getAxis()));
		}

		if (originalState.hasProperty(RotatedPillarKineticBlock.AXIS))
			return originalState.setValue(RotatedPillarKineticBlock.AXIS,
				Direction.fromAxisAndDirection(originalState.getValue(RotatedPillarKineticBlock.AXIS), AxisDirection.POSITIVE)
					.getClockWise(targetedFace.getAxis())
					.getAxis());

		if (!originalState.hasProperty(DirectionalKineticBlock.FACING))
			return originalState;

		Direction stateFacing = originalState.getValue(DirectionalKineticBlock.FACING);

		if (stateFacing.getAxis()
			.equals(targetedFace.getAxis())) {
			if (originalState.hasProperty(DirectionalAxisKineticBlock.AXIS_ALONG_FIRST_COORDINATE))
				return originalState.cycle(DirectionalAxisKineticBlock.AXIS_ALONG_FIRST_COORDINATE);
			else
				return originalState;
		} else {
			do {
				newState = newState.setValue(DirectionalKineticBlock.FACING, newState.getValue(DirectionalKineticBlock.FACING)
					.getClockWise(targetedFace.getAxis()));
				if (targetedFace.getAxis() == Direction.Axis.Y
					&& newState.hasProperty(DirectionalAxisKineticBlock.AXIS_ALONG_FIRST_COORDINATE))
					newState = newState.cycle(DirectionalAxisKineticBlock.AXIS_ALONG_FIRST_COORDINATE);
			} while (newState.getValue(DirectionalKineticBlock.FACING)
				.getAxis()
				.equals(targetedFace.getAxis()));
		}
		return newState;
	}
}
