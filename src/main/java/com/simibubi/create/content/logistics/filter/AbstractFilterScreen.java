package com.simibubi.create.content.logistics.filter;

import static com.simibubi.create.foundation.gui.AllGuiTextures.PLAYER_INVENTORY;

import java.util.Collections;
import java.util.List;

import com.google.common.collect.ImmutableList;
import com.simibubi.create.content.logistics.filter.AbstractFilterMenu;
import com.simibubi.create.content.logistics.filter.FilterScreenPacket;
import com.simibubi.create.content.logistics.filter.FilterScreenPacket.Option;
import com.simibubi.create.foundation.gui.AllGuiTextures;
import com.simibubi.create.foundation.gui.AllIcons;
import com.simibubi.create.foundation.gui.menu.AbstractSimiContainerScreen;
import com.simibubi.create.foundation.gui.menu.ClearMenuPacket;
import com.simibubi.create.foundation.gui.widget.IconButton;
import com.simibubi.create.foundation.item.TooltipHelper;
import com.simibubi.create.foundation.lib.lang.FontHelper.Palette;

import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.renderer.Rect2i;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.client.network.ClientPacketDistributor;

public abstract class AbstractFilterScreen<F extends AbstractFilterMenu> extends AbstractSimiContainerScreen<F> {

    protected AllGuiTextures background;
    private List<Rect2i> extraAreas = Collections.emptyList();

    private IconButton resetButton;
    private IconButton confirmButton;

    protected AbstractFilterScreen(F menu, Inventory inv, Component title, AllGuiTextures background) {
        super(
            menu,
            inv,
            title,
            Math.max(background.getWidth(), PLAYER_INVENTORY.getWidth()),
            background.getHeight() + 4 + PLAYER_INVENTORY.getHeight()
        );
        this.background = background;
    }

    @Override
    protected void init() {
        super.init();

        resetButton = new IconButton(
            leftPos + background.getWidth() - 62,
            topPos + background.getHeight() - 24,
            AllIcons.I_TRASH
        );
        resetButton.withCallback(() -> {
            menu.clearContents();
            contentsCleared();
            ClientPacketDistributor.sendToServer(ClearMenuPacket.INSTANCE);
        });
        confirmButton = new IconButton(
            leftPos + background.getWidth() - 33,
            topPos + background.getHeight() - 24,
            AllIcons.I_CONFIRM
        );
        confirmButton.withCallback(() -> {
            minecraft.player.closeContainer();
        });

        addRenderableWidget(resetButton);
        addRenderableWidget(confirmButton);

        extraAreas = ImmutableList.of(new Rect2i(
            leftPos + background.getWidth(),
            topPos + background.getHeight() - 40,
            80,
            48
        ));

    }

    @Override
    public void extractBackground(GuiGraphicsExtractor graphics, int mouseX, int mouseY, float partialTicks) {
        super.extractBackground(graphics, mouseX, mouseY, partialTicks);
        int invX = getLeftOfCentered(PLAYER_INVENTORY.getWidth());
        int invY = topPos + background.getHeight() + 4;
        renderPlayerInventory(graphics, invX, invY);

        // Port: Catnip's ElementWidget/GuiGameElement replaced by a scaled GUI item draw (same place, 4x)
        graphics.pose().pushMatrix();
        graphics.pose().translate(leftPos + background.getWidth() + 8, topPos + background.getHeight() - 52);
        graphics.pose().scale(4, 4);
        graphics.fakeItem(menu.contentHolder, 0, 0);
        graphics.pose().popMatrix();

        background.render(graphics, leftPos, topPos);
        graphics.text(
            font,
            title,
            leftPos + (background.getWidth() - 8) / 2 - font.width(title) / 2,
            topPos + 4,
            getTitleColor(),
            false
        );
    }

    protected int getTitleColor() {
        return 0xFF592424;
    }

    @Override
    protected void containerTick() {
        if (!ItemStack.matches(minecraft.player.getMainHandItem(), menu.contentHolder)) {
            minecraft.player.closeContainer();
        }

        super.containerTick();

        handleTooltips();
        handleIndicators();
    }

    protected void handleTooltips() {
        List<IconButton> tooltipButtons = getTooltipButtons();

        boolean hasShift = minecraft.hasShiftDown();
        for (IconButton button : tooltipButtons) {
            if (!button.getToolTip().isEmpty()) {
                button.setToolTip(button.getToolTip().getFirst());
                button.getToolTip().add(TooltipHelper.holdShift(Palette.YELLOW, hasShift));
            }
        }

        if (hasShift) {
            List<MutableComponent> tooltipDescriptions = getTooltipDescriptions();
            for (int i = 0; i < tooltipButtons.size(); i++) {
                fillToolTip(tooltipButtons.get(i), tooltipDescriptions.get(i));
            }
        }
    }

    public void handleIndicators() {
        for (IconButton button : getTooltipButtons()) {
            button.green = !isButtonEnabled(button);
        }
    }

    protected abstract boolean isButtonEnabled(IconButton button);

    protected List<IconButton> getTooltipButtons() {
        return Collections.emptyList();
    }

    protected List<MutableComponent> getTooltipDescriptions() {
        return Collections.emptyList();
    }

    private void fillToolTip(IconButton button, Component tooltip) {
        if (!button.isHoveredOrFocused()) {
            return;
        }
        List<Component> tip = button.getToolTip();
        tip.addAll(TooltipHelper.cutTextComponent(tooltip, Palette.ALL_GRAY));
    }

    protected void contentsCleared() {
    }

    protected void sendOptionUpdate(Option option) {
        ClientPacketDistributor.sendToServer(new FilterScreenPacket(option));
    }

    @Override
    public List<Rect2i> getExtraAreas() {
        return extraAreas;
    }

}
