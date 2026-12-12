package com.simibubi.create.infrastructure.config;

import net.neoforged.neoforge.common.ModConfigSpec;

/**
 * Client config (create-client.toml), a minimal stand-in for Create's CClient plus Catnip's placement options.
 * Registered as CLIENT in {@code CreateClient}.
 */
public class CClient {

	public enum PlacementIndicatorSetting {
		TRIANGLE, NONE
	}

	private static final ModConfigSpec.Builder BUILDER = new ModConfigSpec.Builder();

	static {
		BUILDER.push("goggles");
	}

	public static final ModConfigSpec.IntValue OVERLAY_OFFSET_X = BUILDER
		.comment("Offset the overlay from goggle- and hover- information by this many pixels on the respective axis")
		.defineInRange("overlayOffsetX", 20, Integer.MIN_VALUE, Integer.MAX_VALUE);
	public static final ModConfigSpec.IntValue OVERLAY_OFFSET_Y = BUILDER
		.comment("Offset the overlay from goggle- and hover- information by this many pixels on the respective axis")
		.defineInRange("overlayOffsetY", 0, Integer.MIN_VALUE, Integer.MAX_VALUE);
	public static final ModConfigSpec.BooleanValue ENABLE_OVERSTRESSED_TOOLTIP = BUILDER
		.comment("Display a tooltip when looking at overstressed components.")
		.define("enableOverstressedTooltip", true);
	// Not in Create
	public static final ModConfigSpec.BooleanValue OVERLAY_WITHOUT_GOGGLES = BUILDER
		.comment("Not in Create: show the goggle overlay (and rotation indicator particles) without wearing goggles.")
		.define("overlayWithoutGoggles", false);

	static {
		BUILDER.pop();
		BUILDER.push("placementAssist");
	}

	public static final ModConfigSpec.BooleanValue GHOST_PREVIEWS = BUILDER
		.comment("Show a translucent preview of where a shaft or cogwheel will be placed by placement assist.")
		.define("ghostPreviews", true);
	public static final ModConfigSpec.EnumValue<PlacementIndicatorSetting> PLACEMENT_INDICATOR = BUILDER
		.comment("What indicator should be used when placement assist is available. TRIANGLE: a small arrow by the",
			"crosshair pointing at the preview. NONE: no indicator.")
		.defineEnum("placementIndicator", PlacementIndicatorSetting.TRIANGLE);

	static {
		BUILDER.pop();
		BUILDER.push("logistics");
	}

	public static final ModConfigSpec.DoubleValue FILTER_ITEM_RENDER_DISTANCE = BUILDER
		.comment("The maximum distance in blocks at which the item of a filter slot (the basin's recipe filter, ...) is",
			"still drawn on its block.")
		.defineInRange("filterItemRenderDistance", 10.0, 1.0, 100.0);

	static {
		BUILDER.pop();
	}

	public static final ModConfigSpec SPEC = BUILDER.build();

	private static <T> T get(ModConfigSpec.ConfigValue<T> value) {
		return SPEC.isLoaded() ? value.get() : value.getDefault();
	}

	public static int overlayOffsetX() {
		return get(OVERLAY_OFFSET_X);
	}

	public static int overlayOffsetY() {
		return get(OVERLAY_OFFSET_Y);
	}

	public static boolean enableOverstressedTooltip() {
		return get(ENABLE_OVERSTRESSED_TOOLTIP);
	}

	public static boolean overlayWithoutGoggles() {
		return get(OVERLAY_WITHOUT_GOGGLES);
	}

	public static float filterItemRenderDistance() {
		return get(FILTER_ITEM_RENDER_DISTANCE).floatValue();
	}

	public static boolean ghostPreviews() {
		return get(GHOST_PREVIEWS);
	}

	public static PlacementIndicatorSetting placementIndicator() {
		return get(PLACEMENT_INDICATOR);
	}

}
