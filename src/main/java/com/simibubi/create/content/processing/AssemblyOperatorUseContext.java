package com.simibubi.create.content.processing;

import org.jspecify.annotations.Nullable;

import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.BlockHitResult;

/** Port of Create's AssemblyOperatorUseContext (unchanged). */
public class AssemblyOperatorUseContext extends BlockPlaceContext {

	public AssemblyOperatorUseContext(Level level, @Nullable Player player, InteractionHand hand, ItemStack stack,
		BlockHitResult hit) {
		super(level, player, hand, stack, hit);
	}

}
