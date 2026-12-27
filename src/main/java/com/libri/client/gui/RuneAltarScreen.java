package com.libri.client.gui;

import com.libri.LibriMod;
import com.libri.menu.RuneAltarMenu;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.world.entity.player.Inventory;

public class RuneAltarScreen extends AbstractContainerScreen<RuneAltarMenu> {
    private static final Identifier TEXTURE = Identifier.fromNamespaceAndPath(LibriMod.MOD_ID, "textures/gui/rune_altar.png");
    private static final int GREEN = 0xFF80FF6E, RED = 0xFFFF6060;

    public RuneAltarScreen(RuneAltarMenu menu, Inventory inventory, Component title) {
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
        int shards = menu.shardCost();
        if (shards == 0) return;
        int present = menu.getSlot(RuneAltarMenu.SHARD_SLOT).getItem().getCount();
        centred(graphics, Component.literal(present + "/" + shards), 82, present >= shards);
        boolean affordable = minecraft.player.hasInfiniteMaterials() || minecraft.player.experienceLevel >= menu.experienceCost();
        centred(graphics, Component.translatable("container.libri.alchemy_table.cost", menu.experienceCost()), 142, affordable);
    }

    private void centred(GuiGraphicsExtractor graphics, Component text, int x, boolean enough) {
        graphics.text(font, text, x - font.width(text) / 2, 84, enough ? GREEN : RED, true);
    }
}
