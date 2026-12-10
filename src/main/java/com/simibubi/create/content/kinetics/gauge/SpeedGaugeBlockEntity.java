package com.simibubi.create.content.kinetics.gauge;

import java.util.List;

import com.simibubi.create.content.kinetics.base.IRotate.SpeedLevel;
import com.simibubi.create.foundation.utility.CreateLang;
import com.simibubi.create.infrastructure.config.AllConfigs;

import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.util.Mth;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;

/** Port of Create's SpeedGaugeBlockEntity (ComputerCraft peripheral not ported). */
public class SpeedGaugeBlockEntity extends GaugeBlockEntity {

	public SpeedGaugeBlockEntity(BlockEntityType<?> type, BlockPos pos, BlockState state) {
		super(type, pos, state);
	}

	@Override
	public void onSpeedChanged(float prevSpeed) {
		super.onSpeedChanged(prevSpeed);
		float speed = Math.abs(getSpeed());

		dialTarget = getDialTarget(speed);
		color = mixColors(SpeedLevel.of(speed)
			.getColor(), 0xffffff, .25f);

		setChanged();
	}

	public static float getDialTarget(float speed) {
		speed = Math.abs(speed);
		float medium = AllConfigs.mediumSpeed();
		float fast = AllConfigs.fastSpeed();
		float max = AllConfigs.maxRotationSpeed();
		if (speed == 0)
			return 0;
		if (speed < medium)
			return Mth.lerp(speed / medium, 0, .45f);
		if (speed < fast)
			return Mth.lerp((speed - medium) / (fast - medium), .45f, .75f);
		return Mth.lerp((speed - fast) / (max - fast), .75f, 1.125f);
	}

	@Override
	public Component getReading() {
		float speed = getSpeed();
		SpeedLevel level = SpeedLevel.of(speed);
		MutableComponent text = Component.translatable("create.gui.speedometer.title")
			.withStyle(ChatFormatting.GRAY)
			.append(Component.literal(": "));
		if (isOverStressed())
			return text.append(Component.translatable("create.gui.stressometer.overstressed")
				.withStyle(ChatFormatting.RED));
		return text.append(Component.literal(fmt(Math.abs(speed)) + " ")
			.append(Component.translatable("create.generic.unit.rpm"))
			.withStyle(level.getTextColor()));
	}

	@Override
	public boolean addToGoggleTooltip(List<Component> tooltip, boolean isPlayerSneaking) {
		super.addToGoggleTooltip(tooltip, isPlayerSneaking);
		CreateLang.translate("gui.speedometer.title")
			.style(ChatFormatting.GRAY)
			.forGoggles(tooltip);
		SpeedLevel.getFormattedSpeedText(speed, isOverStressed())
			.forGoggles(tooltip);
		return true;
	}

}
