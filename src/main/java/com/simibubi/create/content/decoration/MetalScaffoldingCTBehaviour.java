package com.simibubi.create.content.decoration;

import org.jspecify.annotations.Nullable;

import com.simibubi.create.Create;
import com.simibubi.create.foundation.block.connected.AllCTTypes;
import com.simibubi.create.foundation.block.connected.CTSpriteShiftEntry;
import com.simibubi.create.foundation.block.connected.CTSpriteShifter;
import com.simibubi.create.foundation.block.connected.HorizontalCTBehaviour;

import net.minecraft.client.renderer.block.BlockAndTintGetter;
import net.minecraft.client.renderer.texture.TextureAtlasSprite;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.Direction.Axis;
import net.minecraft.world.level.block.state.BlockState;

/**
 * Port of Create's {@code MetalScaffoldingCTBehaviour}: the scaffold sides connect horizontally (outside and inside
 * sheets), the top uses its own sheet; only bottom-half scaffolds connect to each other.
 */
public class MetalScaffoldingCTBehaviour extends HorizontalCTBehaviour {

	protected CTSpriteShiftEntry insideShift;

	public MetalScaffoldingCTBehaviour(CTSpriteShiftEntry outsideShift, CTSpriteShiftEntry insideShift,
		CTSpriteShiftEntry topShift) {
		super(outsideShift, topShift);
		this.insideShift = insideShift;
	}

	/**
	 * Create's scaffold CT for one metal ({@code AllSpriteShifts.<METAL>_SCAFFOLD}, {@code _SCAFFOLD_INSIDE}: HORIZONTAL
	 * sheets {@code block/scaffold/<metal>_scaffold[_inside]}), with the metal's casing sheet on top.
	 */
	public static MetalScaffoldingCTBehaviour of(String metal, CTSpriteShiftEntry casing) {
		return new MetalScaffoldingCTBehaviour(horizontal("scaffold/" + metal + "_scaffold"),
			horizontal("scaffold/" + metal + "_scaffold_inside"), casing);
	}

	private static CTSpriteShiftEntry horizontal(String name) {
		return CTSpriteShifter.getCT(AllCTTypes.HORIZONTAL, Create.asResource("block/" + name),
			Create.asResource("block/" + name + "_connected"));
	}

	@Override
	public boolean buildContextForOccludedDirections() {
		return true;
	}

	@Override
	protected boolean isBeingBlocked(BlockState state, BlockAndTintGetter reader, BlockPos pos, BlockPos otherPos,
		Direction face) {
		return face.getAxis() == Axis.Y && super.isBeingBlocked(state, reader, pos, otherPos, face);
	}

	@Override
	public CTSpriteShiftEntry getShift(BlockState state, Direction direction, @Nullable TextureAtlasSprite sprite) {
		if (direction.getAxis() != Axis.Y && sprite == insideShift.getOriginal())
			return insideShift;
		return super.getShift(state, direction, sprite);
	}

	@Override
	public boolean connectsTo(BlockState state, BlockState other, BlockAndTintGetter reader, BlockPos pos,
		BlockPos otherPos, Direction face) {
		return super.connectsTo(state, other, reader, pos, otherPos, face)
			&& state.getValue(MetalScaffoldingBlock.BOTTOM) && other.getValue(MetalScaffoldingBlock.BOTTOM);
	}
}
