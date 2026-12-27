package com.libri.client.gui;

import com.libri.menu.ForgeDisenchantMenu;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.inventory.GrindstoneMenu;

public class ForgeDisenchantScreen extends ForgeScreen<ForgeDisenchantMenu> {
    public ForgeDisenchantScreen(ForgeDisenchantMenu menu, Inventory inventory, Component title) {
        super(menu, inventory, title);
    }

    @Override
    protected void extractLabels(GuiGraphicsExtractor graphics, int mouseX, int mouseY) {
        super.extractLabels(graphics, mouseX, mouseY);
        boolean enchanted = menu.getSlot(GrindstoneMenu.INPUT_SLOT).getItem().isEnchanted()
                || menu.getSlot(GrindstoneMenu.ADDITIONAL_SLOT).getItem().isEnchanted();
        if (enchanted && menu.getSlot(GrindstoneMenu.RESULT_SLOT).hasItem()) {
            note(graphics, Component.translatable("gui.libri.forge.experience"), GREEN);
        }
    }
}
