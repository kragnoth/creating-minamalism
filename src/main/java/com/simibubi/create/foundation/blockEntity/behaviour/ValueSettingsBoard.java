package com.simibubi.create.foundation.blockEntity.behaviour;

import java.util.List;

import net.minecraft.network.chat.Component;

/** Port of Create's ValueSettingsBoard (unchanged): what the value settings screen shows. */
public record ValueSettingsBoard(Component title, int maxValue, int milestoneInterval, List<Component> rows,
	ValueSettingsFormatter formatter) {
}
