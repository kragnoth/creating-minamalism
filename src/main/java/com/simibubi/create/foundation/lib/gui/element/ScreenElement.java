package com.simibubi.create.foundation.lib.gui.element;

// Adapted from Catnip (MIT, (c) The Create Team; see licenses/Catnip-Ponder-LICENSE) via Create Fly's 26.1 port (CC0).

import net.minecraft.client.gui.GuiGraphicsExtractor;

/** Catnip's ScreenElement: something drawn at a GUI position (icons in {@code IconButton}). */
public interface ScreenElement {

	void render(GuiGraphicsExtractor graphics, int x, int y);

}
