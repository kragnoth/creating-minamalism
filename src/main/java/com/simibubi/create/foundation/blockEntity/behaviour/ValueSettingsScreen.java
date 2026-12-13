package com.simibubi.create.foundation.blockEntity.behaviour;

import java.util.function.Consumer;

import org.lwjgl.glfw.GLFW;

import com.mojang.blaze3d.platform.Window;
import com.simibubi.create.foundation.blockEntity.behaviour.ValueSettingsBehaviour.ValueSettings;
import com.simibubi.create.foundation.blockEntity.behaviour.ValueSettingsFormatter.ScrollOptionSettingsFormatter;
import com.simibubi.create.foundation.gui.AllIcons;
import com.simibubi.create.foundation.gui.AllGuiTextures;
import com.simibubi.create.foundation.utility.CreateLang;

import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.chat.Component;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.Vec2;
import net.neoforged.neoforge.client.network.ClientPacketDistributor;

/**
 * Port of Create's ValueSettingsScreen: the board that opens after holding right-click on a value box; the cursor
 * snaps to values (shift: milestones only), releasing use confirms.
 * <p>
 * 26.1.2: a plain {@link Screen} drawing on {@link GuiGraphicsExtractor} (Create's AbstractSimiScreen window
 * centring is inlined); input events are {@link MouseButtonEvent} / {@link KeyEvent}. Icon mode (ScrollOptionBehaviour boards, M0):
 * the cursor icon is tinted through {@link AllIcons#render(GuiGraphicsExtractor, int, int, int)} instead of
 * RenderSystem.setShaderColor. Not ported: the wrench gear bump.
 */
public class ValueSettingsScreen extends Screen {

	private int ticksOpen;
	private final ValueSettingsBoard board;
	private int maxLabelWidth;
	private int valueBarWidth;
	private final BlockPos pos;
	private final ValueSettings initialSettings;
	private ValueSettings lastHovered = new ValueSettings(-1, -1);
	private final Consumer<ValueSettings> onHover;
	private final int milestoneSize;
	private final boolean iconMode;
	private int soundCoolDown;
	private final int netId;

	protected int windowWidth;
	protected int windowHeight;
	protected int guiLeft;
	protected int guiTop;

	public ValueSettingsScreen(BlockPos pos, ValueSettingsBoard board, ValueSettings valueSettings,
		Consumer<ValueSettings> onHover, int netId) {
		super(Component.empty());
		this.pos = pos;
		this.board = board;
		this.initialSettings = valueSettings;
		this.onHover = onHover;
		this.netId = netId;
		this.iconMode = board.formatter() instanceof ScrollOptionSettingsFormatter;
		this.milestoneSize = iconMode ? 8 : 4;
	}

	@Override
	protected void init() {
		int maxValue = board.maxValue();
		maxLabelWidth = 0;
		int milestoneCount = maxValue / board.milestoneInterval() + 1;
		int scale = maxValue > 128 ? 1 : 2;

		for (Component component : board.rows())
			maxLabelWidth = Math.max(maxLabelWidth, font.width(component));
		if (iconMode)
			maxLabelWidth = -18;

		valueBarWidth = (maxValue + 1) * scale + 1 + milestoneCount * milestoneSize;
		windowWidth = (maxLabelWidth + 14) + (valueBarWidth + 10);
		windowHeight = (board.rows()
			.size() * 11);
		guiLeft = (width - windowWidth) / 2;
		guiTop = (height - windowHeight) / 2;
		super.init();

		Vec2 coordinateOfValue = getCoordinateOfValue(initialSettings.row(), initialSettings.value());
		setCursor(coordinateOfValue);
	}

	private void setCursor(Vec2 coordinateOfValue) {
		double guiScale = minecraft.getWindow()
			.getGuiScale();
		GLFW.glfwSetCursorPos(minecraft.getWindow()
			.handle(), coordinateOfValue.x * guiScale, coordinateOfValue.y * guiScale);
	}

	public ValueSettings getClosestCoordinate(int mouseX, int mouseY) {
		int row = 0;
		int column = 0;
		boolean milestonesOnly = minecraft.hasShiftDown();

		double bestDiff = Double.MAX_VALUE;
		for (; row < board.rows()
			.size(); row++) {
			Vec2 coord = getCoordinateOfValue(row, 0);
			double diff = Math.abs(coord.y - mouseY);
			if (bestDiff < diff)
				break;
			bestDiff = diff;
		}
		row -= 1;

		bestDiff = Double.MAX_VALUE;
		for (; column <= board.maxValue(); column++) {
			Vec2 coord = getCoordinateOfValue(row, milestonesOnly ? column * board.milestoneInterval() : column);
			double diff = Math.abs(coord.x - mouseX);
			if (bestDiff < diff)
				break;
			bestDiff = diff;
		}
		column -= 1;

		return new ValueSettings(row,
			milestonesOnly ? Math.min(column * board.milestoneInterval(), board.maxValue()) : column);
	}

	public Vec2 getCoordinateOfValue(int row, int column) {
		int scale = board.maxValue() > 128 ? 1 : 2;
		float xOut =
			guiLeft + ((Math.max(1, column) - 1) / board.milestoneInterval()) * milestoneSize + column * scale + 1.5f;
		xOut += maxLabelWidth + 14 + 4;

		if (column % board.milestoneInterval() == 0)
			xOut += milestoneSize / 2;
		if (column > 0)
			xOut += milestoneSize;

		float yOut = guiTop + (row + .5f) * 11 - .5f;
		return new Vec2(xOut, yOut);
	}

	@Override
	public void extractRenderState(GuiGraphicsExtractor graphics, int mouseX, int mouseY, float partialTicks) {
		super.extractRenderState(graphics, mouseX, mouseY, partialTicks);
		renderWindow(graphics, mouseX, mouseY, partialTicks);
	}

	protected void renderWindow(GuiGraphicsExtractor graphics, int mouseX, int mouseY, float partialTicks) {
		int x = guiLeft;
		int y = guiTop;
		int milestoneCount = board.maxValue() / board.milestoneInterval() + 1;
		int scale = board.maxValue() > 128 ? 1 : 2;

		Component title = board.title();
		Component tip =
			CreateLang.translateDirect("gui.value_settings.release_to_confirm", Component.keybind("key.use"));
		double fadeIn = Math.pow(Mth.clamp((ticksOpen + partialTicks) / 4.0, 0, 1), 1);

		int fattestLabel = Math.max(font.width(tip), font.width(title));
		if (iconMode)
			for (int i = 0; i <= board.maxValue(); i++)
				fattestLabel = Math.max(fattestLabel, font.width(board.formatter()
					.format(new ValueSettings(0, i))));

		int fatTipOffset = Math.max(0, fattestLabel + 10 - (windowWidth + 13)) / 2;
		int bgWidth = Math.max((windowWidth + 13), fattestLabel + 10);
		int fadeInWidth = (int) (bgWidth * fadeIn);
		int fadeInStart = (bgWidth - fadeInWidth) / 2 - fatTipOffset;
		int additionalHeight = iconMode ? 46 : 33;

		AllGuiTextures.drawStretched(graphics, x - 11 + fadeInStart, y - 17, fadeInWidth,
			windowHeight + additionalHeight, AllGuiTextures.VALUE_SETTINGS_OUTER_BG);
		AllGuiTextures.drawStretched(graphics, x - 10 + fadeInStart, y - 18, fadeInWidth - 2, 1,
			AllGuiTextures.VALUE_SETTINGS_OUTER_BG);
		AllGuiTextures.drawStretched(graphics, x - 10 + fadeInStart, y - 17 + windowHeight + additionalHeight,
			fadeInWidth - 2, 1, AllGuiTextures.VALUE_SETTINGS_OUTER_BG);

		if (fadeInWidth > fattestLabel) {
			int textX = x - 11 - fatTipOffset + bgWidth / 2;
			graphics.text(font, title, textX - font.width(title) / 2, y - 14, 0xffdddddd, false);
			graphics.text(font, tip, textX - font.width(tip) / 2, y + windowHeight + additionalHeight - 27, 0xffdddddd,
				false);
		}

		renderBrassFrame(graphics, x + maxLabelWidth + 14, y - 3, valueBarWidth + 8, board.rows()
			.size() * 11 + 5);
		AllGuiTextures.drawStretched(graphics, x + maxLabelWidth + 17, y, valueBarWidth + 2, board.rows()
			.size() * 11 - 1, AllGuiTextures.VALUE_SETTINGS_BAR_BG);

		int originalY = y;
		for (Component component : board.rows()) {
			int valueBarX = x + maxLabelWidth + 14 + 4;

			if (!iconMode) {
				AllGuiTextures.drawCropped(graphics, x - 4, y, maxLabelWidth + 8, 11,
					AllGuiTextures.VALUE_SETTINGS_LABEL_BG);
				for (int w = 0; w < valueBarWidth; w += AllGuiTextures.VALUE_SETTINGS_BAR.getWidth() - 1)
					AllGuiTextures.drawCropped(graphics, valueBarX + w, y + 1,
						Math.min(AllGuiTextures.VALUE_SETTINGS_BAR.getWidth() - 1, valueBarWidth - w), 8,
						AllGuiTextures.VALUE_SETTINGS_BAR);
				graphics.text(font, component, x, y + 1, 0xff442000, false);
			}

			int milestoneX = valueBarX;
			for (int milestone = 0; milestone < milestoneCount; milestone++) {
				if (iconMode)
					AllGuiTextures.VALUE_SETTINGS_WIDE_MILESTONE.render(graphics, milestoneX, y + 1);
				else
					AllGuiTextures.VALUE_SETTINGS_MILESTONE.render(graphics, milestoneX, y + 1);
				milestoneX += milestoneSize + board.milestoneInterval() * scale;
			}

			y += 11;
		}

		if (!iconMode)
			renderBrassFrame(graphics, x - 7, originalY - 3, maxLabelWidth + 14, board.rows()
				.size() * 11 + 5);

		if (ticksOpen < 1)
			return;

		ValueSettings closest = getClosestCoordinate(mouseX, mouseY);

		if (!closest.equals(lastHovered)) {
			onHover.accept(closest);
			if (soundCoolDown == 0) {
				float pitch = (closest.value()) / (float) (board.maxValue());
				pitch = Mth.lerp(pitch, 1.15f, 1.5f);
				// Create: AllSoundEvents.SCROLL_VALUE (note block hat)
				minecraft.getSoundManager()
					.play(SimpleSoundInstance.forUI(SoundEvents.NOTE_BLOCK_HAT.value(), pitch, 0.25F));
				soundCoolDown = 1;
			}
		}
		lastHovered = closest;

		Vec2 coordinate = getCoordinateOfValue(closest.row(), closest.value());
		Component cursorText = board.formatter()
			.format(closest);

		AllIcons cursorIcon = null;
		if (board.formatter() instanceof ScrollOptionSettingsFormatter sosf)
			cursorIcon = sosf.getIcon(closest);

		int cursorWidth = ((cursorIcon != null ? 16 : font.width(cursorText)) / 2) * 2 + 3;
		int cursorX = ((int) (coordinate.x)) - cursorWidth / 2;
		int cursorY = ((int) (coordinate.y)) - 7;

		if (cursorIcon != null) {
			AllGuiTextures.VALUE_SETTINGS_CURSOR_ICON.render(graphics, cursorX - 2, cursorY - 3);
			// Create: RenderSystem.setShaderColor(0.265625f, 0.125f, 0, 1) around the icon
			cursorIcon.render(graphics, cursorX + 1, cursorY - 1, 0xFF442000);
			if (fadeInWidth > fattestLabel)
				graphics.text(font, cursorText, x - 11 - fatTipOffset + (bgWidth - font.width(cursorText)) / 2,
					originalY + windowHeight + additionalHeight - 40, 0xFFFBDC7D, false);
			return;
		}

		AllGuiTextures.VALUE_SETTINGS_CURSOR_LEFT.render(graphics, cursorX - 3, cursorY);
		AllGuiTextures.drawCropped(graphics, cursorX, cursorY, cursorWidth, 14, AllGuiTextures.VALUE_SETTINGS_CURSOR);
		AllGuiTextures.VALUE_SETTINGS_CURSOR_RIGHT.render(graphics, cursorX + cursorWidth, cursorY);

		graphics.text(font, cursorText, cursorX + 2, cursorY + 3, 0xff442000, false);
	}

	protected void renderBrassFrame(GuiGraphicsExtractor graphics, int x, int y, int w, int h) {
		AllGuiTextures.BRASS_FRAME_TL.render(graphics, x, y);
		AllGuiTextures.BRASS_FRAME_TR.render(graphics, x + w - 4, y);
		AllGuiTextures.BRASS_FRAME_BL.render(graphics, x, y + h - 4);
		AllGuiTextures.BRASS_FRAME_BR.render(graphics, x + w - 4, y + h - 4);

		if (h > 8) {
			AllGuiTextures.drawStretched(graphics, x, y + 4, 3, h - 8, AllGuiTextures.BRASS_FRAME_LEFT);
			AllGuiTextures.drawStretched(graphics, x + w - 3, y + 4, 3, h - 8, AllGuiTextures.BRASS_FRAME_RIGHT);
		}

		if (w > 8) {
			AllGuiTextures.drawCropped(graphics, x + 4, y, w - 8, 3, AllGuiTextures.BRASS_FRAME_TOP);
			AllGuiTextures.drawCropped(graphics, x + 4, y + h - 3, w - 8, 3, AllGuiTextures.BRASS_FRAME_BOTTOM);
		}
	}

	@Override
	public void extractBackground(GuiGraphicsExtractor graphics, int mouseX, int mouseY, float partialTick) {
		int a = ((int) (0x50 * Math.min(1, (ticksOpen + partialTick) / 20f))) << 24;
		graphics.fillGradient(0, 0, this.width, this.height, 0x101010 | a, 0x101010 | a);
	}

	@Override
	public boolean isPauseScreen() {
		return false;
	}

	@Override
	public void tick() {
		ticksOpen++;
		if (soundCoolDown > 0)
			soundCoolDown--;
		super.tick();
	}

	@Override
	public boolean mouseScrolled(double pMouseX, double pMouseY, double pScrollX, double pScrollY) {
		ValueSettings closest = getClosestCoordinate((int) pMouseX, (int) pMouseY);
		int column = closest.value() + ((int) Math.signum(pScrollY)) * (minecraft.hasShiftDown() ? board.milestoneInterval() : 1);
		column = Mth.clamp(column, 0, board.maxValue());
		if (column == closest.value())
			return false;
		setCursor(getCoordinateOfValue(closest.row(), column));
		return true;
	}

	@Override
	public boolean keyReleased(KeyEvent event) {
		if (minecraft.options.keyUse.matches(event)) {
			Window window = minecraft.getWindow();
			double x = minecraft.mouseHandler.xpos() * window.getGuiScaledWidth() / window.getScreenWidth();
			double y = minecraft.mouseHandler.ypos() * window.getGuiScaledHeight() / window.getScreenHeight();
			saveAndClose(x, y);
			return true;
		}
		return super.keyReleased(event);
	}

	@Override
	public boolean mouseReleased(MouseButtonEvent event) {
		if (minecraft.options.keyUse.matchesMouse(event)) {
			saveAndClose(event.x(), event.y());
			return true;
		}
		return super.mouseReleased(event);
	}

	protected void saveAndClose(double pMouseX, double pMouseY) {
		ValueSettings closest = getClosestCoordinate((int) pMouseX, (int) pMouseY);
		// FIXME: value settings may be face-sensitive on future components
		ClientPacketDistributor.sendToServer(new ValueSettingsPacket(pos, closest.row(), closest.value(), null, null,
			Direction.UP, minecraft.hasControlDown(), netId));
		onClose();
	}

}
