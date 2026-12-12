package com.simibubi.create;

import java.util.EnumMap;
import java.util.Map;

import com.simibubi.create.foundation.lib.render.SpriteShiftEntry;
import com.simibubi.create.foundation.lib.render.SpriteShifter;

import net.minecraft.world.item.DyeColor;

/** The parts of Create's AllSpriteShifts used so far (client only). Same names and texture pairs as Create. */
public class AllSpriteShifts {

	public static final Map<DyeColor, SpriteShiftEntry> DYED_BELTS = new EnumMap<>(DyeColor.class),
		DYED_OFFSET_BELTS = new EnumMap<>(DyeColor.class), DYED_DIAGONAL_BELTS = new EnumMap<>(DyeColor.class);

	public static final SpriteShiftEntry BELT = get("block/belt", "block/belt_scroll"),
		BELT_OFFSET = get("block/belt_offset", "block/belt_scroll"),
		BELT_DIAGONAL = get("block/belt_diagonal", "block/belt_diagonal_scroll");

	public static final SpriteShiftEntry BURNER_FLAME = get("block/blaze_burner_flame", "block/blaze_burner_flame_scroll"),
		SUPER_BURNER_FLAME = get("block/blaze_burner_flame", "block/blaze_burner_flame_superheated_scroll");

	static {
		for (DyeColor color : DyeColor.values()) {
			String id = color.getSerializedName();
			DYED_BELTS.put(color, get("block/belt", "block/belt/" + id + "_scroll"));
			DYED_OFFSET_BELTS.put(color, get("block/belt_offset", "block/belt/" + id + "_scroll"));
			DYED_DIAGONAL_BELTS.put(color, get("block/belt_diagonal", "block/belt/" + id + "_diagonal_scroll"));
		}
	}

	private static SpriteShiftEntry get(String originalLocation, String targetLocation) {
		return SpriteShifter.get(Create.asResource(originalLocation), Create.asResource(targetLocation));
	}

}
