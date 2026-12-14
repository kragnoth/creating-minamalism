package com.simibubi.create.foundation.utility;

import java.text.NumberFormat;
import java.util.List;
import java.util.Locale;

import org.jspecify.annotations.Nullable;

import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.world.entity.player.Player;

/**
 * Stand-in for Catnip's {@code net.createmod.catnip.lang.LangBuilder} (Catnip is not available for 26.1.2): the
 * subset Create's goggle tooltips use, with the same method names so ported Create code reads the same.
 * <p>
 * Differences: {@link #forGoggles} indents with plain spaces (Catnip scales the count to the font's space width);
 * numbers use the JVM default locale (Catnip uses the game's language).
 */
public class LangBuilder {

	private final String namespace;
	private @Nullable MutableComponent component;

	public LangBuilder(String namespace) {
		this.namespace = namespace;
	}

	public LangBuilder space() {
		return text(" ");
	}

	public LangBuilder newLine() {
		return text("\n");
	}

	/** Appends a translation of {@code namespace + "." + langKey}. */
	public LangBuilder translate(String langKey, Object... args) {
		return add(Component.translatable(namespace + "." + langKey, resolveBuilders(args)));
	}

	/** Catnip's resolveBuilders: LangBuilder arguments become their components. */
	public static Object[] resolveBuilders(Object[] args) {
		for (int i = 0; i < args.length; i++)
			if (args[i] instanceof LangBuilder builder)
				args[i] = builder.component();
		return args;
	}

	public LangBuilder text(String literalText) {
		return add(Component.literal(literalText));
	}

	public LangBuilder text(ChatFormatting format, String literalText) {
		return add(Component.literal(literalText)
			.withStyle(format));
	}

	public LangBuilder text(int color, String literalText) {
		return add(Component.literal(literalText)
			.withColor(color));
	}

	public LangBuilder add(LangBuilder otherBuilder) {
		return add(otherBuilder.component());
	}

	public LangBuilder number(double d) {
		return text(formatNumber(d));
	}

	public LangBuilder add(Component customComponent) {
		MutableComponent copy = customComponent.copy();
		if (component == null)
			component = copy;
		else
			component.append(copy);
		return this;
	}

	/** Applies the format to everything added so far. */
	public LangBuilder style(ChatFormatting... styles) {
		assertComponent();
		component = component.withStyle(styles);
		return this;
	}

	public LangBuilder color(int color) {
		assertComponent();
		component = component.withColor(color);
		return this;
	}

	public MutableComponent component() {
		assertComponent();
		return component;
	}

	public String string() {
		return component().getString();
	}

	/** Catnip: shows the line above the hotbar. */
	public void sendStatus(Player player) {
		player.sendOverlayMessage(component());
	}

	/** Catnip: sends the line to the player's chat. */
	public void sendChat(Player player) {
		player.sendSystemMessage(component());
	}

	public void forGoggles(List<? super MutableComponent> tooltip) {
		forGoggles(tooltip, 0);
	}

	public void forGoggles(List<? super MutableComponent> tooltip, int indents) {
		tooltip.add(Component.literal(" ".repeat(4 + indents))
			.append(component()));
	}

	public void addTo(List<? super MutableComponent> tooltip) {
		tooltip.add(component());
	}

	private void assertComponent() {
		if (component == null)
			throw new IllegalStateException("No components were added to builder");
	}

	public static String formatNumber(double d) {
		NumberFormat format = NumberFormat.getInstance(Locale.getDefault());
		format.setMaximumFractionDigits(2);
		format.setMinimumFractionDigits(0);
		format.setGroupingUsed(true);
		return format.format(d);
	}

}
