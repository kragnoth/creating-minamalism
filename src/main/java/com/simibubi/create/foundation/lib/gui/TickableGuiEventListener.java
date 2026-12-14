package com.simibubi.create.foundation.lib.gui;

// Adapted from Catnip (MIT, (c) The Create Team; see licenses/Catnip-Ponder-LICENSE) via Create Fly's 26.1 port (CC0).

import net.minecraft.client.gui.components.events.GuiEventListener;

/** Catnip's TickableGuiEventListener: widgets of an {@link AbstractSimiScreen} that tick with the screen. */
public interface TickableGuiEventListener extends GuiEventListener {

	void tick();

}
