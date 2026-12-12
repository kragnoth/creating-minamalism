package com.simibubi.create.api.event;

import org.jspecify.annotations.Nullable;

import net.minecraft.core.BlockPos;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.material.Fluid;
import net.neoforged.bus.api.Event;

/**
 * Port of Create's PipeCollisionEvent (same API): fired when two fluids meet in a pipe ({@link Flow}) or when a
 * fluid in a pipe meets a fluid in the world ({@link Spill}). If it is not null, the event's BlockState is placed in
 * the world after firing.
 */
public class PipeCollisionEvent extends Event {

	protected final Fluid firstFluid, secondFluid;
	private final Level level;
	private final BlockPos pos;
	private @Nullable BlockState state;

	protected PipeCollisionEvent(Level level, BlockPos pos, Fluid firstFluid, Fluid secondFluid,
		@Nullable BlockState defaultState) {
		this.level = level;
		this.pos = pos;
		this.firstFluid = firstFluid;
		this.secondFluid = secondFluid;
		this.state = defaultState;
	}

	public Level getLevel() {
		return level;
	}

	public BlockPos getPos() {
		return pos;
	}

	public @Nullable BlockState getState() {
		return state;
	}

	public void setState(@Nullable BlockState state) {
		this.state = state;
	}

	public static class Flow extends PipeCollisionEvent {

		public Flow(Level level, BlockPos pos, Fluid firstFluid, Fluid secondFluid, @Nullable BlockState defaultState) {
			super(level, pos, firstFluid, secondFluid, defaultState);
		}

		public Fluid getFirstFluid() {
			return firstFluid;
		}

		public Fluid getSecondFluid() {
			return secondFluid;
		}
	}

	public static class Spill extends PipeCollisionEvent {

		public Spill(Level level, BlockPos pos, Fluid worldFluid, Fluid pipeFluid, @Nullable BlockState defaultState) {
			super(level, pos, worldFluid, pipeFluid, defaultState);
		}

		public Fluid getWorldFluid() {
			return firstFluid;
		}

		public Fluid getPipeFluid() {
			return secondFluid;
		}
	}
}
