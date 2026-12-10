package com.simibubi.create.content.decoration.encasing;

import com.simibubi.create.content.kinetics.base.KineticBlockEntity;

import net.minecraft.core.BlockPos;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.state.BlockState;

/**
 * Casing interactions shared by every encasable / cased block (Create's EncasableBlock#tryEncase plus the
 * live casing swap, which is not in Create). Blocks call these from {@code useItemOn}; a PASS result lets
 * the held item do its normal thing (e.g. place the casing block).
 */
public class Casings {

	/** Base block (shaft, cog, ...) clicked with a casing item: encase it. The casing is not used up (Create). */
	public static InteractionResult tryEncase(BlockState state, Level level, BlockPos pos, ItemStack held,
		Player player) {
		CasingType casing = CasingType.fromItem(held);
		if (casing == null)
			return InteractionResult.PASS;
		if (!(EncasingRegistry.getEncased(state.getBlock()) instanceof EncasedBlock encased))
			return InteractionResult.PASS;
		if (level.isClientSide())
			return InteractionResult.SUCCESS;
		encased.encase(state, level, pos, casing);
		playEncaseSound(level, pos);
		return InteractionResult.SUCCESS;
	}

	/**
	 * Live casing swap (not in Create): a block with the {@link CasingType#PROPERTY casing} property clicked
	 * with a different casing item changes casing in place. Same block, block entity and network, so the
	 * swap never re-propagates rotation. Same casing (or not a casing) = PASS.
	 */
	public static InteractionResult trySwap(BlockState state, Level level, BlockPos pos, ItemStack held) {
		CasingType casing = CasingType.fromItem(held);
		if (casing == null || !state.hasProperty(CasingType.PROPERTY) || state.getValue(CasingType.PROPERTY) == casing)
			return InteractionResult.PASS;
		if (level.isClientSide())
			return InteractionResult.SUCCESS;
		BlockState swapped = state.setValue(CasingType.PROPERTY, casing);
		if (level.getBlockEntity(pos) instanceof KineticBlockEntity)
			KineticBlockEntity.switchToBlockState(level, pos, swapped);
		else
			level.setBlock(pos, swapped, Block.UPDATE_ALL);
		playEncaseSound(level, pos);
		return InteractionResult.SUCCESS;
	}

	/** Create's EncasableBlock#playEncaseSound. */
	public static void playEncaseSound(Level level, BlockPos pos) {
		SoundType soundType = level.getBlockState(pos)
			.getSoundType();
		level.playSound(null, pos, soundType.getPlaceSound(), SoundSource.BLOCKS, (soundType.getVolume() + 1.0F) / 2.0F,
			soundType.getPitch() * 0.8F);
	}

}
