package com.simibubi.create.foundation.gui;

import com.simibubi.create.Create;

import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.resources.Identifier;

/**
 * The part of Create's AllGuiTextures the ported screens use (same regions of the same texture sheets), with
 * Catnip's UIRenderHelper.drawStretched / drawCropped as {@link #drawStretched} / {@link #drawCropped}.
 * 26.1.2: drawing goes through {@link GuiGraphicsExtractor#blit} with the GUI_TEXTURED pipeline.
 */
public enum AllGuiTextures {

	BRASS_FRAME_TL("value_settings", 65, 9, 4, 4),
	BRASS_FRAME_TR("value_settings", 70, 9, 4, 4),
	BRASS_FRAME_BL("value_settings", 65, 19, 4, 4),
	BRASS_FRAME_BR("value_settings", 70, 19, 4, 4),
	BRASS_FRAME_LEFT("value_settings", 65, 14, 3, 4),
	BRASS_FRAME_RIGHT("value_settings", 71, 14, 3, 4),
	BRASS_FRAME_TOP("value_settings", 0, 24, 256, 3),
	BRASS_FRAME_BOTTOM("value_settings", 0, 27, 256, 3),

	VALUE_SETTINGS_MILESTONE("value_settings", 0, 0, 7, 8),
	VALUE_SETTINGS_WIDE_MILESTONE("value_settings", 75, 14, 13, 8),
	VALUE_SETTINGS_BAR("value_settings", 7, 0, 249, 8),
	VALUE_SETTINGS_BAR_BG("value_settings", 75, 9, 1, 1),
	VALUE_SETTINGS_OUTER_BG("value_settings", 80, 9, 1, 1),
	VALUE_SETTINGS_CURSOR_LEFT("value_settings", 0, 9, 3, 14),
	VALUE_SETTINGS_CURSOR("value_settings", 4, 9, 56, 14),
	VALUE_SETTINGS_CURSOR_RIGHT("value_settings", 61, 9, 3, 14),
	VALUE_SETTINGS_CURSOR_ICON("value_settings", 0, 44, 22, 20),
	VALUE_SETTINGS_LABEL_BG("value_settings", 0, 31, 161, 11),

	// M4: sequenced gearshift screen and Create's buttons (same regions as Create)
	SEQUENCER("sequencer", 0, 0, 173, 161),
	SEQUENCER_INSTRUCTION("sequencer", 0, 16, 162, 22),
	SEQUENCER_DELAY("sequencer", 0, 60, 162, 22),
	SEQUENCER_END("sequencer", 0, 82, 162, 22),
	SEQUENCER_EMPTY("sequencer", 0, 104, 162, 22),
	SEQUENCER_AWAIT("sequencer", 0, 162, 162, 22),
	// Filters
	PLAYER_INVENTORY("player_inventory", 0, 0, 176, 108),
	FILTER("filters", 0, 0, 214, 99),
	ATTRIBUTE_FILTER("filters", 0, 99, 241, 85),

	BUTTON("widgets", 0, 0, 18, 18),
	BUTTON_HOVER("widgets", 18, 0, 18, 18),
	BUTTON_DOWN("widgets", 36, 0, 18, 18),
	BUTTON_GREEN("widgets", 72, 0, 18, 18),
	BUTTON_DISABLED("widgets", 90, 0, 18, 18),

	;

	public final Identifier location;
	private final int width;
	private final int height;
	private final int startX;
	private final int startY;

	AllGuiTextures(String location, int startX, int startY, int width, int height) {
		this.location = Create.asResource("textures/gui/" + location + ".png");
		this.width = width;
		this.height = height;
		this.startX = startX;
		this.startY = startY;
	}

	public int getWidth() {
		return width;
	}

	public int getHeight() {
		return height;
	}

	public void render(GuiGraphicsExtractor graphics, int x, int y) {
		graphics.blit(RenderPipelines.GUI_TEXTURED, location, x, y, startX, startY, width, height, 256, 256);
	}

	/** Catnip UIRenderHelper.drawStretched: the whole region scaled to w x h. */
	public static void drawStretched(GuiGraphicsExtractor graphics, int x, int y, int w, int h, AllGuiTextures tex) {
		if (w <= 0 || h <= 0)
			return;
		graphics.blit(RenderPipelines.GUI_TEXTURED, tex.location, x, y, tex.startX, tex.startY, w, h, tex.width,
			tex.height, 256, 256);
	}

	/** Catnip UIRenderHelper.drawCropped: the top-left w x h of the region, unscaled. */
	public static void drawCropped(GuiGraphicsExtractor graphics, int x, int y, int w, int h, AllGuiTextures tex) {
		if (w <= 0 || h <= 0)
			return;
		graphics.blit(RenderPipelines.GUI_TEXTURED, tex.location, x, y, tex.startX, tex.startY, w, h, w, h, 256, 256);
	}

}
