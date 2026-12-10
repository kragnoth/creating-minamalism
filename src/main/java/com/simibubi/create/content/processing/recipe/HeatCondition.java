package com.simibubi.create.content.processing.recipe;

import com.mojang.serialization.Codec;

import net.minecraft.util.StringRepresentable;

/** Port of Create's HeatCondition (blaze burner heat levels for basin recipes). */
public enum HeatCondition implements StringRepresentable {

	NONE(0xFFFFFF), HEATED(0xE88300), SUPERHEATED(0x5C93E8);

	public static final Codec<HeatCondition> CODEC = StringRepresentable.fromEnum(HeatCondition::values);

	private final int color;

	HeatCondition(int color) {
		this.color = color;
	}

	public boolean testBlazeBurner(int heatLevel) {
		return switch (this) {
			case NONE -> true;
			case HEATED -> heatLevel >= 1;
			case SUPERHEATED -> heatLevel >= 2;
		};
	}

	public int getColor() {
		return color;
	}

	@Override
	public String getSerializedName() {
		return name().toLowerCase(java.util.Locale.ROOT);
	}

}
