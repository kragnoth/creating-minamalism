package com.simibubi.create.content.decoration.encasing;

import com.simibubi.create.content.kinetics.base.KineticBlockEntity;

import net.minecraft.core.BlockPos;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.LevelEvent;
import net.minecraft.world.level.block.state.BlockState;

/**
 * Port of Create's EncasedBlock, reworked for the {@link CasingType#PROPERTY casing} property: one encased
 * block serves every casing. {@link #encase} turns the base block's state into this block's state;
 * {@link #unencase} turns it back.
 */
public interface EncasedBlock {

	/** The block this is an encased version of (what it drops and turns back into). */
	Block getBaseBlock();

	/** The encased state for {@code baseState} wearing {@code casing}. */
	BlockState getEncasedState(BlockState baseState, Level level, BlockPos pos, CasingType casing);

	/** The base block state this encased state turns back into. */
	BlockState getBaseState(BlockState encasedState);

	default void encase(BlockState baseState, Level level, BlockPos pos, CasingType casing) {
		KineticBlockEntity.switchToBlockState(level, pos, getEncasedState(baseState, level, pos, casing));
	}

	/** Create's sneak-wrench: break-particles of the casing, then back to the base block. */
	default void unencase(BlockState encasedState, Level level, BlockPos pos) {
		level.levelEvent(LevelEvent.PARTICLES_DESTROY_BLOCK, pos, Block.getId(encasedState));
		KineticBlockEntity.switchToBlockState(level, pos, getBaseState(encasedState));
	}

}
