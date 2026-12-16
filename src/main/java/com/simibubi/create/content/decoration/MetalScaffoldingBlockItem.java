package com.simibubi.create.content.decoration;

import org.jspecify.annotations.Nullable;

import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ScaffoldingBlockItem;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;

/**
 * Port of Create's {@code MetalScaffoldingBlockItem}: vanilla scaffolding placement (click a scaffold to extend the
 * column up, or sideways up to 7 blocks), matching this item's own block instead of vanilla scaffolding.
 */
public class MetalScaffoldingBlockItem extends ScaffoldingBlockItem {

	public MetalScaffoldingBlockItem(Block block, Properties properties) {
		super(block, properties);
	}

	@Override
	public @Nullable BlockPlaceContext updatePlacementContext(BlockPlaceContext context) {
		BlockPos pos = context.getClickedPos();
		Level level = context.getLevel();
		BlockState state = level.getBlockState(pos);
		Block block = getBlock();
		if (!state.is(block))
			return context;

		Direction direction;
		if (context.isSecondaryUseActive())
			direction = context.isInside() ? context.getClickedFace()
				.getOpposite() : context.getClickedFace();
		else
			direction = context.getClickedFace() == Direction.UP ? context.getHorizontalDirection() : Direction.UP;

		int i = 0;
		BlockPos.MutableBlockPos cursor = pos.mutable()
			.move(direction);
		while (i < 7) {
			if (!level.isClientSide() && !level.isInWorldBounds(cursor)) {
				Player player = context.getPlayer();
				int maxY = level.getMaxY();
				if (player instanceof ServerPlayer sp && cursor.getY() > maxY)
					sp.sendSystemMessage(Component.translatable("build.tooHigh", maxY)
						.withStyle(ChatFormatting.RED), true);
				break;
			}
			state = level.getBlockState(cursor);
			if (!state.is(block)) {
				if (state.canBeReplaced(context))
					return BlockPlaceContext.at(context, cursor, direction);
				break;
			}
			cursor.move(direction);
			if (direction.getAxis()
				.isHorizontal())
				i++;
		}
		return null;
	}
}
