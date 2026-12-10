package com.simibubi.create.content.kinetics.hydrodam;

import com.simibubi.create.content.kinetics.base.KineticBlockEntity;

import net.minecraft.core.BlockPos;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;

/**
 * Block entity of the hydro dam housing master. Phase 6b (part): a plain kinetic relay along the width axis,
 * so the shaft renders and passes rotation along a row of housings. Generating from the adjacent dam (a
 * GeneratingKineticBlockEntity with speed / capacity while the dam has {@code flowing=true}) comes next.
 */
public class HydroDamHousingBlockEntity extends KineticBlockEntity {

	public HydroDamHousingBlockEntity(BlockEntityType<?> type, BlockPos pos, BlockState state) {
		super(type, pos, state);
	}

}
