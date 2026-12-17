package com.simibubi.create.content.decoration.slidingDoor;


import com.simibubi.create.foundation.lib.codecs.CatnipStreamCodecBuilders;
import io.netty.buffer.ByteBuf;
import net.minecraft.core.Direction;
import net.minecraft.network.codec.StreamCodec;


public enum DoorControl {

	ALL, NORTH, EAST, SOUTH, WEST, NONE;

	public static final StreamCodec<ByteBuf, DoorControl> STREAM_CODEC = CatnipStreamCodecBuilders.ofEnum(DoorControl.class);

	public boolean matches(Direction doorDirection) {
		return switch (this) {
		case ALL -> true;
		case NORTH -> doorDirection == Direction.NORTH;
		case EAST -> doorDirection == Direction.EAST;
		case SOUTH -> doorDirection == Direction.SOUTH;
		case WEST -> doorDirection == Direction.WEST;
		default -> false;
		};
	}

	// Create's createWidget(...) (the train station door-control scroll input) is client GUI code that only the
	// station / schedule screens use (T3); it is added there.

}
