package com.simibubi.create.content.logistics.chute;

import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

import com.simibubi.create.AllShapes;
import com.simibubi.create.content.logistics.chute.ChuteBlock.Shape;

import net.minecraft.core.Direction;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.shapes.BooleanOp;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;

/** Port of Create's ChuteShapes (the cache maps are concurrent: shapes are asked for from several threads). */
public class ChuteShapes {

	static final Map<BlockState, VoxelShape> cache = new ConcurrentHashMap<>();
	static final Map<BlockState, VoxelShape> collisionCache = new ConcurrentHashMap<>();

	public static final VoxelShape INTERSECTION_MASK = Block.box(0, -16, 0, 16, 16, 16);
	public static final VoxelShape COLLISION_MASK = Block.box(0, 0, 0, 16, 24, 16);

	public static VoxelShape createShape(BlockState state) {
		Direction direction = state.getValue(ChuteBlock.FACING);
		Shape shape = state.getValue(ChuteBlock.SHAPE);

		boolean intersection = shape == Shape.INTERSECTION || shape == Shape.ENCASED;
		if (direction == Direction.DOWN)
			return intersection ? Shapes.block() : AllShapes.CHUTE;

		VoxelShape combineWith = intersection ? Shapes.block() : Shapes.empty();
		VoxelShape result = Shapes.or(combineWith, AllShapes.CHUTE_SLOPE.get(direction));
		if (intersection)
			result = Shapes.joinUnoptimized(INTERSECTION_MASK, result, BooleanOp.AND);
		return result;
	}

	public static VoxelShape getShape(BlockState state) {
		return cache.computeIfAbsent(state, ChuteShapes::createShape);
	}

	public static VoxelShape getCollisionShape(BlockState state) {
		return collisionCache.computeIfAbsent(state,
			s -> Shapes.joinUnoptimized(COLLISION_MASK, getShape(s), BooleanOp.AND));
	}

	public static final VoxelShape PANEL = Block.box(1, -15, 0, 15, 4, 1);

	public static VoxelShape createSlope() {
		VoxelShape shape = Shapes.empty();
		for (int i = 0; i < 16; i++) {
			float offset = i / 16f;
			shape = Shapes.join(shape, PANEL.move(0, offset, offset), BooleanOp.OR);
		}
		return shape;
	}

}
