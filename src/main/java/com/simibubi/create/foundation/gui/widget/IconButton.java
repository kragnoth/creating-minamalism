package com.simibubi.create.foundation.gui.widget;

// Create's widget, 26.1 rendering from Create Fly's port (CC0).

import com.simibubi.create.foundation.gui.AllGuiTextures;
import com.simibubi.create.foundation.lib.gui.element.ScreenElement;
import com.simibubi.create.foundation.lib.gui.widget.AbstractSimiWidget;

import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.network.chat.Component;

/** Create's IconButton: an 18x18 button with an icon ({@code AllIcons}). */
public class IconButton extends AbstractSimiWidget {

	protected ScreenElement icon;

	public boolean green;
	private boolean down;

	public IconButton(int x, int y, ScreenElement icon) {
		this(x, y, 18, 18, icon);
	}

	public IconButton(int x, int y, int w, int h, ScreenElement icon) {
		super(x, y, w, h);
		this.icon = icon;
	}

	@Override
	public void onClick(MouseButtonEvent click, boolean doubled) {
		super.onClick(click, doubled);
		down = true;
	}

	@Override
	public void onRelease(MouseButtonEvent event) {
		down = false;
	}

	@Override
	public void doRender(GuiGraphicsExtractor graphics, int mouseX, int mouseY, float partialTicks) {
		if (visible) {
			isHovered = mouseX >= getX() && mouseY >= getY() && mouseX < getX() + width && mouseY < getY() + height;
			AllGuiTextures button;
			if (!active) {
				button = AllGuiTextures.BUTTON_DISABLED;
			} else if (isHovered) {
				button = down ? AllGuiTextures.BUTTON_DOWN : AllGuiTextures.BUTTON_HOVER;
			} else if (green) {
				button = AllGuiTextures.BUTTON_GREEN;
			} else {
				button = AllGuiTextures.BUTTON;
			}
			drawBg(graphics, button);
			icon.render(graphics, getX() + 1, getY() + 1);
		}
	}

	protected void drawBg(GuiGraphicsExtractor graphics, AllGuiTextures button) {
		button.render(graphics, getX(), getY());
	}

	public void setToolTip(Component text) {
		toolTip.clear();
		toolTip.add(text);
	}

	public void setIcon(ScreenElement icon) {
		this.icon = icon;
	}
}
