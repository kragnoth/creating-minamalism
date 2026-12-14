package com.simibubi.create.foundation.gui.widget;

// Create's widget, 26.1 rendering from Create Fly's port (CC0).

import java.util.function.Consumer;
import java.util.function.Function;

import org.jspecify.annotations.Nullable;

import com.simibubi.create.foundation.blockEntity.behaviour.scrollValue.ScrollValueBehaviour.StepContext;
import com.simibubi.create.foundation.lib.gui.widget.AbstractSimiWidget;
import com.simibubi.create.foundation.utility.CreateLang;

import net.minecraft.ChatFormatting;
import net.minecraft.client.Minecraft;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.sounds.SoundEvents;

/**
 * Create's ScrollInput: a value changed with the mouse wheel (shift = bigger steps), with a title / hint tooltip.
 * Port changes: no {@code writingTo(Label)} (Label not ported yet); the scroll sound is the note block hat it plays in
 * Create.
 */
public class ScrollInput extends AbstractSimiWidget {

	protected @Nullable Consumer<Integer> onScroll;
	protected int state;
	protected @Nullable Component title = CreateLang.translateDirect("gui.scrollInput.defaultTitle");
	protected final Component scrollToModify = CreateLang.translateDirect("gui.scrollInput.scrollToModify");
	protected final Component shiftScrollsFaster = CreateLang.translateDirect("gui.scrollInput.shiftScrollsFaster");
	protected @Nullable Component hint = null;
	protected boolean inverted;
	protected boolean soundPlayed;
	protected Function<Integer, Component> formatter;

	protected int min, max;
	protected int shiftStep;
	Function<StepContext, Integer> step;

	public ScrollInput(int xIn, int yIn, int widthIn, int heightIn) {
		super(xIn, yIn, widthIn, heightIn);
		state = 0;
		min = 0;
		max = 1;
		shiftStep = 5;
		step = standardStep();
		formatter = i -> {
			return Component.literal(String.valueOf(i));
		};
		soundPlayed = false;
	}

	public Function<StepContext, Integer> standardStep() {
		return c -> c.shift ? shiftStep : 1;
	}

	public ScrollInput inverted() {
		inverted = true;
		return this;
	}

	public ScrollInput withRange(int min, int max) {
		this.min = min;
		this.max = max;
		return this;
	}

	public ScrollInput calling(Consumer<Integer> onScroll) {
		this.onScroll = onScroll;
		return this;
	}

	public ScrollInput format(Function<Integer, Component> formatter) {
		this.formatter = formatter;
		return this;
	}

	public ScrollInput removeCallback() {
		this.onScroll = null;
		return this;
	}

	public ScrollInput titled(@Nullable MutableComponent title) {
		this.title = title;
		updateTooltip();
		return this;
	}

	public ScrollInput addHint(MutableComponent hint) {
		this.hint = hint;
		updateTooltip();
		return this;
	}

	public ScrollInput withStepFunction(Function<StepContext, Integer> step) {
		this.step = step;
		return this;
	}

	@Override
	public void tick() {
		super.tick();
		soundPlayed = false;
	}

	public int getState() {
		return state;
	}

	public ScrollInput setState(int state) {
		this.state = state;
		clampState();
		updateTooltip();
		return this;
	}

	public ScrollInput withShiftStep(int step) {
		shiftStep = step;
		return this;
	}

	@Override
	public boolean mouseScrolled(double pMouseX, double pMouseY, double pScrollX, double pScrollY) {
		if (inverted) {
			pScrollY *= -1;
		}

		StepContext context = new StepContext();
		Minecraft mc = Minecraft.getInstance();
		context.control = mc.hasControlDown();
		context.shift = mc.hasShiftDown();
		context.currentValue = state;
		context.forward = pScrollY > 0;

		int priorState = state;
		boolean shifted = context.shift;
		int step = (int) Math.signum(pScrollY) * this.step.apply(context);

		state += step;
		if (shifted) {
			state -= state % shiftStep;
		}

		clampState();

		if (priorState != state) {
			if (!soundPlayed) {
				// Create's SCROLL_VALUE sound is the note block hat at volume .25
				mc.getSoundManager().play(SimpleSoundInstance.forUI(SoundEvents.NOTE_BLOCK_HAT.value(),
					1.5f + 0.1f * (state - min) / (max - min), .25f));
			}
			soundPlayed = true;
			onChanged();
		}

		return priorState != state;
	}

	protected void clampState() {
		if (state >= max) {
			state = max - 1;
		}
		if (state < min) {
			state = min;
		}
	}

	public void onChanged() {
		if (onScroll != null) {
			onScroll.accept(state);
		}
		updateTooltip();
	}

	protected void updateTooltip() {
		toolTip.clear();
		if (title == null) {
			return;
		}
		toolTip.add(title.plainCopy().withStyle(s -> s.withColor(HEADER_RGB.getRGB())));
		if (hint != null) {
			toolTip.add(hint.plainCopy().withStyle(s -> s.withColor(HINT_RGB.getRGB())));
		}
		toolTip.add(scrollToModify.plainCopy().withStyle(ChatFormatting.ITALIC, ChatFormatting.DARK_GRAY));
		toolTip.add(shiftScrollsFaster.plainCopy().withStyle(ChatFormatting.ITALIC, ChatFormatting.DARK_GRAY));
	}

}
