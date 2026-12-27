package com.libri.client.gui;

import com.libri.LibriMod;
import com.libri.menu.AlchemyTableMenu;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.world.entity.player.Inventory;

public class AlchemyTableScreen extends AbstractContainerScreen<AlchemyTableMenu> {
    private static final Identifier TEXTURE = Identifier.fromNamespaceAndPath(LibriMod.MOD_ID, "textures/gui/alchemy_table.png");

    public AlchemyTableScreen(AlchemyTableMenu menu, Inventory inventory, Component title) {
        super(menu, inventory, title, 176, 190);
    }

    @Override
    public void extractBackground(GuiGraphicsExtractor graphics, int mouseX, int mouseY, float partialTick) {
        super.extractBackground(graphics, mouseX, mouseY, partialTick);
        graphics.blit(RenderPipelines.GUI_TEXTURED, TEXTURE, leftPos, topPos, 0.0f, 0.0f, imageWidth, imageHeight, 256, 256);
    }

    @Override
    protected void extractLabels(GuiGraphicsExtractor graphics, int mouseX, int mouseY) {
        graphics.text(font, title, 8, 7, 0xFFFFE296, true);
        int cost = menu.cost();
        if (cost > 0) {
            Component text = Component.translatable("container.libri.alchemy_table.cost", cost);
            boolean affordable = menu.getSlot(AlchemyTableMenu.RESULT_SLOT).mayPickup(minecraft.player);
            graphics.text(font, text, 147 - font.width(text) / 2, 80, affordable ? 0xFF80FF6E : 0xFFFF6060, true);
        }
    }
}
