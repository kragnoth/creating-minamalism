package com.simibubi.create.content.kinetics.hydrodam;

import net.minecraft.core.Direction;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;

/**
 * Hitboxes of the six cells. The segment is a plain rectangular 2 deep x 3 high x 1 wide box; the
 * only departure from full cubes is the walkway on top, recessed 2 px below the block top with a
 * 4 px parapet on the upstream edge (D0) and the downstream edge (D1). The intake and outlet
 * recesses are visual only (the interior is faked), so they are not in the shape.
 * The block models in assets/create/models/block/hydro_dam/ draw the same thing; keep them in sync.
 */
public final class HydroDamProfile {

	private static final VoxelShape[][][] SHAPES = new VoxelShape[4][2][3];

	static {
		for (Direction facing : Direction.Plane.HORIZONTAL)
			for (HydroDamPart part : HydroDamPart.values())
				SHAPES[facing.get2DDataValue()][part.depth][part.height] = build(facing, part);
	}

	private HydroDamProfile() {}

	public static VoxelShape shape(Direction facing, HydroDamPart part) {
		return SHAPES[facing.get2DDataValue()][part.depth][part.height];
	}

	private static VoxelShape build(Direction facing, HydroDamPart part) {
		if (part.height < 2)
			return Shapes.block();
		// Model space is facing NORTH: upstream is the south edge, the flow runs towards -z.
		VoxelShape deck = rotatedBox(facing, 0, 0, 0, 16, 14, 16);
		VoxelShape parapet = part.depth == 0 ? rotatedBox(facing, 0, 14, 12, 16, 16, 16)
			: rotatedBox(facing, 0, 14, 0, 16, 16, 4);
		return Shapes.or(deck, parapet);
	}

	private static VoxelShape rotatedBox(Direction facing, double x1, double y1, double z1, double x2, double y2,
		double z2) {
		double[] a = rotate(facing, x1, z1);
		double[] b = rotate(facing, x2, z2);
		return Block.box(Math.min(a[0], b[0]), y1, Math.min(a[1], b[1]), Math.max(a[0], b[0]), y2,
			Math.max(a[1], b[1]));
	}

	/** Same turn as the blockstate's y rotation: north 0, east 90, south 180, west 270. */
	private static double[] rotate(Direction facing, double x, double z) {
		return switch (facing) {
		case EAST -> new double[] {16 - z, x};
		case SOUTH -> new double[] {16 - x, 16 - z};
		case WEST -> new double[] {z, 16 - x};
		default -> new double[] {x, z};
		};
	}

}
