package com.simibubi.create.content.processing.recipe;

import com.mojang.serialization.Codec;
import com.simibubi.create.content.processing.burner.BlazeBurnerBlock.HeatLevel;

import net.minecraft.util.StringRepresentable;

/** Port of Create's HeatCondition (blaze burner heat levels for basin recipes), tested against {@link HeatLevel}. */
public enum HeatCondition implements StringRepresentable {

	NONE(0xFFFFFF), HEATED(0xE88300), SUPERHEATED(0x5C93E8);

	public static final Codec<HeatCondition> CODEC = StringRepresentable.fromEnum(HeatCondition::values);

	private final int color;

	HeatCondition(int color) {
		this.color = color;
	}

	public boolean testBlazeBurner(HeatLevel level) {
		if (this == SUPERHEATED)
			return level == HeatLevel.SEETHING;
		if (this == HEATED)
			return level != HeatLevel.NONE && level != HeatLevel.SMOULDERING;
		return true;
	}

	/** The burner level a recipe viewer would draw for this condition (Create's visualizeAsBlazeBurner). */
	public HeatLevel visualizeAsBlazeBurner() {
		if (this == SUPERHEATED)
			return HeatLevel.SEETHING;
		if (this == HEATED)
			return HeatLevel.KINDLED;
		return HeatLevel.NONE;
	}

	public int getColor() {
		return color;
	}

	@Override
	public String getSerializedName() {
		return name().toLowerCase(java.util.Locale.ROOT);
	}

}
