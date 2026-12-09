package com.simibubi.create.content.kinetics.base;

import com.simibubi.create.infrastructure.config.AllConfigs;

import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.Direction.Axis;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.block.state.BlockState;

/**
 * Port of Create's IRotate. Wrench support (IWrenchable) and the stress tooltip
 * helpers are not part of the first pass.
 */
public interface IRotate {

	enum SpeedLevel {
		NONE(ChatFormatting.DARK_GRAY, 0x000000, 0),
		SLOW(ChatFormatting.GREEN, 0x22FF22, 10),
		MEDIUM(ChatFormatting.AQUA, 0x0084FF, 20),
		FAST(ChatFormatting.LIGHT_PURPLE, 0xFF55FF, 30);

		private final ChatFormatting textColor;
		private final int color;
		private final int particleSpeed;

		SpeedLevel(ChatFormatting textColor, int color, int particleSpeed) {
			this.textColor = textColor;
			this.color = color;
			this.particleSpeed = particleSpeed;
		}

		public ChatFormatting getTextColor() {
			return textColor;
		}

		public int getColor() {
			return color;
		}

		public int getParticleSpeed() {
			return particleSpeed;
		}

		public float getSpeedValue() {
			return switch (this) {
				case FAST -> AllConfigs.fastSpeed();
				case MEDIUM -> AllConfigs.mediumSpeed();
				case SLOW -> 1;
				case NONE -> 0;
			};
		}

		public static SpeedLevel of(float speed) {
			speed = Math.abs(speed);
			if (speed >= AllConfigs.fastSpeed())
				return FAST;
			if (speed >= AllConfigs.mediumSpeed())
				return MEDIUM;
			if (speed >= 1)
				return SLOW;
			return NONE;
		}
	}

	boolean hasShaftTowards(LevelReader world, BlockPos pos, BlockState state, Direction face);

	Axis getRotationAxis(BlockState state);

	default SpeedLevel getMinimumRequiredSpeedLevel() {
		return SpeedLevel.NONE;
	}

	default boolean hideStressImpact() {
		return false;
	}

}
