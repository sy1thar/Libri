package com.libri.client.gui;

import com.libri.LibriMod;
import com.libri.menu.ForgeMenu;
import com.libri.network.ModNetworking;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;

/** Shared look of the three forge tabs: the background with the tabs on its left side. */
public abstract class ForgeScreen<T extends AbstractContainerMenu & ForgeMenu> extends AbstractContainerScreen<T> {
    protected static final int GREEN = 0xFF80FF6E;
    protected static final int RED = 0xFFFF6060;
    private static final Identifier GEMS_ICON = texture("forge_tab_gems");
    private static final int TAB_WIDTH = 28;
    private static final int TAB_HEIGHT = 27;
    private static final int TAB_TOP = 12;
    private static final int TAB_STEP = 28;
    private static final String[] TAB_NAMES = {"combine", "disenchant", "gems"};

    private final Identifier background;

    protected ForgeScreen(T menu, Inventory inventory, Component title) {
        super(menu, inventory, title, 204, 190);
        this.background = texture("forge_" + TAB_NAMES[menu.tab()]);
    }

    private static Identifier texture(String name) {
        return Identifier.fromNamespaceAndPath(LibriMod.MOD_ID, "textures/gui/" + name + ".png");
    }

    private int tabAt(double mouseX, double mouseY) {
        double x = mouseX - leftPos;
        double y = mouseY - topPos - TAB_TOP;
        if (x < 0 || x >= TAB_WIDTH || y < 0 || y >= TAB_STEP * TAB_NAMES.length || y % TAB_STEP >= TAB_HEIGHT) {
            return -1;
        }
        return (int) y / TAB_STEP;
    }

    @Override
    public void extractBackground(GuiGraphicsExtractor graphics, int mouseX, int mouseY, float partialTick) {
        super.extractBackground(graphics, mouseX, mouseY, partialTick);
        graphics.blit(RenderPipelines.GUI_TEXTURED, background, leftPos, topPos, 0.0f, 0.0f, imageWidth, imageHeight, 256, 256);
        graphics.item(new ItemStack(Items.IRON_INGOT), tabIconX(ForgeMenu.COMBINE), tabIconY(ForgeMenu.COMBINE));
        graphics.item(new ItemStack(Items.EXPERIENCE_BOTTLE), tabIconX(ForgeMenu.DISENCHANT), tabIconY(ForgeMenu.DISENCHANT));
        graphics.blit(RenderPipelines.GUI_TEXTURED, GEMS_ICON, tabIconX(ForgeMenu.GEMS), tabIconY(ForgeMenu.GEMS),
                0.0f, 0.0f, 16, 16, 32, 32, 32, 32);
    }

    private int tabIconX(int tab) {
        return leftPos + (tab == menu.tab() ? 8 : 10);
    }

    private int tabIconY(int tab) {
        return topPos + TAB_TOP + 5 + tab * TAB_STEP;
    }

    @Override
    protected void extractLabels(GuiGraphicsExtractor graphics, int mouseX, int mouseY) {
        graphics.text(font, title, 36, 7, 0xFFFFBE60, true);
    }

    protected void note(GuiGraphicsExtractor graphics, Component text, int color) {
        graphics.text(font, text, 116 - font.width(text) / 2, 77, color, true);
    }

    @Override
    protected void extractTooltip(GuiGraphicsExtractor graphics, int mouseX, int mouseY) {
        super.extractTooltip(graphics, mouseX, mouseY);
        int tab = tabAt(mouseX, mouseY);
        if (tab >= 0) {
            graphics.setTooltipForNextFrame(font, Component.translatable("gui.libri.forge.tab." + TAB_NAMES[tab]), mouseX, mouseY);
        }
    }

    @Override
    public boolean mouseClicked(MouseButtonEvent event, boolean doubled) {
        int tab = tabAt(event.x(), event.y());
        if (tab >= 0) {
            if (tab != menu.tab()) {
                minecraft.getSoundManager().play(SimpleSoundInstance.forUI(SoundEvents.UI_BUTTON_CLICK, 1.0f));
                ClientPlayNetworking.send(new ModNetworking.ForgeTabPayload(tab));
            }
            return true;
        }
        return super.mouseClicked(event, doubled);
    }
}
