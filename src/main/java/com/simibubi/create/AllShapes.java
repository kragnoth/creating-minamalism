package com.simibubi.create;

import java.util.EnumMap;
import java.util.Map;

import com.simibubi.create.foundation.lib.math.VoxelShaper;

import net.minecraft.core.Direction;
import net.minecraft.core.Direction.Axis;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.phys.shapes.BooleanOp;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;

/**
 * The subset of Create's AllShapes needed by the ported blocks. Create builds these with
 * Catnip's VoxelShaper; here the per-axis/per-facing variants are written out directly.
 */
public class AllShapes {

	/** Create: HEATER_BLOCK_SHAPE. */
	public static final VoxelShape HEATER_BLOCK_SHAPE = Block.box(1, 0, 1, 15, 14, 15);

	/** Create: HEATER_BLOCK_SPECIAL_COLLISION_SHAPE (what the empty collision context sees: the low base). */
	public static final VoxelShape HEATER_BLOCK_SPECIAL_COLLISION_SHAPE = Block.box(0, 0, 0, 16, 4, 16);

	/** Create: shape(1, 2, 1, 15, 14, 15).add(2, 0, 2, 14, 16, 14). */
	public static final VoxelShape SPOUT = Shapes.or(Block.box(1, 2, 1, 15, 14, 15), Block.box(2, 0, 2, 14, 16, 14));

	/** Create: CASING_13PX (UP). */
	public static final VoxelShape CASING_13PX_UP = Block.box(0, 0, 0, 16, 13, 16);

	/** Create: shape(0, 2, 0, 16, 16, 16).erase(2, 2, 2, 14, 16, 14).add(2, 0, 2, 14, 2, 14). */
	public static final VoxelShape BASIN_BLOCK_SHAPE = Shapes.or(
		Shapes.join(Block.box(0, 2, 0, 16, 16, 16), Block.box(2, 2, 2, 14, 16, 14), BooleanOp.ONLY_FIRST),
		Block.box(2, 0, 2, 14, 2, 14));

	/** Create: shape(0, 2, 0, 16, 16, 16).add(2, 0, 2, 14, 2, 14). */
	public static final VoxelShape BASIN_RAYTRACE_SHAPE =
		Shapes.or(Block.box(0, 2, 0, 16, 16, 16), Block.box(2, 0, 2, 14, 2, 14));

	/** Create: shape(0, 2, 0, 16, 13, 16).erase(2, 5, 2, 14, 16, 14).add(2, 0, 2, 14, 2, 14); what item entities collide with. */
	public static final VoxelShape BASIN_COLLISION_SHAPE = Shapes.or(
		Shapes.join(Block.box(0, 2, 0, 16, 13, 16), Block.box(2, 5, 2, 14, 16, 14), BooleanOp.ONLY_FIRST),
		Block.box(2, 0, 2, 14, 2, 14));

	/** Create: PUMP = shape(2, 0, 2, 14, 16, 14).forDirectional(UP). */
	public static final VoxelShaper PUMP = VoxelShaper.forDirectional(Block.box(2, 0, 2, 14, 16, 14), Direction.UP);

	/** Create: EIGHT_VOXEL_POLE (glass pipes). */
	public static final Map<Axis, VoxelShape> EIGHT_VOXEL_POLE = axisMap(
		Block.box(0, 4, 4, 16, 12, 12),
		Block.box(4, 0, 4, 12, 16, 12),
		Block.box(4, 4, 0, 12, 12, 16));

	public static final Map<Axis, VoxelShape> SIX_VOXEL_POLE = axisMap(
		Block.box(0, 5, 5, 16, 11, 11),
		Block.box(5, 0, 5, 11, 16, 11),
		Block.box(5, 5, 0, 11, 11, 16));

	public static final Map<Axis, VoxelShape> SMALL_GEAR = axisMap(
		Shapes.or(Block.box(6, 2, 2, 10, 14, 14), SIX_VOXEL_POLE.get(Axis.X)),
		Shapes.or(Block.box(2, 6, 2, 14, 10, 14), SIX_VOXEL_POLE.get(Axis.Y)),
		Shapes.or(Block.box(2, 2, 6, 14, 14, 10), SIX_VOXEL_POLE.get(Axis.Z)));

	public static final Map<Axis, VoxelShape> LARGE_GEAR = axisMap(
		Shapes.or(Block.box(6, 0, 0, 10, 16, 16), SIX_VOXEL_POLE.get(Axis.X)),
		Shapes.or(Block.box(0, 6, 0, 16, 10, 16), SIX_VOXEL_POLE.get(Axis.Y)),
		Shapes.or(Block.box(0, 0, 6, 16, 16, 10), SIX_VOXEL_POLE.get(Axis.Z)));

	/** Create: shape(3, 0, 3, 13, 14, 13).forDirectional() - body sits behind the facing side. */
	public static final Map<Direction, VoxelShape> MOTOR_BLOCK = directionMap(
		Block.box(3, 2, 3, 13, 16, 13), // DOWN
		Block.box(3, 0, 3, 13, 14, 13), // UP
		Block.box(3, 3, 2, 13, 13, 16), // NORTH
		Block.box(3, 3, 0, 13, 13, 14), // SOUTH
		Block.box(2, 3, 3, 16, 13, 13), // WEST
		Block.box(0, 3, 3, 14, 13, 13)); // EAST

	/** Create: CASING_14PX.get(DOWN) - what players collide with / outline on the press. */
	/** Create: CRUSHING_WHEEL_COLLISION_SHAPE, the whole block. */
	public static final VoxelShape CRUSHING_WHEEL_COLLISION_SHAPE = Block.box(0, 0, 0, 16, 16, 16);

	/** Create: shape(0, 0, 0, 16, 13, 16).forDirectional(DOWN) - 13 px deep from the facing side. */
	public static final Map<Direction, VoxelShape> CRUSHING_WHEEL_CONTROLLER_COLLISION = directionMap(
		Block.box(0, 0, 0, 16, 13, 16), // DOWN
		Block.box(0, 3, 0, 16, 16, 16), // UP
		Block.box(0, 0, 0, 16, 16, 13), // NORTH
		Block.box(0, 0, 3, 16, 16, 16), // SOUTH
		Block.box(0, 0, 0, 13, 16, 16), // WEST
		Block.box(3, 0, 0, 16, 16, 16)); // EAST

	/** Create: MILLSTONE. */
	public static final VoxelShape MILLSTONE = Shapes.or(Block.box(0, 0, 0, 16, 6, 16), Block.box(2, 6, 2, 14, 16, 14));

	public static final VoxelShape CASING_14PX_DOWN = Block.box(0, 2, 0, 16, 16, 16);

	/** Create: a full block with the middle column cut out, so items below are reachable. */
	public static final VoxelShape MECHANICAL_PROCESSOR_SHAPE =
		Shapes.join(Shapes.block(), Block.box(4, 0, 4, 12, 16, 12), BooleanOp.ONLY_FIRST);

	private static Map<Axis, VoxelShape> axisMap(VoxelShape x, VoxelShape y, VoxelShape z) {
		Map<Axis, VoxelShape> map = new EnumMap<>(Axis.class);
		map.put(Axis.X, x);
		map.put(Axis.Y, y);
		map.put(Axis.Z, z);
		return map;
	}

	private static Map<Direction, VoxelShape> directionMap(VoxelShape down, VoxelShape up, VoxelShape north,
		VoxelShape south, VoxelShape west, VoxelShape east) {
		Map<Direction, VoxelShape> map = new EnumMap<>(Direction.class);
		map.put(Direction.DOWN, down);
		map.put(Direction.UP, up);
		map.put(Direction.NORTH, north);
		map.put(Direction.SOUTH, south);
		map.put(Direction.WEST, west);
		map.put(Direction.EAST, east);
		return map;
	}

}
