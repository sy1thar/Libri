package com.libri.client.gui;

import com.libri.artifact.ArtifactContainer;
import com.libri.artifact.ArtifactMenu;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.Tooltip;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.client.gui.screens.inventory.CreativeModeInventoryScreen;
import net.minecraft.client.gui.screens.inventory.InventoryScreen;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.inventory.Slot;

public class ArtifactScreen extends AbstractContainerScreen<ArtifactMenu> {
    public ArtifactScreen(ArtifactMenu menu, Inventory playerInventory, Component title) {
        super(menu, playerInventory, title, 176, 136);
        this.inventoryLabelY = 43;
    }

    @Override
    protected void init() {
        super.init();
        addRenderableWidget(Button.builder(Component.literal("←"), btn -> returnToInventory())
                .bounds(this.leftPos + this.imageWidth - 22, this.topPos + 4, 16, 14)
                .tooltip(Tooltip.create(Component.translatable("gui.libri.artifacts.back")))
                .build());
    }

    private void returnToInventory() {
        if (this.minecraft == null || this.minecraft.player == null) {
            return;
        }
        this.minecraft.player.closeContainer();
        if (this.minecraft.player.isCreative() && this.minecraft.player.connection != null) {
            this.minecraft.setScreenAndShow(new CreativeModeInventoryScreen(
                    this.minecraft.player,
                    this.minecraft.player.connection.enabledFeatures(),
                    this.minecraft.options.operatorItemsTab().get()
            ));
        } else {
            this.minecraft.setScreenAndShow(new InventoryScreen(this.minecraft.player));
        }
    }

    @Override
    public void extractBackground(GuiGraphicsExtractor graphics, int mouseX, int mouseY, float partialTick) {
        int x = this.leftPos;
        int y = this.topPos;
        int w = this.imageWidth;
        int h = this.imageHeight;

        drawVanillaPanel(graphics, x, y, w, h);

        for (int i = 0; i < this.menu.slots.size(); i++) {
            Slot slot = this.menu.slots.get(i);
            drawSlotBox(graphics, x + slot.x - 1, y + slot.y - 1, i < ArtifactContainer.SLOT_COUNT && !slot.hasItem());
        }
    }

    private static void drawVanillaPanel(GuiGraphicsExtractor graphics, int x, int y, int w, int h) {
        // Outer rounded 1px black border matching vanilla container silhouette
        graphics.fill(x + 2, y, x + w - 2, y + 1, 0xFF000000);
        graphics.fill(x + 2, y + h - 1, x + w - 2, y + h, 0xFF000000);
        graphics.fill(x, y + 2, x + 1, y + h - 2, 0xFF000000);
        graphics.fill(x + w - 1, y + 2, x + w, y + h - 2, 0xFF000000);
        graphics.fill(x + 1, y + 1, x + 2, y + 2, 0xFF000000);
        graphics.fill(x + w - 2, y + 1, x + w - 1, y + 2, 0xFF000000);
        graphics.fill(x + 1, y + h - 2, x + 2, y + h - 1, 0xFF000000);
        graphics.fill(x + w - 2, y + h - 2, x + w - 1, y + h - 1, 0xFF000000);

        // Main panel fill
        graphics.fill(x + 1, y + 1, x + w - 1, y + h - 1, 0xFFC6C6C6);
        graphics.fill(x + 1, y + 1, x + 2, y + 2, 0xFF000000);
        graphics.fill(x + w - 2, y + 1, x + w - 1, y + 2, 0xFF000000);
        graphics.fill(x + 1, y + h - 2, x + 2, y + h - 1, 0xFF000000);
        graphics.fill(x + w - 2, y + h - 2, x + w - 1, y + h - 1, 0xFF000000);

        // Vanilla 2px inner bevel (top/left highlight, bottom/right shadow)
        graphics.fill(x + 2, y + 1, x + w - 2, y + 3, 0xFFFFFFFF);
        graphics.fill(x + 1, y + 2, x + 3, y + h - 2, 0xFFFFFFFF);
        graphics.fill(x + 2, y + h - 3, x + w - 2, y + h - 1, 0xFF555555);
        graphics.fill(x + w - 3, y + 2, x + w - 1, y + h - 2, 0xFF555555);
        // Corner bevel blend pixels
        graphics.fill(x + 2, y + h - 3, x + 3, y + h - 2, 0xFFC6C6C6);
        graphics.fill(x + w - 3, y + 2, x + w - 2, y + 3, 0xFFC6C6C6);
    }

    private static void drawSlotBox(GuiGraphicsExtractor graphics, int sx, int sy, boolean isEmptyArtifactSlot) {
        graphics.fill(sx, sy, sx + 18, sy + 18, 0xFF8B8B8B);
        graphics.fill(sx, sy, sx + 17, sy + 1, 0xFF373737);
        graphics.fill(sx, sy, sx + 1, sy + 17, 0xFF373737);
        graphics.fill(sx + 1, sy + 17, sx + 18, sy + 18, 0xFFFFFFFF);
        graphics.fill(sx + 17, sy + 1, sx + 18, sy + 18, 0xFFFFFFFF);
        if (isEmptyArtifactSlot) {
            // Subtle inner golden ring motif to identify artifact slots
            graphics.fill(sx + 6, sy + 5, sx + 12, sy + 6, 0x66D9B44A);
            graphics.fill(sx + 6, sy + 12, sx + 12, sy + 13, 0x66D9B44A);
            graphics.fill(sx + 5, sy + 6, sx + 6, sy + 12, 0x66D9B44A);
            graphics.fill(sx + 12, sy + 6, sx + 13, sy + 12, 0x66D9B44A);
        }
    }
}
