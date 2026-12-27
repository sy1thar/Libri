package com.libri.client.gui;

import com.libri.config.ModConfig;
import com.libri.menu.ForgeCombineMenu;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.core.component.DataComponents;
import net.minecraft.network.chat.Component;
import net.minecraft.network.protocol.game.ServerboundRenameItemPacket;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.AnvilMenu;
import net.minecraft.world.inventory.ContainerListener;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;

/** The anvil screen in the forge's look; behaviour follows the vanilla AnvilScreen. */
public class ForgeCombineScreen extends ForgeScreen<ForgeCombineMenu> implements ContainerListener {
    private static final int VANILLA_LEVEL_CAP = 40;
    private EditBox name;

    public ForgeCombineScreen(ForgeCombineMenu menu, Inventory inventory, Component title) {
        super(menu, inventory, title);
    }

    @Override
    protected void init() {
        super.init();
        name = new EditBox(font, leftPos + 66, topPos + 29, 111, 12, Component.translatable("container.repair"));
        name.setCanLoseFocus(false);
        name.setTextColor(0xFFFFFFFF);
        name.setTextColorUneditable(0xFFFFFFFF);
        name.setInvertHighlightedTextColor(false);
        name.setBordered(false);
        name.setMaxLength(AnvilMenu.MAX_NAME_LENGTH);
        name.setResponder(this::onNameChanged);
        name.setValue("");
        addRenderableWidget(name);
        name.setEditable(menu.getSlot(AnvilMenu.INPUT_SLOT).hasItem());
        menu.addSlotListener(this);
    }

    @Override
    protected void setInitialFocus() {
        setInitialFocus(name);
    }

    @Override
    public void resize(int width, int height) {
        String typed = name.getValue();
        menu.removeSlotListener(this);
        init(width, height);
        name.setValue(typed);
    }

    @Override
    public void removed() {
        super.removed();
        menu.removeSlotListener(this);
    }

    @Override
    public boolean keyPressed(KeyEvent event) {
        if (event.isEscape()) {
            minecraft.player.closeContainer();
            return true;
        }
        // Letters typed into the name must not trigger key bindings.
        return name.keyPressed(event) || name.canConsumeInput() || super.keyPressed(event);
    }

    private void onNameChanged(String typed) {
        Slot input = menu.getSlot(AnvilMenu.INPUT_SLOT);
        if (!input.hasItem()) {
            return;
        }
        ItemStack stack = input.getItem();
        String newName = !stack.has(DataComponents.CUSTOM_NAME) && typed.equals(stack.getHoverName().getString()) ? "" : typed;
        if (menu.setItemName(newName)) {
            minecraft.player.connection.send(new ServerboundRenameItemPacket(newName));
        }
    }

    @Override
    public void slotChanged(AbstractContainerMenu changed, int slot, ItemStack stack) {
        if (slot == AnvilMenu.INPUT_SLOT) {
            name.setValue(stack.isEmpty() ? "" : stack.getHoverName().getString());
            name.setEditable(!stack.isEmpty());
            setFocused(name);
        }
    }

    @Override
    public void dataChanged(AbstractContainerMenu changed, int property, int value) {}

    @Override
    protected void extractLabels(GuiGraphicsExtractor graphics, int mouseX, int mouseY) {
        super.extractLabels(graphics, mouseX, mouseY);
        int cost = menu.getCost();
        if (cost <= 0) {
            return;
        }
        Slot result = menu.getSlot(AnvilMenu.RESULT_SLOT);
        if (cost >= VANILLA_LEVEL_CAP && !ModConfig.get().removeAnvilCap && !minecraft.player.hasInfiniteMaterials()) {
            note(graphics, Component.translatable("container.repair.expensive"), RED);
        } else if (result.hasItem()) {
            note(graphics, Component.translatable("container.repair.cost", cost), result.mayPickup(minecraft.player) ? GREEN : RED);
        }
    }
}
