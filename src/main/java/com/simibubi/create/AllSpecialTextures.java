package com.simibubi.create;

import net.minecraft.resources.Identifier;

/**
 * Port of Create's AllSpecialTextures (outline / selection face textures). Port change: Catnip's
 * {@code BindableTexture} is not ported, so this is a plain enum with {@link #getLocation()}; the port's Outliner
 * placeholder accepts it but does not draw face textures yet.
 */
public enum AllSpecialTextures {
	CHECKERED("checkerboard.png"),
	THIN_CHECKERED("thin_checkerboard.png"),
	CUTOUT_CHECKERED("cutout_checkerboard.png"),
	HIGHLIGHT_CHECKERED("highlighted_checkerboard.png"),
	SELECTION("selection.png"),
	GLUE("glue.png"),
	;

	public static final String ASSET_PATH = "textures/special/";
	private final Identifier location;

	AllSpecialTextures(String filename) {
		location = Create.asResource(ASSET_PATH + filename);
	}

	public Identifier getLocation() {
		return location;
	}
}
