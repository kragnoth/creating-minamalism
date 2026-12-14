package com.simibubi.create.foundation.lib.gui;

// Adapted from Catnip (MIT, (c) The Create Team; see licenses/Catnip-Ponder-LICENSE) via Create Fly's 26.1 port (CC0).

import java.util.ArrayList;
import java.util.Collection;
import java.util.List;

import org.joml.Matrix3x2fStack;
import org.jspecify.annotations.Nullable;

import com.simibubi.create.foundation.lib.animation.AnimationTickHolder;
import com.simibubi.create.foundation.lib.gui.widget.AbstractSimiWidget;
import com.simibubi.create.foundation.lib.theme.Color;

import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.AbstractWidget;
import net.minecraft.client.gui.components.Renderable;
import net.minecraft.client.gui.components.events.GuiEventListener;
import net.minecraft.client.gui.narration.NarratableEntry;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.network.chat.CommonComponents;
import net.minecraft.network.chat.Component;

/**
 * Catnip's AbstractSimiScreen (Create's base for its own screens): a window of {@link #setWindowSize} centred on
 * screen ({@link #guiLeft} / {@link #guiTop}), drawn as background, {@link #renderWindow}, widgets, foreground.
 * Ticks {@link TickableGuiEventListener} children; the inventory key closes it; doesn't pause.
 * <p>
 * Port changes: 26.1.2's GUI draws through {@link GuiGraphicsExtractor} ({@code extractRenderState}); vanilla's
 * renderable list is private, so this keeps its own ({@link #getRenderables}), filled by the widget add / remove
 * hooks. No ponder ({@code NavigatableSimiScreen}).
 */
public abstract class AbstractSimiScreen extends Screen {

	protected static final Color BACKGROUND_COLOR = new Color(0x50_101010, true);

	protected int windowWidth, windowHeight;
	protected int windowXOffset, windowYOffset;
	protected int guiLeft, guiTop;

	private final List<Renderable> simiRenderables = new ArrayList<>();

	protected AbstractSimiScreen(Component title) {
		super(title);
	}

	protected AbstractSimiScreen() {
		this(CommonComponents.EMPTY);
	}

	/** Call before {@code super.init()}. */
	protected void setWindowSize(int width, int height) {
		windowWidth = width;
		windowHeight = height;
	}

	/** Call before {@code super.init()}. */
	protected void setWindowOffset(int xOffset, int yOffset) {
		windowXOffset = xOffset;
		windowYOffset = yOffset;
	}

	@Override
	protected void init() {
		guiLeft = (width - windowWidth) / 2;
		guiTop = (height - windowHeight) / 2;
		guiLeft += windowXOffset;
		guiTop += windowYOffset;
	}

	@Override
	public void tick() {
		for (GuiEventListener listener : children())
			if (listener instanceof TickableGuiEventListener tickable)
				tickable.tick();
	}

	@Override
	public boolean isPauseScreen() {
		return false;
	}

	@Override
	protected <T extends GuiEventListener & Renderable & NarratableEntry> T addRenderableWidget(T widget) {
		simiRenderables.add(widget);
		return super.addRenderableWidget(widget);
	}

	@Override
	protected <T extends Renderable> T addRenderableOnly(T renderable) {
		simiRenderables.add(renderable);
		return super.addRenderableOnly(renderable);
	}

	@Override
	protected void removeWidget(GuiEventListener widget) {
		if (widget instanceof Renderable renderable)
			simiRenderables.remove(renderable);
		super.removeWidget(widget);
	}

	@Override
	protected void clearWidgets() {
		simiRenderables.clear();
		super.clearWidgets();
	}

	@SafeVarargs
	protected final <W extends GuiEventListener & Renderable & NarratableEntry> void addRenderableWidgets(
		W... widgets) {
		for (W widget : widgets)
			addRenderableWidget(widget);
	}

	protected <W extends GuiEventListener & Renderable & NarratableEntry> void addRenderableWidgets(
		Collection<W> widgets) {
		for (W widget : widgets)
			addRenderableWidget(widget);
	}

	protected void removeWidgets(GuiEventListener... widgets) {
		for (GuiEventListener widget : widgets)
			removeWidget(widget);
	}

	protected void removeWidgets(Collection<? extends GuiEventListener> widgets) {
		for (GuiEventListener widget : widgets)
			removeWidget(widget);
	}

	@Override
	public void extractRenderState(GuiGraphicsExtractor graphics, int mouseX, int mouseY, float partialTicks) {
		partialTicks = AnimationTickHolder.getPartialTicksUI(minecraft.getDeltaTracker());
		Matrix3x2fStack poseStack = graphics.pose();

		poseStack.pushMatrix();

		prepareFrame();

		renderWindowBackground(graphics, mouseX, mouseY, partialTicks);
		renderWindow(graphics, mouseX, mouseY, partialTicks);

		for (Renderable renderable : getRenderables())
			renderable.extractRenderState(graphics, mouseX, mouseY, partialTicks);

		renderWindowForeground(graphics, mouseX, mouseY, partialTicks);

		endFrame();

		poseStack.popMatrix();
	}

	@Override
	public boolean keyPressed(KeyEvent input) {
		boolean keyPressed = super.keyPressed(input);
		if (keyPressed || getFocused() != null)
			return keyPressed;

		if (this.minecraft.options.keyInventory.matches(input)) {
			this.onClose();
			return true;
		}

		boolean consumed = false;
		for (GuiEventListener widget : children())
			if (widget instanceof AbstractSimiWidget simiWidget && simiWidget.keyPressed(input))
				consumed = true;

		return consumed;
	}

	protected void prepareFrame() {}

	protected void renderWindowBackground(GuiGraphicsExtractor graphics, int mouseX, int mouseY, float partialTicks) {
		extractMenuBackground(graphics);
	}

	protected abstract void renderWindow(GuiGraphicsExtractor graphics, int mouseX, int mouseY, float partialTicks);

	protected void renderWindowForeground(GuiGraphicsExtractor graphics, int mouseX, int mouseY,
		float partialTicks) {}

	protected void endFrame() {}

	protected List<Renderable> getRenderables() {
		return simiRenderables;
	}

	@Override
	public @Nullable GuiEventListener getFocused() {
		GuiEventListener focused = super.getFocused();
		if (focused instanceof AbstractWidget && !focused.isFocused())
			focused = null;
		setFocused(focused);
		return focused;
	}

}
