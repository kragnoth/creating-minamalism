package com.simibubi.create.foundation.lib.lang;

import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Style;
import net.minecraft.network.chat.TextColor;

/**
 * Port replacement for Catnip's {@code FontHelper} (white-room, same names): only the {@link Palette} that Create's
 * item descriptions take. Text wrapping lives in {@code TooltipHelper.cutStringTextComponent}.
 */
public final class FontHelper {
	private FontHelper() {}

	/** Primary text style and the style of {@code _highlighted_} words. */
	public record Palette(Style primary, Style highlight) {
		public static final Palette STANDARD_CREATE = ofColors(0xC9974C, 0xF1DD79);
		public static final Palette BLUE = ofColors(0x5391E1, 0x91BCF1);
		public static final Palette GREEN = ofColors(0x4D9162, 0x8FD9A8);
		public static final Palette YELLOW = ofColors(0xC9A64C, 0xF1E079);
		public static final Palette RED = ofColors(0xC94C4C, 0xF17979);
		public static final Palette PURPLE = ofColors(0x9A5BC9, 0xD099F1);
		public static final Palette GRAY = of(ChatFormatting.DARK_GRAY, ChatFormatting.GRAY);
		public static final Palette ALL_GRAY = of(ChatFormatting.GRAY, ChatFormatting.GRAY);
		public static final Palette GRAY_AND_WHITE = of(ChatFormatting.GRAY, ChatFormatting.WHITE);
		public static final Palette GRAY_AND_BLUE = of(ChatFormatting.GRAY, ChatFormatting.BLUE);
		public static final Palette GRAY_AND_GOLD = of(ChatFormatting.GRAY, ChatFormatting.GOLD);

		public static Palette ofColors(int primary, int highlight) {
			return new Palette(Style.EMPTY.withColor(TextColor.fromRgb(primary)),
				Style.EMPTY.withColor(TextColor.fromRgb(highlight)));
		}

		public static Palette of(ChatFormatting primary, ChatFormatting highlight) {
			return new Palette(Style.EMPTY.applyFormat(primary), Style.EMPTY.applyFormat(highlight));
		}
	}
}
