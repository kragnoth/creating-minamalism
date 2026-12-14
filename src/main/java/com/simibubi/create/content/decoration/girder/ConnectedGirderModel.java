package com.simibubi.create.content.decoration.girder;

import java.util.List;

import com.simibubi.create.AllPartialModels;
import com.simibubi.create.foundation.model.CTBlockStateModel;
import com.simibubi.create.foundation.utility.Iterate;

import net.minecraft.client.renderer.block.BlockAndTintGetter;
import net.minecraft.client.renderer.block.dispatch.BlockStateModel;
import net.minecraft.client.renderer.block.dispatch.BlockStateModelPart;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.block.state.BlockState;

/**
 * Port of Create's ConnectedGirderModel: the girder's connected-texture model plus a bracket part on every
 * horizontal side where {@link GirderBlock#isConnected} holds. 26.1.2: Create's {@code ModelData} + {@code getQuads}
 * becomes {@code collectParts} (the bracket partials are added as parts; this model reads neighbours, so it is never
 * cached, like {@link CTBlockStateModel}).
 */
public class ConnectedGirderModel extends CTBlockStateModel {

	public ConnectedGirderModel(BlockStateModel originalModel) {
		super(originalModel, new GirderCTBehaviour());
	}

	@Override
	public void collectParts(BlockAndTintGetter level, BlockPos pos, BlockState state, RandomSource random,
		List<BlockStateModelPart> parts) {
		super.collectParts(level, pos, state, random, parts);
		for (Direction d : Iterate.horizontalDirections) {
			if (!GirderBlock.isConnected(level, pos, state, d))
				continue;
			BlockStateModelPart bracket = AllPartialModels.METAL_GIRDER_BRACKETS.get(d)
				.get();
			if (bracket != null)
				parts.add(bracket);
		}
	}
}
