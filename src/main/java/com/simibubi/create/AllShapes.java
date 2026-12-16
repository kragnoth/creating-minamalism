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

	/** Create: MECHANICAL_ARM = shape(2, 0, 2, 14, 10, 14).add(3, 0, 3, 13, 14, 13). */
	public static final VoxelShape MECHANICAL_ARM =
		Shapes.or(Block.box(2, 0, 2, 14, 10, 14), Block.box(3, 0, 3, 13, 14, 13));

	/** Create: MECHANICAL_ARM_CEILING = shape(2, 6, 2, 14, 16, 14).add(3, 2, 3, 13, 16, 13). */
	public static final VoxelShape MECHANICAL_ARM_CEILING =
		Shapes.or(Block.box(2, 6, 2, 14, 16, 14), Block.box(3, 2, 3, 13, 16, 13));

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
	// L3. Create: REDSTONE_BRIDGE = shape(VERTICAL_TABLET_SHAPE).forDirectional(SOUTH)
	//     .withVerticalShapes(LOGISTICAL_CONTROLLER.get(UP)), LOGISTICAL_CONTROLLER = shape(SQUARE_TABLET_SHAPE).forDirectional(SOUTH)
	public static final VoxelShaper REDSTONE_BRIDGE = VoxelShaper.forDirectional(Block.box(3, 1, -1, 13, 15, 3), Direction.SOUTH)
		.withVerticalShapes(VoxelShaper.forDirectional(Block.box(2, 2, -1, 14, 14, 3), Direction.SOUTH)
			.get(Direction.UP));
	// M4. Create: CRANK / VALVE_HANDLE = shape(..).add(..).forDirectional() (UP); SPEED_CONTROLLER = shape(..).add(..).build().
	public static final VoxelShaper CRANK = VoxelShaper.forDirectional(
		Shapes.or(Block.box(5, 0, 5, 11, 6, 11), Block.box(1, 3, 1, 15, 8, 15)), Direction.UP);
	public static final VoxelShaper VALVE_HANDLE = VoxelShaper.forDirectional(
		Shapes.or(Block.box(5, 0, 5, 11, 4, 11), Block.box(1, 3, 1, 15, 8, 15)), Direction.UP);
	public static final VoxelShape SPEED_CONTROLLER = Shapes.or(Block.box(0, 0, 0, 16, 4, 16),
		Block.box(1, 1, 1, 15, 13, 15), Block.box(0, 8, 0, 16, 14, 16));

	// C1p. Create: SAIL_FRAME_COLLISION = shape(0, 5, 0, 16, 9, 16).erase(2, 0, 2, 14, 16, 14).forDirectional(),
	// SAIL_FRAME = shape(0, 5, 0, 16, 9, 16).forDirectional(), SAIL = shape(0, 5, 0, 16, 10, 16).forDirectional() (UP)
	public static final VoxelShaper SAIL_FRAME_COLLISION = VoxelShaper.forDirectional(
		Shapes.join(Block.box(0, 5, 0, 16, 9, 16), Block.box(2, 0, 2, 14, 16, 14), BooleanOp.ONLY_FIRST), Direction.UP);
	public static final VoxelShaper SAIL_FRAME = VoxelShaper.forDirectional(Block.box(0, 5, 0, 16, 9, 16), Direction.UP);
	public static final VoxelShaper SAIL = VoxelShaper.forDirectional(Block.box(0, 5, 0, 16, 10, 16), Direction.UP);
	// E1: Create: shape(3, 0, 3, 13, 12, 13).add(SIX_VOXEL_POLE.get(Axis.Y))
	public static final VoxelShape BACKTANK = Shapes.or(Block.box(3, 0, 3, 13, 12, 13), Block.box(5, 0, 5, 11, 16, 11));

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

	/** Create: GIRDER_BEAM = shape(4, 2, 0, 12, 14, 16).forHorizontalAxis() (no Y entry). */
	public static final Map<Axis, VoxelShape> GIRDER_BEAM = Map.of(
		Axis.X, Block.box(0, 2, 4, 16, 14, 12),
		Axis.Z, Block.box(4, 2, 0, 12, 14, 16));

	/** Create: GIRDER_BEAM_SHAFT = beam across the shaft + SIX_VOXEL_POLE along it, keyed by the shaft axis. */
	public static final Map<Axis, VoxelShape> GIRDER_BEAM_SHAFT = Map.of(
		Axis.Z, Shapes.or(GIRDER_BEAM.get(Axis.X), SIX_VOXEL_POLE.get(Axis.Z)),
		Axis.X, Shapes.or(GIRDER_BEAM.get(Axis.Z), SIX_VOXEL_POLE.get(Axis.X)));

	/** Create: GIRDER_CROSS = TEN_VOXEL_POLE(Y) + both beams. */
	public static final VoxelShape GIRDER_CROSS = Shapes.or(Block.box(3, 0, 3, 13, 16, 13), GIRDER_BEAM.get(Axis.X),
		GIRDER_BEAM.get(Axis.Z));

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

	/** Create: CASING_12PX = shape(0, 0, 0, 16, 12, 16).forDirectional() (authored UP). */
	public static final VoxelShaper CASING_12PX = VoxelShaper.forDirectional(Block.box(0, 0, 0, 16, 12, 16), Direction.UP);

	/** C3: Create: FOUR_VOXEL_POLE = shape(6, 0, 6, 10, 16, 10).forAxis(). */
	public static final Map<Axis, VoxelShape> FOUR_VOXEL_POLE = axisMap(
		Block.box(0, 6, 6, 16, 10, 10),
		Block.box(6, 0, 6, 10, 16, 10),
		Block.box(6, 6, 0, 10, 10, 16));
	/** C3: Create: shape(vanilla piston head facing UP, short).forDirectional(). */
	public static final VoxelShaper MECHANICAL_PISTON_HEAD = VoxelShaper.forDirectional(
		Shapes.or(Block.box(0, 12, 0, 16, 16, 16), Block.box(6, 0, 6, 10, 12, 10)), Direction.UP);
	/** C3: Create: MECHANICAL_PISTON = CASING_12PX. */
	public static final VoxelShaper MECHANICAL_PISTON = CASING_12PX;
	/** C3: Create: shape(CASING_12PX.get(UP)).add(FOUR_VOXEL_POLE.get(Y)).forDirectional(). */
	public static final VoxelShaper MECHANICAL_PISTON_EXTENDED = VoxelShaper.forDirectional(
		Shapes.or(Block.box(0, 0, 0, 16, 12, 16), Block.box(6, 0, 6, 10, 16, 10)), Direction.UP);
	/** C4: Create: shape(3, 0, 3, 13, 2, 13).add(FOUR_VOXEL_POLE.get(Y)). */
	public static final VoxelShape PULLEY_MAGNET = Shapes.or(Block.box(3, 0, 3, 13, 2, 13), Block.box(6, 0, 6, 10, 16, 10));

	/** Create: DEPLOYER_INTERACTION = shape(CASING_12PX.get(UP)).add(SIX_VOXEL_POLE.get(Axis.Y)).forDirectional(UP). */
	public static final VoxelShaper DEPLOYER_INTERACTION = VoxelShaper.forDirectional(
		Shapes.or(CASING_12PX.get(Direction.UP), SIX_VOXEL_POLE.get(Axis.Y)), Direction.UP);

	// Funnels. Create: the FUNNEL_*/ BELT_FUNNEL_* shapes, built the same way (boxes or'd, then turned).
	public static final VoxelShaper FUNNEL_COLLISION = VoxelShaper.forDirectional(Block.box(0, 0, 0, 16, 4, 16),
		Direction.UP);

	public static final VoxelShaper BELT_FUNNEL_RETRACTED = VoxelShaper.forHorizontal(
		or(Block.box(2, -2, 14, 14, 14, 18), Block.box(0, -5, 8, 16, 16, 14)), Direction.NORTH);

	public static final VoxelShaper BELT_FUNNEL_EXTENDED = VoxelShaper.forHorizontal(
		or(Block.box(2, -2, 14, 14, 14, 18), Block.box(3, -4, 10, 13, 13, 14), Block.box(2, -4, 6, 14, 14, 10),
			Block.box(0, -5, 0, 16, 16, 6)),
		Direction.NORTH);

	public static final VoxelShaper BELT_FUNNEL_PERPENDICULAR = VoxelShaper.forHorizontal(
		or(Block.box(2, -2, 14, 14, 14, 18), Block.box(1, 8, 12, 15, 15, 14), Block.box(0.1, 13, 7, 15.9, 15, 11),
			Block.box(0.1, 9, 8, 15.9, 13, 12), Block.box(0.1, 5, 9, 15.9, 9, 13), Block.box(0.1, 1, 10, 15.9, 5, 14),
			Block.box(0.1, -3, 11, 15.9, 1, 15)),
		Direction.NORTH);

	public static final VoxelShaper FUNNEL_WALL = VoxelShaper.forHorizontal(
		or(Block.box(2, 2, 14, 14, 14, 18), Block.box(1, 8, 12, 15, 15, 14), Block.box(0.1, 13, 7, 15.9, 15, 11),
			Block.box(0.1, 9, 8, 15.9, 13, 12), Block.box(0.1, 5, 9, 15.9, 9, 13), Block.box(0.1, 1, 10, 15.9, 5, 14),
			Block.box(0.1, -1, 11, 15.9, 1, 15)),
		Direction.NORTH);

	public static final VoxelShape FUNNEL_FLOOR =
		or(Block.box(2, -2, 2, 14, 8, 14), Block.box(1, 1, 1, 15, 8, 15), Block.box(0, 4, 0, 16, 10, 16));

	public static final VoxelShape FUNNEL_CEILING =
		or(Block.box(2, 8, 2, 14, 18, 14), Block.box(1, 8, 1, 15, 15, 15), Block.box(0, 6, 0, 16, 12, 16));

	// Chutes. Create: CHUTE and CHUTE_SLOPE (ChuteShapes.createSlope turned from SOUTH).
	public static final VoxelShape CHUTE = or(Block.box(1, 8, 1, 15, 16, 15), Block.box(2, 0, 2, 14, 8, 14));

	public static final VoxelShaper CHUTE_SLOPE =
		VoxelShaper.forHorizontal(com.simibubi.create.content.logistics.chute.ChuteShapes.createSlope(),
			Direction.SOUTH);

	// Steam engine (M1). Create: shape(..).add(..).add(..).forHorizontalAxis() / .forHorizontal(SOUTH).
	public static final VoxelShaper STEAM_ENGINE = VoxelShaper.forHorizontalAxis(
		or(Block.box(1, 0, 1, 15, 3, 15), Block.box(3, 0, 3, 13, 15, 13), Block.box(1, 5, 4, 15, 13, 12)), Axis.Z);
	public static final VoxelShaper STEAM_ENGINE_CEILING = VoxelShaper.forHorizontalAxis(
		or(Block.box(1, 13, 1, 15, 16, 15), Block.box(3, 1, 3, 13, 16, 13), Block.box(1, 3, 4, 15, 11, 12)), Axis.Z);
	public static final VoxelShaper STEAM_ENGINE_WALL = VoxelShaper.forHorizontal(
		or(Block.box(1, 1, 0, 15, 15, 3), Block.box(3, 3, 0, 13, 13, 15), Block.box(1, 4, 5, 15, 12, 13)),
		Direction.SOUTH);

	private static VoxelShape or(VoxelShape first, VoxelShape... rest) {
		VoxelShape shape = first;
		for (VoxelShape other : rest)
			shape = Shapes.or(shape, other);
		return shape;
	}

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
