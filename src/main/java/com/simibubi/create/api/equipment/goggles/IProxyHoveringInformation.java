package com.simibubi.create.api.equipment.goggles;

import net.minecraft.core.BlockPos;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;

/**
 * Port of Create's IProxyHoveringInformation. Implement this interface on a block (e.g. a multiblock part) whose
 * overlay should show the information of another position.
 */
public interface IProxyHoveringInformation {
	BlockPos getInformationSource(Level level, BlockPos pos, BlockState state);
}
