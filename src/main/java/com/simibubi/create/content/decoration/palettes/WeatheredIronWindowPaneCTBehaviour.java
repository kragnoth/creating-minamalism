package com.simibubi.create.content.decoration.palettes;

import java.util.List;

import org.jspecify.annotations.Nullable;

import com.simibubi.create.foundation.block.connected.AllCTTypes;
import com.simibubi.create.foundation.block.connected.CTSpriteShiftEntry;
import com.simibubi.create.foundation.block.connected.CTType;
import com.simibubi.create.foundation.block.connected.GlassPaneCTBehaviour;

import net.minecraft.client.renderer.block.BlockAndTintGetter;
import net.minecraft.client.renderer.texture.TextureAtlasSprite;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.Direction.Axis;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.block.state.BlockState;

/** Port of Create's WeatheredIronWindowPaneCTBehaviour (logic unchanged; shifts from {@link WindowSpriteShifts}). */
public class WeatheredIronWindowPaneCTBehaviour extends GlassPaneCTBehaviour {

	private final List<CTSpriteShiftEntry> shifts;

	public WeatheredIronWindowPaneCTBehaviour() {
		super(null);
		this.shifts = WindowSpriteShifts.OLD_FACTORY_WINDOWS;
	}

	@Override
	public @Nullable CTSpriteShiftEntry getShift(BlockState state, RandomSource rand, Direction direction,
		@Nullable TextureAtlasSprite sprite) {
		if (direction.getAxis() == Axis.Y || sprite == null)
			return null;
		CTSpriteShiftEntry entry = shifts.get(rand.nextInt(shifts.size()));
		if (entry.getOriginal() == sprite)
			return entry;
		return super.getShift(state, rand, direction, sprite);
	}

	@Override
	public @Nullable CTSpriteShiftEntry getShift(BlockState state, Direction direction,
		@Nullable TextureAtlasSprite sprite) {
		return null;
	}

	@Override
	public @Nullable CTType getDataType(BlockAndTintGetter world, BlockPos pos, BlockState state,
		Direction direction) {
		return AllCTTypes.RECTANGLE;
	}

}
