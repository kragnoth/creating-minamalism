package com.simibubi.create.foundation.blockEntity.behaviour;

import java.util.function.Function;

import com.simibubi.create.foundation.blockEntity.behaviour.ValueSettingsBehaviour.ValueSettings;

import net.minecraft.network.chat.MutableComponent;

/**
 * Port of Create's ValueSettingsFormatter. Not ported yet: ScrollOptionSettingsFormatter (icon option boards; no
 * ported block uses ScrollOptionBehaviour).
 */
public class ValueSettingsFormatter {
	private final Function<ValueSettings, MutableComponent> formatter;

	public ValueSettingsFormatter(Function<ValueSettings, MutableComponent> formatter) {
		this.formatter = formatter;
	}

	public MutableComponent format(ValueSettings valueSettings) {
		return formatter.apply(valueSettings);
	}
}
