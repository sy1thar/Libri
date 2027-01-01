package com.libri.client.gui;

import com.libri.LibriMod;
import com.libri.gem.GemItem;
import com.libri.gem.Sockets;
import com.libri.menu.ForgeGemsMenu;
import net.minecraft.ChatFormatting;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.resources.Identifier;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;

import java.util.ArrayList;
import java.util.List;

/** The gems tab: gear with its sockets above, the cutting wheel below. */
public class ForgeGemsScreen extends ForgeScreen<ForgeGemsMenu> {
    private static final Identifier SHEET = Identifier.fromNamespaceAndPath(LibriMod.MOD_ID, "textures/gui/forge_gems.png");

    public ForgeGemsScreen(ForgeGemsMenu menu, Inventory inventory, Component title) {
        super(menu, inventory, title);
    }

    @Override
    public void extractBackground(GuiGraphicsExtractor graphics, int mouseX, int mouseY, float partialTick) {
        super.extractBackground(graphics, mouseX, mouseY, partialTick);
        for (int i = menu.openSockets(); i < Sockets.MAX; i++) {
            Slot slot = menu.getSlot(ForgeGemsMenu.FIRST_SOCKET + i);
            graphics.blit(RenderPipelines.GUI_TEXTURED, SHEET, leftPos + slot.x, topPos + slot.y, 208, 0, 16, 16, 256, 256);
        }
    }

    @Override
    protected void extractLabels(GuiGraphicsExtractor graphics, int mouseX, int mouseY) {
        super.extractLabels(graphics, mouseX, mouseY);
        int cost = menu.cutCost();
        if (cost > 0) {
            graphics.text(font, Component.translatable("container.libri.forge.gems.levels", cost), 154, 72, canPay(cost) ? GREEN : RED, true);
        } else if (menu.getSlot(ForgeGemsMenu.STONE_SLOT).getItem().getItem() instanceof GemItem gem && gem.stage == GemItem.Stage.CUT) {
            graphics.text(font, menu.getSlot(ForgeGemsMenu.STONE_SLOT).getItem().getCount() + " / " + ForgeGemsMenu.STONES_FOR_FLAWLESS, 154, 72, RED, true);
        }
    }

    private boolean canPay(int levels) {
        return minecraft.player.hasInfiniteMaterials() || minecraft.player.experienceLevel >= levels;
    }

    private boolean hasAcheronite(int count) {
        return minecraft.player.hasInfiniteMaterials() || minecraft.player.getInventory().countItem(LibriMod.ACHERONITE) >= count;
    }

    /** Number of the socket under the mouse, or -1. */
    private int socketAt(double mouseX, double mouseY) {
        for (int i = 0; i < Sockets.MAX; i++) {
            Slot slot = menu.getSlot(ForgeGemsMenu.FIRST_SOCKET + i);
            double x = mouseX - leftPos - slot.x, y = mouseY - topPos - slot.y;
            if (x >= -1 && x < 17 && y >= -1 && y < 17) return i;
        }
        return -1;
    }

    @Override
    protected void extractTooltip(GuiGraphicsExtractor graphics, int mouseX, int mouseY) {
        int socket = socketAt(mouseX, mouseY);
        if (socket < 0 || !menu.getCarried().isEmpty() && socket < menu.openSockets()) {
            super.extractTooltip(graphics, mouseX, mouseY);
            return;
        }
        List<Component> lines = new ArrayList<>();
        ItemStack stone = menu.getSlot(ForgeGemsMenu.FIRST_SOCKET + socket).getItem();
        if (!stone.isEmpty()) {
            lines.addAll(getTooltipFromContainerItem(stone));
            lines.add(price("take", ForgeGemsMenu.removeCost(stone), canPay(ForgeGemsMenu.removeCost(stone))));
        } else if (menu.gear().isEmpty()) {
            lines.add(Component.translatable("container.libri.forge.gems.no_gear").withStyle(ChatFormatting.GRAY));
        } else if (socket < menu.openSockets()) {
            lines.add(Component.translatable("container.libri.forge.gems.empty").withStyle(ChatFormatting.GRAY));
        } else {
            lines.add(Component.translatable("container.libri.forge.gems.closed"));
            lines.add(price("open", menu.openCost(), hasAcheronite(menu.openCost())));
        }
        graphics.setComponentTooltipForNextFrame(font, lines, mouseX, mouseY);
    }

    private static MutableComponent price(String action, int cost, boolean enough) {
        return Component.translatable("container.libri.forge.gems." + action, cost).withStyle(enough ? ChatFormatting.GREEN : ChatFormatting.RED);
    }

    @Override
    public boolean mouseClicked(MouseButtonEvent event, boolean doubled) {
        if (socketAt(event.x(), event.y()) >= menu.openSockets() && menu.openCost() > 0) {
            if (hasAcheronite(menu.openCost())) {
                minecraft.gameMode.handleInventoryButtonClick(menu.containerId, ForgeGemsMenu.OPEN_SOCKET);
            }
            return true;
        }
        return super.mouseClicked(event, doubled);
    }
}
