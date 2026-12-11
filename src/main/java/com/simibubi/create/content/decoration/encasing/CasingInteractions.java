package com.simibubi.create.content.decoration.encasing;

import com.simibubi.create.content.kinetics.base.KineticBlockEntity;
import com.simibubi.create.content.kinetics.simpleRelays.encased.EncasedCogwheelBlock;
import com.simibubi.create.foundation.utility.BlockHelper;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.Direction.AxisDirection;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.LevelEvent;
import net.minecraft.world.level.block.state.BlockState;
import net.neoforged.neoforge.event.entity.player.PlayerInteractEvent;

/**
 * NOT in Create: casing interactions layered on top of Create's encasing API through an event, so no
 * Create-ported class changes and they work for every encased block registered through
 * {@link EncasingRegistry}, including ones other mods add the Create way.
 * <ul>
 * <li><b>Live casing swap:</b> right-click an encased block with the casing of another registered variant of
 * the same base block: it becomes that variant (all shared block state properties carried over). Clicking
 * with its own casing, or sneaking, does nothing here (normal block placement, as in Create).</li>
 * <li><b>Remove casing (extra input):</b> sneak + right-click with an empty main hand turns an encased
 * block back into its base block (Create does this with a sneak-wrench, which also works since phase I).</li>
 * <li><b>Shaft end toggle (extra input):</b> right-click an encased cogwheel's axis face with an empty main
 * hand to toggle the shaft end on that side (Create: wrench on that face).</li>
 * </ul>
 * The wrench (phase I) does both the Create way; the two empty-hand inputs stay as extras.
 */
public class CasingInteractions {

	public static void onRightClickBlock(PlayerInteractEvent.RightClickBlock event) {
		if (event.getHand() != InteractionHand.MAIN_HAND)
			return;
		Level level = event.getLevel();
		BlockPos pos = event.getPos();
		BlockState state = level.getBlockState(pos);
		if (!(state.getBlock() instanceof EncasedBlock))
			return;
		Player player = event.getEntity();
		ItemStack held = player.getMainHandItem();
		Block base = EncasingRegistry.getBase(state.getBlock());

		InteractionResult result = InteractionResult.PASS;
		if (!held.isEmpty()) {
			if (!player.isShiftKeyDown() && base != null)
				result = trySwap(state, level, pos, held, base);
		} else if (player.isShiftKeyDown()) {
			if (base != null)
				result = removeCasing(state, level, pos, base);
		} else if (state.getBlock() instanceof EncasedCogwheelBlock) {
			result = toggleShaft(state, level, pos, event.getFace());
		}

		if (result.consumesAction()) {
			event.setCanceled(true);
			event.setCancellationResult(result);
		}
	}

	private static InteractionResult trySwap(BlockState state, Level level, BlockPos pos, ItemStack held, Block base) {
		for (Block variant : EncasingRegistry.getVariants(base)) {
			if (variant == state.getBlock() || !(variant instanceof EncasedBlock encased))
				continue;
			if (encased.getCasing()
				.asItem() != held.getItem())
				continue;
			if (!level.isClientSide()) {
				KineticBlockEntity.switchToBlockState(level, pos,
					BlockHelper.copyProperties(state, variant.defaultBlockState()));
				if (variant instanceof EncasableBlock encasable)
					encasable.playEncaseSound(level, pos);
				else
					playSound(level, pos);
			}
			return InteractionResult.SUCCESS;
		}
		return InteractionResult.PASS;
	}

	private static InteractionResult removeCasing(BlockState state, Level level, BlockPos pos, Block base) {
		if (!level.isClientSide()) {
			level.levelEvent(LevelEvent.PARTICLES_DESTROY_BLOCK, pos, Block.getId(state));
			KineticBlockEntity.switchToBlockState(level, pos, BlockHelper.copyProperties(state, base.defaultBlockState()));
		}
		return InteractionResult.SUCCESS;
	}

	private static InteractionResult toggleShaft(BlockState state, Level level, BlockPos pos, Direction face) {
		if (face == null || face.getAxis() != state.getValue(EncasedCogwheelBlock.AXIS))
			return InteractionResult.PASS;
		if (!level.isClientSide()) {
			KineticBlockEntity.switchToBlockState(level, pos, state.cycle(
				face.getAxisDirection() == AxisDirection.POSITIVE ? EncasedCogwheelBlock.TOP_SHAFT
					: EncasedCogwheelBlock.BOTTOM_SHAFT));
			// Create's IWrenchable.playRotateSound
			level.playSound(null, pos, SoundEvents.ITEM_FRAME_ROTATE_ITEM, SoundSource.BLOCKS, 1, .75f);
		}
		return InteractionResult.SUCCESS;
	}

	private static void playSound(Level level, BlockPos pos) {
		var soundType = level.getBlockState(pos)
			.getSoundType(level, pos, null);
		level.playSound(null, pos, soundType.getPlaceSound(), SoundSource.BLOCKS, (soundType.getVolume() + 1.0F) / 2.0F,
			soundType.getPitch() * 0.8F);
	}

}
