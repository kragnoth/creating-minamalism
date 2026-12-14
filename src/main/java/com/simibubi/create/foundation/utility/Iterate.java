package com.simibubi.create.foundation.utility;

import net.minecraft.core.Direction;
import net.minecraft.core.Direction.Axis;

/**
 * Stand-in for the subset of Catnip's {@code net.createmod.catnip.data.Iterate}
 * used by the ported code (Catnip is not part of the Create source).
 */
public class Iterate {

	public static final boolean[] trueAndFalse = { true, false };
	public static final boolean[] falseAndTrue = { false, true };
	public static final int[] zeroAndOne = { 0, 1 };
	public static final int[] positiveAndNegative = { 1, -1 };
	public static final Direction[] directions = Direction.values();
	public static final Direction[] horizontalDirections = { Direction.SOUTH, Direction.WEST, Direction.NORTH, Direction.EAST };
	public static final Axis[] axes = Axis.values();

	private Iterate() {}


	/** Catnip: the positive then the negative direction along {@code axis}. */
	public static Direction[] directionsInAxis(Axis axis) {
		return new Direction[] { Direction.get(Direction.AxisDirection.POSITIVE, axis),
			Direction.get(Direction.AxisDirection.NEGATIVE, axis) };
	}
}
