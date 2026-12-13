package com.simibubi.create.foundation.lib.math;

// Adapted from Catnip (MIT, (c) The Create Team; see licenses/Catnip-Ponder-LICENSE) via Create Fly's 26.1 port (CC0).

import java.util.Locale;

import net.minecraft.core.Direction;
import net.minecraft.core.Direction.Axis;
import net.minecraft.core.Direction.AxisDirection;
import net.minecraft.util.StringRepresentable;

public enum Pointing implements StringRepresentable {
	UP(0), LEFT(270), DOWN(180), RIGHT(90);

	private final int xRotation;

	Pointing(int xRotation) {
		this.xRotation = xRotation;
	}

	@Override
	public String getSerializedName() {
		return name().toLowerCase(Locale.ROOT);
	}

	public int getXRotation() {
		return xRotation;
	}

	public Direction getCombinedDirection(Direction direction) {
		Axis axis = direction.getAxis();
		Direction top = axis == Axis.Y ? Direction.SOUTH : Direction.UP;
		int rotations = direction.getAxisDirection() == AxisDirection.NEGATIVE ? 4 - ordinal() : ordinal();
		for (int i = 0; i < rotations; i++)
			top = top.getClockWise(axis);
		return top;
	}

}
