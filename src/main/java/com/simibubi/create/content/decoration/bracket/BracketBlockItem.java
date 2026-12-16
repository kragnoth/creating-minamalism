package com.simibubi.create.content.decoration.bracket;

import java.util.Optional;

import com.simibubi.create.foundation.blockEntity.behaviour.BlockEntityBehaviour;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;

/**
 * Port of Create's {@code BracketBlockItem}: right-click a shaft, cogwheel or straight pipe to attach (or swap) a
 * bracket on the clicked side; the replaced bracket comes back to the player.
 */
public class BracketBlockItem extends BlockItem {

	public BracketBlockItem(Block block, Properties properties) {
		super(block, properties);
	}

	@Override
	public InteractionResult useOn(UseOnContext context) {
		Level level = context.getLevel();
		BlockPos pos = context.getClickedPos();
		BlockState state = level.getBlockState(pos);
		BracketBlock bracketBlock = (BracketBlock) getBlock();
		Player player = context.getPlayer();

		BracketedBlockEntityBehaviour behaviour =
			BlockEntityBehaviour.get(level, pos, BracketedBlockEntityBehaviour.TYPE);
		if (behaviour == null || !behaviour.canHaveBracket())
			return InteractionResult.FAIL;
		if (level.isClientSide())
			return InteractionResult.SUCCESS;

		Optional<BlockState> suitable = bracketBlock.getSuitableBracket(state, context.getClickedFace());
		if (suitable.isEmpty() && player != null)
			suitable = bracketBlock.getSuitableBracket(state, Direction.orderedByNearest(player)[0].getOpposite());
		if (suitable.isEmpty())
			return InteractionResult.SUCCESS;

		BlockState bracket = behaviour.getBracket();
		BlockState newBracket = suitable.get();
		if (bracket == newBracket)
			return InteractionResult.SUCCESS;

		level.playSound(null, pos, newBracket.getSoundType()
			.getPlaceSound(), SoundSource.BLOCKS, 0.75f, 1);
		behaviour.applyBracket(newBracket);

		if (player == null || !player.isCreative()) {
			context.getItemInHand()
				.shrink(1);
			if (bracket != null) {
				ItemStack returned = new ItemStack(bracket.getBlock());
				if (player == null)
					Block.popResource(level, pos, returned);
				else
					player.getInventory()
						.placeItemBackInInventory(returned);
			}
		}
		return InteractionResult.SUCCESS;
	}
}
