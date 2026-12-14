package com.simibubi.create.content.kinetics.transmission.sequencer;

import java.util.Vector;

import org.joml.Matrix3x2fStack;

import com.simibubi.create.AllBlocks;
import com.simibubi.create.foundation.gui.AllGuiTextures;
import com.simibubi.create.foundation.gui.AllIcons;
import com.simibubi.create.foundation.gui.widget.IconButton;
import com.simibubi.create.foundation.gui.widget.ScrollInput;
import com.simibubi.create.foundation.gui.widget.SelectionScrollInput;
import com.simibubi.create.foundation.lib.gui.AbstractSimiScreen;
import com.simibubi.create.foundation.utility.CreateLang;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.client.network.ClientPacketDistributor;

/**
 * Port of Create's SequencedGearshiftScreen: up to five instructions (turn angle, turn distance, delay, await
 * signal, end), each with a value and a speed modifier; the program is sent to the server when the screen closes.
 * 26.1.2 / port changes: drawing through {@link GuiGraphicsExtractor} (text colours carry alpha, as in Create Fly);
 * the 5x gearshift item on the right is drawn with {@code GuiGraphicsExtractor.item} (Catnip's GuiGameElement is
 * not ported); no ComputerCraft screen.
 */
public class SequencedGearshiftScreen extends AbstractSimiScreen {

	private final ItemStack renderedItem = new ItemStack(AllBlocks.SEQUENCED_GEARSHIFT.get());
	private final AllGuiTextures background = AllGuiTextures.SEQUENCER;
	private IconButton confirmButton;
	private SequencedGearshiftBlockEntity be;

	private Vector<Instruction> instructions;

	private Vector<Vector<ScrollInput>> inputs;

	public SequencedGearshiftScreen(SequencedGearshiftBlockEntity be) {
		super(CreateLang.translateDirect("gui.sequenced_gearshift.title"));
		this.instructions = be.instructions;
		this.be = be;
	}

	/** Client only: opened from {@link SequencedGearshiftBlock#useItemOn} for the local player. */
	public static void open(SequencedGearshiftBlockEntity be, Player player) {
		if (player instanceof LocalPlayer)
			Minecraft.getInstance()
				.setScreen(new SequencedGearshiftScreen(be));
	}

	@Override
	protected void init() {
		setWindowSize(background.getWidth(), background.getHeight());
		setWindowOffset(-20, 0);
		super.init();

		int x = guiLeft;
		int y = guiTop;

		inputs = new Vector<>(5);
		for (int row = 0; row < inputs.capacity(); row++)
			inputs.add(new Vector<>(3));

		for (int row = 0; row < instructions.size(); row++)
			initInputsOfRow(row, x, y);

		confirmButton =
			new IconButton(x + background.getWidth() - 33, y + background.getHeight() - 24, AllIcons.I_CONFIRM);
		confirmButton.withCallback(this::onClose);
		addRenderableWidget(confirmButton);
	}

	public void initInputsOfRow(int row, int backgroundX, int backgroundY) {
		int x = backgroundX + 30;
		int y = backgroundY + 20;
		int rowHeight = 22;

		Vector<ScrollInput> rowInputs = inputs.get(row);
		removeWidgets(rowInputs);
		rowInputs.clear();
		int index = row;
		Instruction instruction = instructions.get(row);

		ScrollInput type =
			new SelectionScrollInput(x, y + rowHeight * row, 50, 18).forOptions(SequencerInstructions.getOptions())
				.calling(state -> instructionUpdated(index, state))
				.setState(instruction.instruction.ordinal())
				.titled(CreateLang.translateDirect("gui.sequenced_gearshift.instruction"));
		ScrollInput value =
			new ScrollInput(x + 58, y + rowHeight * row, 28, 18).calling(state -> instruction.value = state);
		ScrollInput direction = new SelectionScrollInput(x + 88, y + rowHeight * row, 28, 18)
			.forOptions(InstructionSpeedModifiers.getOptions())
			.calling(state -> instruction.speedModifier = InstructionSpeedModifiers.values()[state])
			.titled(CreateLang.translateDirect("gui.sequenced_gearshift.speed"));

		rowInputs.add(type);
		rowInputs.add(value);
		rowInputs.add(direction);

		addRenderableWidgets(rowInputs);
		updateParamsOfRow(row);
	}

	public void updateParamsOfRow(int row) {
		Instruction instruction = instructions.get(row);
		Vector<ScrollInput> rowInputs = inputs.get(row);
		SequencerInstructions def = instruction.instruction;
		boolean hasValue = def.hasValueParameter;
		boolean hasModifier = def.hasSpeedParameter;

		ScrollInput value = rowInputs.get(1);
		value.active = value.visible = hasValue;
		if (hasValue)
			value.withRange(1, def.maxValue + 1)
				.titled(CreateLang.translateDirect(def.parameterKey))
				.withShiftStep(def.shiftStep)
				.setState(instruction.value)
				.onChanged();
		if (def == SequencerInstructions.DELAY) {
			value.withStepFunction(context -> {
				int v = context.currentValue;
				if (!context.forward)
					v--;
				if (v < 20)
					return context.shift ? 20 : 1;
				return context.shift ? 100 : 20;
			});
		} else
			value.withStepFunction(value.standardStep());

		ScrollInput modifier = rowInputs.get(2);
		modifier.active = modifier.visible = hasModifier;
		if (hasModifier)
			modifier.setState(instruction.speedModifier.ordinal());
	}

	@Override
	protected void renderWindow(GuiGraphicsExtractor graphics, int mouseX, int mouseY, float partialTicks) {
		int x = guiLeft;
		int y = guiTop;

		background.render(graphics, x, y);

		for (int row = 0; row < instructions.capacity(); row++) {
			AllGuiTextures toDraw = AllGuiTextures.SEQUENCER_EMPTY;
			toDraw.render(graphics, x, y + 16 + toDraw.getHeight() * row);
		}

		for (int row = 0; row < instructions.capacity(); row++) {
			AllGuiTextures toDraw = AllGuiTextures.SEQUENCER_EMPTY;
			int yOffset = toDraw.getHeight() * row;
			if (row >= instructions.size()) {
				toDraw.render(graphics, x, y + 16 + yOffset);
				continue;
			}

			Instruction instruction = instructions.get(row);
			SequencerInstructions def = instruction.instruction;
			def.background.render(graphics, x, y + 16 + yOffset);

			label(graphics, 36, yOffset - 1, CreateLang.translateDirect(def.translationKey));
			if (def.hasValueParameter) {
				String text = def.formatValue(instruction.value);
				int stringWidth = font.width(text);
				label(graphics, 90 + (12 - stringWidth / 2), yOffset - 1, Component.literal(text));
			}
			if (def.hasSpeedParameter)
				label(graphics, 127, yOffset - 1, instruction.speedModifier.label);
		}

		graphics.text(font, title, x + (background.getWidth() - 8) / 2 - font.width(title) / 2, y + 4, 0xFF592424,
			false);
		renderAdditional(graphics, x, y);
	}

	/** Create: GuiGameElement.of(item).at(right of the window, 100).scale(5). */
	private void renderAdditional(GuiGraphicsExtractor graphics, int guiLeft, int guiTop) {
		Matrix3x2fStack pose = graphics.pose();
		pose.pushMatrix();
		pose.translate(guiLeft + background.getWidth() + 6, guiTop + background.getHeight() - 56);
		pose.scale(5, 5);
		graphics.item(renderedItem, 0, 0);
		pose.popMatrix();
	}

	private void label(GuiGraphicsExtractor graphics, int x, int y, Component text) {
		graphics.text(font, text, guiLeft + x, guiTop + 26 + y, 0xFFFFFFEE, true);
	}

	public void sendPacket() {
		ClientPacketDistributor.sendToServer(new ConfigureSequencedGearshiftPacket(be.getBlockPos(), instructions));
	}

	@Override
	public void removed() {
		sendPacket();
	}

	private void instructionUpdated(int index, int state) {
		SequencerInstructions newValue = SequencerInstructions.values()[state];
		instructions.get(index).instruction = newValue;
		instructions.get(index).value = newValue.defaultValue;
		updateParamsOfRow(index);
		if (newValue == SequencerInstructions.END) {
			for (int i = instructions.size() - 1; i > index; i--) {
				instructions.remove(i);
				Vector<ScrollInput> rowInputs = inputs.get(i);
				removeWidgets(rowInputs);
				rowInputs.clear();
			}
		} else {
			if (index + 1 < instructions.capacity() && index + 1 == instructions.size()) {
				instructions.add(new Instruction(SequencerInstructions.END));
				initInputsOfRow(index + 1, guiLeft, guiTop);
			}
		}
	}

}
