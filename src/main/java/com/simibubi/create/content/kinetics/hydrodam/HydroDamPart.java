package com.simibubi.create.content.kinetics.hydrodam;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.util.StringRepresentable;

/**
 * The six cells of a hydro dam segment: 2 deep (D0 upstream, D1 downstream) x 3 high (H0 bottom,
 * H2 top / crest) x 1 wide. D0H0 is the master block; the other five are structure blocks.
 */
public enum HydroDamPart implements StringRepresentable {

	D0H0(0, 0), D0H1(0, 1), D0H2(0, 2), D1H0(1, 0), D1H1(1, 1), D1H2(1, 2);

	public final int depth;
	public final int height;
	private final String serializedName;

	HydroDamPart(int depth, int height) {
		this.depth = depth;
		this.height = height;
		this.serializedName = name().toLowerCase();
	}

	/** Where this cell sits relative to the master, for a dam whose water flows towards {@code facing}. */
	public BlockPos offset(Direction facing) {
		return new BlockPos(0, height, 0).relative(facing, depth);
	}

	@Override
	public String getSerializedName() {
		return serializedName;
	}

}
