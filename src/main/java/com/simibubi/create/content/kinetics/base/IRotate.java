package com.simibubi.create.content.kinetics.base;

import java.util.Locale;

import com.simibubi.create.content.equipment.wrench.IWrenchable;
import com.simibubi.create.foundation.item.TooltipHelper;
import com.simibubi.create.foundation.utility.CreateLang;
import com.simibubi.create.foundation.utility.LangBuilder;
import com.simibubi.create.infrastructure.config.AllConfigs;

import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.Direction.Axis;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.block.state.BlockState;

/**
 * Port of Create's IRotate (extends IWrenchable, as in Create). The goggle text builders take plain Components
 * instead of Catnip's LangBuilder.
 */
public interface IRotate extends IWrenchable {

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

		/** Create's getFormattedSpeedText: progress bar, level name and RPM, struck through when overstressed. */
		public static LangBuilder getFormattedSpeedText(float speed, boolean overstressed) {
			SpeedLevel speedLevel = of(speed);
			LangBuilder builder = CreateLang.text(TooltipHelper.makeProgressBar(3, speedLevel.ordinal()));

			builder.translate("tooltip.speedRequirement." + speedLevel.name()
					.toLowerCase(Locale.ROOT))
				.space()
				.text("(")
				.add(CreateLang.number(Math.abs(speed)))
				.space()
				.translate("generic.unit.rpm")
				.text(")")
				.space();

			if (overstressed)
				builder.style(ChatFormatting.DARK_GRAY, ChatFormatting.STRIKETHROUGH);
			else
				builder.style(speedLevel.getTextColor());

			return builder;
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

	enum StressImpact {
		LOW(ChatFormatting.YELLOW, ChatFormatting.GREEN),
		MEDIUM(ChatFormatting.GOLD, ChatFormatting.YELLOW),
		HIGH(ChatFormatting.RED, ChatFormatting.GOLD),
		OVERSTRESSED(ChatFormatting.RED, ChatFormatting.RED);

		private final ChatFormatting absoluteColor;
		private final ChatFormatting relativeColor;

		StressImpact(ChatFormatting absoluteColor, ChatFormatting relativeColor) {
			this.absoluteColor = absoluteColor;
			this.relativeColor = relativeColor;
		}

		public ChatFormatting getAbsoluteColor() {
			return absoluteColor;
		}

		public ChatFormatting getRelativeColor() {
			return relativeColor;
		}

		public static StressImpact of(double stressPercent) {
			if (stressPercent > 1)
				return StressImpact.OVERSTRESSED;
			if (stressPercent > .75d)
				return StressImpact.HIGH;
			if (stressPercent > .5d)
				return StressImpact.MEDIUM;
			return StressImpact.LOW;
		}

		/** Create's getFormattedStressText: progress bar, level name and percentage. */
		public static LangBuilder getFormattedStressText(double stressPercent) {
			StressImpact stressLevel = of(stressPercent);
			return CreateLang.text(TooltipHelper.makeProgressBar(3, Math.min(stressLevel.ordinal() + 1, 3)))
				.translate("tooltip.stressImpact." + stressLevel.name()
					.toLowerCase(Locale.ROOT))
				.text(String.format(Locale.ROOT, " (%s%%) ", (int) (stressPercent * 100)))
				.style(stressLevel.getRelativeColor());
		}

		public static boolean isEnabled() {
			return !AllConfigs.disableStress();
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
