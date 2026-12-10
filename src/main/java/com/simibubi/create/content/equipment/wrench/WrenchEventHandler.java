package com.simibubi.create.content.equipment.wrench;

import com.simibubi.create.AllItems;

import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.neoforged.neoforge.common.Tags;
import net.neoforged.neoforge.event.entity.player.PlayerInteractEvent;

/**
 * Port of Create's WrenchEventHandler: other mods' wrenches ({@code c:tools/wrench}) use Create's wrench logic on
 * Create blocks. Registered (HIGH priority) in {@code Create}.
 */
public class WrenchEventHandler {

	public static void useOwnWrenchLogicForCreateBlocks(PlayerInteractEvent.RightClickBlock event) {
		Player player = event.getEntity();
		ItemStack itemStack = event.getItemStack();

		if (event.isCanceled())
			return;
		if (player == null || !player.mayBuild())
			return;
		if (itemStack.isEmpty())
			return;
		if (itemStack.is(AllItems.WRENCH.get()))
			return;
		if (!itemStack.is(Tags.Items.TOOLS_WRENCH))
			return;

		BlockState state = event.getLevel()
			.getBlockState(event.getPos());
		Block block = state.getBlock();

		if (!(block instanceof IWrenchable actor))
			return;

		UseOnContext context = new UseOnContext(player, event.getHand(), event.getHitVec());

		InteractionResult result =
			player.isShiftKeyDown() ? actor.onSneakWrenched(state, context) : actor.onWrenched(state, context);
		event.setCanceled(true);
		event.setCancellationResult(result);
	}

}
