package com.simibubi.create.content.decoration.bracket;

import java.util.List;

import org.jspecify.annotations.Nullable;

import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.block.dispatch.BlockStateModelPart;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;

/**
 * Port replacement for Create's {@code BracketedKineticBlockModel} and the bracket half of {@code PipeAttachmentModel}:
 * shafts and pipes are drawn by their block entity renderers here, so the bracket's block model parts are added
 * there (unrotated, in block space) instead of being baked into the block model. Client only.
 */
public final class BracketRenderer {

	private static final RandomSource RANDOM = RandomSource.create();

	/** Adds the parts of {@code be}'s bracket, if it has one. */
	public static void addParts(@Nullable BlockEntity be, List<BlockStateModelPart> parts) {
		BlockState bracket = BracketedBlockEntityBehaviour.of(be)
			.map(BracketedBlockEntityBehaviour::getBracket)
			.orElse(null);
		if (bracket == null)
			return;
		RANDOM.setSeed(42L);
		Minecraft.getInstance()
			.getModelManager()
			.getBlockStateModelSet()
			.get(bracket)
			.collectParts(RANDOM, parts);
	}

	private BracketRenderer() {}
}
