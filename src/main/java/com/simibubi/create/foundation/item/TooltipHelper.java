package com.simibubi.create.foundation.item;

import java.util.ArrayList;
import java.util.List;

import com.simibubi.create.foundation.lib.lang.FontHelper.Palette;
import com.simibubi.create.foundation.utility.CreateLang;

import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.network.chat.Style;

/**
 * Port of the parts of Create's TooltipHelper the goggle tooltips use.
 * <p>
 * Port change: {@link #cutTextComponent} wraps by character count ({@link #MAX_CHARS_PER_LINE}) instead of measuring
 * with the client font, so it is safe to call from common code. As in Create, words wrapped in underscores
 * ({@code _like_ _this_}) are highlighted and the underscores are dropped.
 */
public class TooltipHelper {

	public static final int MAX_CHARS_PER_LINE = 38;

	/** Create's TooltipHelper.addHint: a gold title line and the hint text cut into goggle lines. */
	public static void addHint(List<Component> tooltip, String hintKey, Object... messageParams) {
		CreateLang.translate(hintKey + ".title")
			.style(ChatFormatting.GOLD)
			.forGoggles(tooltip);
		Component hint = CreateLang.translateDirect(hintKey, messageParams);
		for (Component component : cutTextComponent(hint, ChatFormatting.GRAY, ChatFormatting.WHITE))
			CreateLang.builder()
				.add(component)
				.forGoggles(tooltip);
	}

	public static String makeProgressBar(int length, int filledLength) {
		StringBuilder bar = new StringBuilder(" ");
		int emptySpaces = length - filledLength;
		for (int i = 0; i < filledLength; i++)
			bar.append('█');
		for (int i = 0; i < emptySpaces; i++)
			bar.append('▒');
		return bar.append(' ')
			.toString();
	}

	/** Create's holdShift: the "Hold [Shift] for Summary" line. */
	public static MutableComponent holdShift(Palette palette, boolean highlighted) {
		return CreateLang.translateDirect("tooltip.holdForDescription", CreateLang.translateDirect("tooltip.keyShift")
			.withStyle(ChatFormatting.GRAY))
			.withStyle(ChatFormatting.DARK_GRAY);
	}

	/** Catnip's {@code cutTextComponent(Component, Palette)}. */
	public static List<Component> cutTextComponent(Component c, Palette palette) {
		return cutStringTextComponent(c.getString(), palette);
	}

	/** Create's Palette.GRAY_AND_WHITE: gray text, white highlights. */
	public static List<Component> cutTextComponent(Component c) {
		return cutTextComponent(c, ChatFormatting.GRAY, ChatFormatting.WHITE);
	}

	public static List<Component> cutTextComponent(Component c, ChatFormatting primary, ChatFormatting highlight) {
		String[] words = c.getString()
			.split(" ");
		List<Component> lines = new ArrayList<>();
		MutableComponent line = Component.empty();
		int width = 0;
		for (String word : words) {
			int len = word.replace("_", "")
				.length();
			if (width > 0 && width + 1 + len > MAX_CHARS_PER_LINE) {
				lines.add(line);
				line = Component.empty();
				width = 0;
			}
			if (width > 0) {
				line.append(Component.literal(" ")
					.withStyle(primary));
				width++;
			}
			boolean highlighted = false;
			for (String part : word.split("_", -1)) {
				if (!part.isEmpty())
					line.append(Component.literal(part)
						.withStyle(highlighted ? highlight : primary));
				highlighted = !highlighted;
			}
			width += len;
		}
		if (width > 0)
			lines.add(line);
		return lines;
	}

	/** Catnip's {@code cutStringTextComponent(String, Palette)}: wraps a lang line, {@code _highlights_} in the palette. */
	public static List<Component> cutStringTextComponent(String s, Palette palette) {
		return cutStringTextComponent(s, palette.primary(), palette.highlight(), 0);
	}

	/**
	 * Catnip's {@code cutStringTextComponent(String, Style, Style, int)}: wraps by {@link #MAX_CHARS_PER_LINE}, every
	 * line indented by {@code indent} spaces. Port change: highlighting runs across words ({@code _two words_}).
	 */
	public static List<Component> cutStringTextComponent(String s, Style primary, Style highlight, int indent) {
		String pad = " ".repeat(Math.max(0, indent));
		List<Component> lines = new ArrayList<>();
		MutableComponent line = Component.literal(pad);
		int width = 0;
		boolean highlighted = false;
		for (String word : s.split(" ")) {
			int len = word.replace("_", "")
				.length();
			if (width > 0 && width + 1 + len > MAX_CHARS_PER_LINE - indent) {
				lines.add(line);
				line = Component.literal(pad);
				width = 0;
			}
			if (width > 0) {
				line.append(Component.literal(" ")
					.withStyle(highlighted ? highlight : primary));
				width++;
			}
			String[] parts = word.split("_", -1);
			for (int i = 0; i < parts.length; i++) {
				if (i > 0)
					highlighted = !highlighted;
				if (!parts[i].isEmpty())
					line.append(Component.literal(parts[i])
						.withStyle(highlighted ? highlight : primary));
			}
			width += len;
		}
		if (width > 0)
			lines.add(line);
		return lines;
	}

}
