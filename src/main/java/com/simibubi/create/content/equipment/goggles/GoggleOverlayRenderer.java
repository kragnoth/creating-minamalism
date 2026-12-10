package com.simibubi.create.content.equipment.goggles;

import java.util.ArrayList;
import java.util.List;

import org.jspecify.annotations.Nullable;

import com.simibubi.create.AllItems;
import com.simibubi.create.api.equipment.goggles.IHaveCustomOverlayIcon;
import com.simibubi.create.api.equipment.goggles.IHaveGoggleInformation;
import com.simibubi.create.api.equipment.goggles.IHaveHoveringInformation;
import com.simibubi.create.api.equipment.goggles.IProxyHoveringInformation;
import com.simibubi.create.infrastructure.config.CClient;

import net.minecraft.client.DeltaTracker;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.CommonComponents;
import net.minecraft.network.chat.Component;
import net.minecraft.util.Mth;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;

/**
 * Port of Create's GoggleOverlayRenderer: the info box beside the crosshair when looking at a block entity with
 * goggle ({@link IHaveGoggleInformation}, goggles worn) or hovering ({@link IHaveHoveringInformation}) information.
 * <p>
 * 26.1.2 / port changes: a NeoForge GUI layer ({@code RegisterGuiLayersEvent}, registered in CreateClient) drawing on
 * {@link GuiGraphicsExtractor}; the box is drawn here with vanilla's tooltip colours (Catnip's RemovedGuiUtils /
 * BoxElement and the custom colour options are not ported). Not ported: hiding the overlay while a value box is hovered, piston
 * pole length, train relocation and contraption assembly messages, the ModernUI workaround. Port addition: client
 * config {@code overlayWithoutGoggles}.
 */
public class GoggleOverlayRenderer {

	// Vanilla tooltip colours (Catnip BoxElement.COLOR_VANILLA_*), background at 75% as in Create
	private static final int BACKGROUND = 0xF0100010;
	private static final int BORDER_TOP = 0x505000FF;
	private static final int BORDER_BOTTOM = 0x5028007F;

	public static int hoverTicks = 0;
	public static @Nullable BlockPos lastHovered = null;

	public static void renderOverlay(GuiGraphicsExtractor guiGraphics, DeltaTracker deltaTracker) {
		Minecraft mc = Minecraft.getInstance();
		if (mc.options.hideGui || mc.player == null || mc.level == null || mc.gameMode == null
			|| mc.gameMode.getPlayerMode() == GameType.SPECTATOR)
			return;

		HitResult objectMouseOver = mc.hitResult;
		if (!(objectMouseOver instanceof BlockHitResult result) || result.getType() == HitResult.Type.MISS) {
			lastHovered = null;
			hoverTicks = 0;
			return;
		}

		ClientLevel world = mc.level;
		BlockPos pos = result.getBlockPos();

		hoverTicks++;
		lastHovered = pos;

		pos = proxiedOverlayPosition(world, pos);

		BlockEntity be = world.getBlockEntity(pos);
		boolean wearingGoggles = GogglesItem.isWearingGoggles(mc.player) || CClient.overlayWithoutGoggles();

		boolean isShifting = mc.player.isShiftKeyDown();

		boolean hasGoggleInformation = be instanceof IHaveGoggleInformation;
		boolean hasHoveringInformation = be instanceof IHaveHoveringInformation;

		boolean goggleAddedInformation = false;
		boolean hoverAddedInformation = false;

		ItemStack item = new ItemStack(AllItems.GOGGLES.get());
		List<Component> tooltip = new ArrayList<>();

		if (be instanceof IHaveCustomOverlayIcon customOverlayIcon)
			item = customOverlayIcon.getIcon(isShifting);

		if (hasGoggleInformation && wearingGoggles) {
			IHaveGoggleInformation gte = (IHaveGoggleInformation) be;
			goggleAddedInformation = gte.addToGoggleTooltip(tooltip, isShifting);
		}

		if (hasHoveringInformation) {
			if (!tooltip.isEmpty())
				tooltip.add(CommonComponents.EMPTY);
			IHaveHoveringInformation hte = (IHaveHoveringInformation) be;
			hoverAddedInformation = hte.addToTooltip(tooltip, isShifting);

			if (goggleAddedInformation && !hoverAddedInformation)
				tooltip.remove(tooltip.size() - 1);
		}

		// break early if goggle or hover returned false when present
		if ((hasGoggleInformation && !goggleAddedInformation) && (hasHoveringInformation && !hoverAddedInformation)) {
			hoverTicks = 0;
			return;
		}

		if (tooltip.isEmpty()) {
			hoverTicks = 0;
			return;
		}

		Font font = mc.font;
		int tooltipTextWidth = 0;
		for (Component textLine : tooltip) {
			int textLineWidth = font.width(textLine);
			if (textLineWidth > tooltipTextWidth)
				tooltipTextWidth = textLineWidth;
		}

		int tooltipHeight = 8;
		if (tooltip.size() > 1) {
			tooltipHeight += 2; // gap between title lines and next lines
			tooltipHeight += (tooltip.size() - 1) * 10;
		}

		int width = guiGraphics.guiWidth();
		int height = guiGraphics.guiHeight();

		int offsetX = CClient.overlayOffsetX();
		int posX = width / 2 + offsetX;
		int posY = height / 2 + CClient.overlayOffsetY();

		posX = Math.min(posX, width - tooltipTextWidth - 20);
		posY = Math.min(posY, height - tooltipHeight - 20);

		float fade = Mth.clamp((hoverTicks + deltaTracker.getGameTimeDeltaPartialTick(false)) / 24f, 0, 1);

		guiGraphics.pose()
			.pushMatrix();
		if (fade < 1)
			guiGraphics.pose()
				.translate((float) (Math.pow(1 - fade, 3) * Math.signum(offsetX + .5f) * 8), 0);

		guiGraphics.item(item, posX + 10, posY - 16);
		drawHoveringText(guiGraphics, font, tooltip, posX, posY, width, height, tooltipTextWidth, tooltipHeight, fade);

		guiGraphics.pose()
			.popMatrix();
	}

	/** Create's RemovedGuiUtils.drawHoveringText layout (box at mouse + (12, -12)), faded by {@code fade}. */
	private static void drawHoveringText(GuiGraphicsExtractor g, Font font, List<Component> lines, int mouseX,
		int mouseY, int screenWidth, int screenHeight, int tooltipTextWidth, int tooltipHeight, float fade) {
		int tooltipX = mouseX + 12;
		if (tooltipX + tooltipTextWidth + 4 > screenWidth)
			tooltipX = Math.max(4, mouseX - 16 - tooltipTextWidth);
		int tooltipY = mouseY - 12;
		if (tooltipY < 4)
			tooltipY = 4;
		else if (tooltipY + tooltipHeight + 4 > screenHeight)
			tooltipY = screenHeight - tooltipHeight - 4;

		int bg = scaleAlpha(BACKGROUND, .75f * fade);
		int borderTop = scaleAlpha(BORDER_TOP, fade);
		int borderBottom = scaleAlpha(BORDER_BOTTOM, fade);
		int x = tooltipX;
		int y = tooltipY;
		int w = tooltipTextWidth;
		int h = tooltipHeight;

		g.fill(x - 3, y - 4, x + w + 3, y - 3, bg);
		g.fill(x - 3, y + h + 3, x + w + 3, y + h + 4, bg);
		g.fill(x - 3, y - 3, x + w + 3, y + h + 3, bg);
		g.fill(x - 4, y - 3, x - 3, y + h + 3, bg);
		g.fill(x + w + 3, y - 3, x + w + 4, y + h + 3, bg);
		g.fillGradient(x - 3, y - 3 + 1, x - 3 + 1, y + h + 3 - 1, borderTop, borderBottom);
		g.fillGradient(x + w + 2, y - 3 + 1, x + w + 3, y + h + 3 - 1, borderTop, borderBottom);
		g.fill(x - 3, y - 3, x + w + 3, y - 3 + 1, borderTop);
		g.fill(x - 3, y + h + 2, x + w + 3, y + h + 3, borderBottom);

		int textColor = scaleAlpha(0xFFFFFFFF, Math.max(fade, .1f));
		for (int i = 0; i < lines.size(); i++) {
			g.text(font, lines.get(i), x, y, textColor, true);
			if (i == 0)
				y += 2;
			y += 10;
		}
	}

	private static int scaleAlpha(int argb, float scale) {
		int alpha = Mth.clamp(Math.round(((argb >>> 24) & 0xFF) * scale), 0, 255);
		return (alpha << 24) | (argb & 0xFFFFFF);
	}

	public static BlockPos proxiedOverlayPosition(Level level, BlockPos pos) {
		BlockState targetedState = level.getBlockState(pos);
		if (targetedState.getBlock() instanceof IProxyHoveringInformation proxy)
			return proxy.getInformationSource(level, pos, targetedState);
		return pos;
	}

}
