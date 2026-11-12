package com.libri.client.gui;

import com.libri.artifact.ArtifactContainer;
import com.libri.artifact.ArtifactHolder;
import com.libri.artifact.ArtifactSlotType;
import com.libri.mixin.AbstractContainerScreenAccessor;
import com.libri.mixin.AbstractRecipeBookScreenAccessor;
import com.libri.network.ModNetworking;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.client.gui.screens.inventory.AbstractRecipeBookScreen;
import net.minecraft.client.gui.screens.inventory.CreativeModeInventoryScreen;
import net.minecraft.client.gui.screens.inventory.InventoryScreen;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;

public final class ArtifactsTabOverlay {
    public static final int PANEL_OFFSET_X = -26;
    public static final int PANEL_OFFSET_Y = 4;
    public static final int PANEL_WIDTH = 28;
    public static final int PANEL_HEIGHT = 120;
    public static final int SLOT_BOX_OFFSET_X = 5;
    public static final int SLOT_BOX_OFFSET_Y = 6;
    public static final int SLOT_STEP_Y = 18;

    private static boolean open = false;

    private ArtifactsTabOverlay() {}

    public static boolean isOpen() {
        return open;
    }

    public static void setOpen(boolean value) {
        open = value;
    }

    public static void toggle(AbstractContainerScreen<?> screen) {
        open = !open;
        if (open && screen instanceof AbstractRecipeBookScreen<?> recipeScreen) {
            var recipeBook = ((AbstractRecipeBookScreenAccessor) recipeScreen).libri$getRecipeBookComponent();
            if (recipeBook.isVisible()) {
                recipeBook.toggleVisibility();
                AbstractContainerScreenAccessor accessor = (AbstractContainerScreenAccessor) screen;
                accessor.libri$setLeftPos(recipeBook.updateScreenPosition(screen.width, accessor.libri$getImageWidth()));
            }
        }
    }

    public static boolean isSupportedScreen(AbstractContainerScreen<?> screen) {
        if (screen instanceof InventoryScreen) {
            return true;
        }
        return screen instanceof CreativeModeInventoryScreen creative && creative.isInventoryOpen();
    }

    public static boolean isOpenFor(AbstractContainerScreen<?> screen) {
        if (!open) {
            return false;
        }
        if (!isSupportedScreen(screen)) {
            if (screen instanceof CreativeModeInventoryScreen) {
                open = false;
            }
            return false;
        }
        return true;
    }

    public static boolean isInsidePanel(AbstractContainerScreen<?> screen, double mouseX, double mouseY) {
        if (!isOpenFor(screen)) {
            return false;
        }
        AbstractContainerScreenAccessor accessor = (AbstractContainerScreenAccessor) screen;
        int panelX = accessor.libri$getLeftPos() + PANEL_OFFSET_X;
        int panelY = accessor.libri$getTopPos() + PANEL_OFFSET_Y;
        return mouseX >= panelX && mouseX < panelX + PANEL_WIDTH
                && mouseY >= panelY && mouseY < panelY + PANEL_HEIGHT;
    }

    public static int getHoveredSlot(AbstractContainerScreen<?> screen, double mouseX, double mouseY) {
        if (!isOpenFor(screen)) {
            return -1;
        }
        AbstractContainerScreenAccessor accessor = (AbstractContainerScreenAccessor) screen;
        int panelX = accessor.libri$getLeftPos() + PANEL_OFFSET_X;
        int panelY = accessor.libri$getTopPos() + PANEL_OFFSET_Y;

        for (int i = 0; i < ArtifactContainer.SLOT_COUNT; i++) {
            int sx = panelX + SLOT_BOX_OFFSET_X;
            int sy = panelY + SLOT_BOX_OFFSET_Y + i * SLOT_STEP_Y;
            if (mouseX >= sx && mouseX < sx + 18 && mouseY >= sy && mouseY < sy + 18) {
                return i;
            }
        }
        return -1;
    }

    public static void renderPanelBackground(AbstractContainerScreen<?> screen, GuiGraphicsExtractor graphics) {
        if (!isOpenFor(screen)) {
            return;
        }

        Minecraft mc = Minecraft.getInstance();
        if (mc.player == null) {
            return;
        }
        ArtifactContainer artifacts = ((ArtifactHolder) mc.player).libri$getArtifacts();
        AbstractContainerScreenAccessor accessor = (AbstractContainerScreenAccessor) screen;
        int x = accessor.libri$getLeftPos() + PANEL_OFFSET_X;
        int y = accessor.libri$getTopPos() + PANEL_OFFSET_Y;
        int w = PANEL_WIDTH;
        int h = PANEL_HEIGHT;

        drawAttachedLeftPanel(graphics, x, y, w, h);

        for (int i = 0; i < ArtifactContainer.SLOT_COUNT; i++) {
            int sx = x + SLOT_BOX_OFFSET_X;
            int sy = y + SLOT_BOX_OFFSET_Y + i * SLOT_STEP_Y;
            drawSlotBox(graphics, sx, sy);

            if (artifacts.getItem(i).isEmpty()) {
                ArtifactSlotType type = ArtifactSlotType.byIndex(i);
                if (type != null) {
                    graphics.blit(RenderPipelines.GUI_TEXTURED, type.emptySlotTexture(), sx + 1, sy + 1, 0.0f, 0.0f, 16, 16, 16, 16);
                }
            }
        }
    }

    public static void renderPanelItems(AbstractContainerScreen<?> screen, GuiGraphicsExtractor graphics, int mouseX, int mouseY) {
        if (!isOpenFor(screen)) {
            return;
        }

        Minecraft mc = Minecraft.getInstance();
        if (mc.player == null) {
            return;
        }
        ArtifactContainer artifacts = ((ArtifactHolder) mc.player).libri$getArtifacts();
        Font font = mc.font;
        AbstractContainerScreenAccessor accessor = (AbstractContainerScreenAccessor) screen;
        int panelX = accessor.libri$getLeftPos() + PANEL_OFFSET_X;
        int panelY = accessor.libri$getTopPos() + PANEL_OFFSET_Y;

        for (int i = 0; i < ArtifactContainer.SLOT_COUNT; i++) {
            int ix = panelX + SLOT_BOX_OFFSET_X + 1;
            int iy = panelY + SLOT_BOX_OFFSET_Y + i * SLOT_STEP_Y + 1;
            ItemStack stack = artifacts.getItem(i);
            if (!stack.isEmpty()) {
                graphics.item(stack, ix, iy);
                graphics.itemDecorations(font, stack, ix, iy);
            }
            if (mouseX >= ix - 1 && mouseX < ix + 17 && mouseY >= iy - 1 && mouseY < iy + 17) {
                graphics.fill(ix, iy, ix + 16, iy + 16, 0x80FFFFFF);
            }
        }
    }

    public static void renderTooltip(AbstractContainerScreen<?> screen, GuiGraphicsExtractor graphics, int mouseX, int mouseY) {
        if (!isOpenFor(screen) || !screen.getMenu().getCarried().isEmpty()) {
            return;
        }

        int slotIndex = getHoveredSlot(screen, mouseX, mouseY);
        if (slotIndex < 0) {
            return;
        }

        Minecraft mc = Minecraft.getInstance();
        if (mc.player == null) {
            return;
        }
        ArtifactContainer artifacts = ((ArtifactHolder) mc.player).libri$getArtifacts();
        ItemStack stack = artifacts.getItem(slotIndex);
        if (!stack.isEmpty()) {
            graphics.setTooltipForNextFrame(mc.font, stack, mouseX, mouseY);
        } else {
            ArtifactSlotType type = ArtifactSlotType.byIndex(slotIndex);
            if (type != null) {
                graphics.setTooltipForNextFrame(mc.font, type.tooltip(), mouseX, mouseY);
            }
        }
    }

    public static boolean handleMouseClicked(AbstractContainerScreen<?> screen, double mouseX, double mouseY, int button) {
        int slotIndex = getHoveredSlot(screen, mouseX, mouseY);
        if (slotIndex < 0) {
            return false;
        }

        Minecraft mc = Minecraft.getInstance();
        Player player = mc.player;
        if (player == null) {
            return false;
        }

        if (!player.isCreative()) {
            ClientPlayNetworking.send(new ModNetworking.ArtifactSlotClickPayload(slotIndex, button, mc.hasShiftDown()));
            return true;
        }

        ArtifactSlotType type = ArtifactSlotType.byIndex(slotIndex);
        if (type == null) {
            return true;
        }

        ArtifactContainer artifacts = ((ArtifactHolder) player).libri$getArtifacts();
        ItemStack current = artifacts.getItem(slotIndex);
        ItemStack carried = screen.getMenu().getCarried();

        if (mc.hasShiftDown()) {
            if (!current.isEmpty()) {
                int free = player.getInventory().getFreeSlot();
                if (free >= 0) {
                    player.getInventory().setItem(free, current.copy());
                    int menuSlot = free < 9 ? 36 + free : free;
                    if (mc.gameMode != null) {
                        mc.gameMode.handleCreativeModeItemAdd(current.copy(), menuSlot);
                    }
                }
                artifacts.setItem(slotIndex, ItemStack.EMPTY);
                ClientPlayNetworking.send(new ModNetworking.ArtifactCreativeSetPayload(slotIndex, ItemStack.EMPTY));
            }
            return true;
        }

        if (carried.isEmpty()) {
            if (!current.isEmpty()) {
                screen.getMenu().setCarried(current.copy());
                artifacts.setItem(slotIndex, ItemStack.EMPTY);
                ClientPlayNetworking.send(new ModNetworking.ArtifactCreativeSetPayload(slotIndex, ItemStack.EMPTY));
            }
        } else if (type.accepts(carried)) {
            if (current.isEmpty()) {
                ItemStack one = carried.split(1);
                screen.getMenu().setCarried(carried.isEmpty() ? ItemStack.EMPTY : carried);
                artifacts.setItem(slotIndex, one);
                ClientPlayNetworking.send(new ModNetworking.ArtifactCreativeSetPayload(slotIndex, one));
            } else if (carried.getCount() == 1) {
                ItemStack newStack = carried.copy();
                screen.getMenu().setCarried(current.copy());
                artifacts.setItem(slotIndex, newStack);
                ClientPlayNetworking.send(new ModNetworking.ArtifactCreativeSetPayload(slotIndex, newStack));
            }
        }
        return true;
    }

    public static boolean handleQuickMoveFromInventory(AbstractContainerScreen<?> screen, Slot slot) {
        if (!isOpenFor(screen) || slot == null || !slot.hasItem()) {
            return false;
        }

        Minecraft mc = Minecraft.getInstance();
        Player player = mc.player;
        if (player == null || slot.container != player.getInventory()) {
            return false;
        }

        ArtifactContainer artifacts = ((ArtifactHolder) player).libri$getArtifacts();
        int targetSlot = ArtifactSlotType.findCompatibleSlot(artifacts, slot.getItem());
        if (targetSlot < 0) {
            return false;
        }

        if (!player.isCreative()) {
            ClientPlayNetworking.send(new ModNetworking.ArtifactQuickEquipPayload(slot.getContainerSlot()));
            return true;
        }

        ItemStack stack = slot.getItem().copy();
        ItemStack one = stack.split(1);
        slot.set(stack);
        int invSlot = slot.getContainerSlot();
        int menuSlot = invSlot < 9 ? 36 + invSlot : invSlot;
        if (mc.gameMode != null) {
            mc.gameMode.handleCreativeModeItemAdd(stack, menuSlot);
        }
        artifacts.setItem(targetSlot, one);
        ClientPlayNetworking.send(new ModNetworking.ArtifactCreativeSetPayload(targetSlot, one));
        return true;
    }

    private static void drawAttachedLeftPanel(GuiGraphicsExtractor graphics, int x, int y, int w, int h) {
        // Outer 1px black border (open right edge overlaps cleanly with inventory GUI)
        graphics.fill(x + 2, y, x + w, y + 1, 0xFF000000);
        graphics.fill(x + 2, y + h - 1, x + w, y + h, 0xFF000000);
        graphics.fill(x, y + 2, x + 1, y + h - 2, 0xFF000000);
        graphics.fill(x + 1, y + 1, x + 2, y + 2, 0xFF000000);
        graphics.fill(x + 1, y + h - 2, x + 2, y + h - 1, 0xFF000000);

        // Panel body fill
        graphics.fill(x + 1, y + 1, x + w, y + h - 1, 0xFFC6C6C6);
        graphics.fill(x + 1, y + 1, x + 2, y + 2, 0xFF000000);
        graphics.fill(x + 1, y + h - 2, x + 2, y + h - 1, 0xFF000000);

        // Vanilla 2px top/left highlight and bottom shadow
        graphics.fill(x + 2, y + 1, x + w, y + 3, 0xFFFFFFFF);
        graphics.fill(x + 1, y + 2, x + 3, y + h - 2, 0xFFFFFFFF);
        graphics.fill(x + 2, y + h - 3, x + w, y + h - 1, 0xFF555555);
        graphics.fill(x + 2, y + h - 3, x + 3, y + h - 2, 0xFFC6C6C6);
    }

    private static void drawSlotBox(GuiGraphicsExtractor graphics, int sx, int sy) {
        graphics.fill(sx, sy, sx + 18, sy + 18, 0xFF8B8B8B);
        graphics.fill(sx, sy, sx + 17, sy + 1, 0xFF373737);
        graphics.fill(sx, sy, sx + 1, sy + 17, 0xFF373737);
        graphics.fill(sx + 1, sy + 17, sx + 18, sy + 18, 0xFFFFFFFF);
        graphics.fill(sx + 17, sy + 1, sx + 18, sy + 18, 0xFFFFFFFF);
    }
}
